package com.example.booking.v2;

import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

// Vòng 19 (AC-82a/b) — kiểm KIỂU chặt cho body của controller v2, KHÔNG đổi cấu hình Jackson dùng chung với v1.
// Jackson mặc định "tha" nhiều thứ: "5" vào ô số, 7.5 vào ô nguyên (cắt thành 7), số vào ô chuỗi, ISO date-time vào ô ngày
// (cắt giờ). Ở đây đọc body thành cây JSON rồi đối chiếu với các component của record đích, chỉ cho controller trong
// gói v2. Lỗi → 400 "<đường dẫn field>: <nội dung>" (cùng khuôn với 400 validate); JSON hỏng → để đường đọc thường xử lý.
@ControllerAdvice(basePackages = "com.example.booking.v2")
class V2BodyAdvice extends RequestBodyAdviceAdapter {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final Pattern NGAY = Pattern.compile("^[0-9]{4}-[0-9]{2}-[0-9]{2}$");

    @Override
    public boolean supports(MethodParameter methodParameter, Type targetType, Class<? extends HttpMessageConverter<?>> converterType) {
        return targetType instanceof Class<?> c && c.isRecord() && c.getPackageName().equals("com.example.booking.v2");
    }

    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage inputMessage, MethodParameter parameter, Type targetType,
                                           Class<? extends HttpMessageConverter<?>> converterType) throws IOException {
        byte[] bytes = inputMessage.getBody().readAllBytes();
        JsonNode goc;
        try {
            goc = MAPPER.readTree(bytes);
        } catch (RuntimeException e) {
            goc = null;   // JSON hỏng: để HttpMessageNotReadable xử lý như mọi nơi khác
        }
        if (goc != null && !goc.isMissingNode()) {
            kiem("", goc, targetType);
        }
        return new HttpInputMessage() {
            @Override public InputStream getBody() { return new ByteArrayInputStream(bytes); }
            @Override public org.springframework.http.HttpHeaders getHeaders() { return inputMessage.getHeaders(); }
        };
    }

    private static void loi(String duongDan, String noiDung) {
        throw V2Support.loi(HttpStatus.BAD_REQUEST, duongDan.isEmpty() ? "body" : duongDan, noiDung);
    }

    private static void kiem(String p, JsonNode n, Type t) {
        if (n.isNull()) return;   // null: để @NotNull / service quyết (ô tuỳ chọn cho phép null)
        if (t instanceof Class<?> c) {
            if (c == String.class) {
                if (!n.isString()) loi(p, "Phải là chuỗi ký tự");
            } else if (c == Integer.class || c == int.class || c == Long.class || c == long.class) {
                if (!n.isIntegralNumber()) loi(p, "Phải là số nguyên");
            } else if (c == BigDecimal.class) {
                if (!n.isNumber()) loi(p, "Phải là số");
            } else if (c == Boolean.class || c == boolean.class) {
                if (!n.isBoolean()) loi(p, "Phải là true hoặc false");
            } else if (c == LocalDate.class) {
                if (!n.isString() || !NGAY.matcher(n.asString()).matches()) loi(p, "Ngày phải có dạng yyyy-MM-dd");
            } else if (c == UUID.class) {
                if (!n.isString()) loi(p, "Phải là mã định danh (UUID)");
                try {
                    UUID.fromString(n.asString());
                } catch (IllegalArgumentException e) {
                    loi(p, "Mã định danh (UUID) không hợp lệ");
                }
            } else if (c.isRecord()) {
                if (!n.isObject()) loi(p, "Phải là đối tượng");
                for (var rc : c.getRecordComponents()) {
                    var con = n.get(rc.getName());
                    if (con != null) kiem(p.isEmpty() ? rc.getName() : p + "." + rc.getName(), con, rc.getGenericType());
                }
            }
        } else if (t instanceof ParameterizedType pt && pt.getRawType() == List.class) {
            if (!n.isArray()) loi(p, "Phải là danh sách");
            var kieu = pt.getActualTypeArguments()[0];
            for (int i = 0; i < n.size(); i++) {
                var pt2 = n.get(i);
                if (pt2.isNull()) throw V2Support.loi(HttpStatus.BAD_REQUEST, p, "Có phần tử rỗng trong danh sách");
                kiem(p + "[" + i + "]", pt2, kieu);
            }
        }
    }
}
