package com.example.booking.v2;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Vòng 19 (AC-80): PUT v2 nay BẮT BUỘC gửi `version`. Các test cũ (vòng 14–18) kiểm nghiệp vụ, không kiểm khoá nên
 * KHÔNG viết lại từng lời gọi: helper này, chỉ được gọi từ `gui(...)` của test cũ, đọc version hiện tại của bản ghi
 * (GET cùng đường dẫn) rồi nhét vào body PUT nếu body là Map chưa có `version`. Không đụng gì ngoài việc đó.
 * Test MỚI của vòng 19 (CmsV2KhoaLacQuanIntegrationTest) không dùng helper này — chúng tự gửi/ép thiếu/lệch version.
 */
final class V2TestPhienBan {
    private V2TestPhienBan() {}

    private static final ObjectMapper JSON = new ObjectMapper();

    @SuppressWarnings("unchecked")
    static Object them(MockMvc mvc, MockHttpServletRequestBuilder rb, Object body, String auth) throws Exception {
        if (!(body instanceof Map<?, ?> m) || m.containsKey("version")) return body;
        var req = rb.buildRequest(new MockServletContext());
        if (!"PUT".equals(req.getMethod())) return body;
        var uri = req.getRequestURI().replaceAll("/trang-thai$", "");
        var ip = "172." + ThreadLocalRandom.current().nextInt(256) + "." + ThreadLocalRandom.current().nextInt(256) + "." + ThreadLocalRandom.current().nextInt(256);
        var r = mvc.perform(get(uri).header("Authorization", auth).header("X-Forwarded-For", ip)).andReturn().getResponse();
        if (r.getStatus() != 200) return body;
        var node = JSON.readTree(r.getContentAsString());
        if (!node.has("version")) return body;
        var moi = new LinkedHashMap<String, Object>((Map<String, Object>) m);
        moi.put("version", node.get("version").asLong());
        return moi;
    }
}
