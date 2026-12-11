package com.example.booking.v2;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Set;
import java.util.regex.Pattern;

// Tiện ích dùng chung trong gói v2 (vòng 14). Viết riêng — không mượn util của v1.
final class V2Support {
    private V2Support() {}

    private static final Pattern DAU = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Set<String> URL_OK_PREFIX = Set.of("/uploads/");

    // Lỗi gắn với MỘT ô: message dạng "<field>: <nội dung>" — cùng khuôn với 400 validate của
    // GlobalExceptionHandler để frontend dùng một cách tách cho cả hai.
    static ResponseStatusException loi(HttpStatus status, String truong, String noiDung) {
        return new ResponseStatusException(status, truong + ": " + noiDung);
    }

    static ResponseStatusException khongTimThay(String cai) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy " + cai);
    }

    // Bỏ dấu tiếng Việt (đ/Đ không tự tách bằng NFD nên thay tay), giữ ASCII.
    static String boDau(String s) {
        if (s == null) return "";
        var n = Normalizer.normalize(s.replace('đ', 'd').replace('Đ', 'D'), Normalizer.Form.NFD);
        return DAU.matcher(n).replaceAll("");
    }

    // "Airport transfer" -> AIRPORT_TRANSFER. Dùng cho cả mã người nhập tay để mã luôn cùng một dạng.
    static String chuanHoaMa(String s) {
        var m = boDau(s).toUpperCase().replaceAll("[^A-Z0-9]+", "_").replaceAll("^_+|_+$", "");
        return m;
    }

    // Postgres không nhận NUL trong TEXT → nếu để lọt xuống DB sẽ thành 500. Chặn ở cửa, đúng ô.
    static void sach(String truong, String v) {
        if (v != null && v.indexOf((char) 0) >= 0) {
            throw loi(HttpStatus.BAD_REQUEST, truong, "Chứa ký tự không hợp lệ");
        }
    }

    // Có ít nhất một ký tự NHÌN THẤY: tên toàn dấu cách / zero-width / ký tự định dạng (\u200b, \u2800, \u3164) là tên trống (dogfood breaker vòng 24)
    static boolean coChuHienThi(String s) {
        return s != null && !s.replaceAll("[\\s\\p{Cf}\\u00A0\\u2800\\u3164]", "").isEmpty();
    }

    static String trimHoacNull(String s) {
        if (s == null) return null;
        var t = s.trim();
        return t.isEmpty() ? null : t;
    }

    // Thư mục ảnh upload (V2UploadController đặt lúc khởi tạo). Null = chưa ai đặt (chưa có upload) → mọi đường dẫn nội bộ đều "không có file".
    static volatile java.nio.file.Path thuMucUpload;

    private static final Pattern TEN_FILE = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._-]*$");

    // Ảnh chỉ nhận đường dẫn do chính /api/v2/admin/uploads trả về — không cho URL tuỳ ý. Vòng 19: file phải CÒN tồn tại.
    static String urlAnhHopLe(String truong, String url) {
        return anhHopLe(truong, url, false);
    }

    // choPhepNgoai = true: nhận thêm URL http(s) ngoài (ngoài quyền kiểm file). Đường dẫn nội bộ /uploads/<tên> luôn phải trỏ file thật.
    static String anhHopLe(String truong, String url, boolean choPhepNgoai) {
        sach(truong, url);
        var u = trimHoacNull(url);
        if (u == null) return null;
        if (URL_OK_PREFIX.stream().anyMatch(u::startsWith)) {
            var ten = u.substring("/uploads/".length());
            var dir = thuMucUpload;
            if (u.contains("..") || !TEN_FILE.matcher(ten).matches() || dir == null
                    || !java.nio.file.Files.isRegularFile(dir.resolve(ten))) {
                throw loi(HttpStatus.BAD_REQUEST, truong, "Ảnh không còn trên máy chủ, hãy tải ảnh lên lại");
            }
            return u;
        }
        if (choPhepNgoai) {
            try {
                var uri = new java.net.URI(u);
                var scheme = uri.getScheme();
                if (scheme != null && (scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https")) && uri.getHost() != null) return u;
            } catch (Exception e) {
                // rơi xuống lỗi chung bên dưới
            }
            throw loi(HttpStatus.BAD_REQUEST, truong, "Đường dẫn phải bắt đầu bằng http:// hoặc https://");
        }
        throw loi(HttpStatus.BAD_REQUEST, truong, "Ảnh không hợp lệ, hãy tải ảnh lên lại");
    }

    // "1 loại xe, 2 bảng giá" — bỏ loại có 0. Cặp (số đếm, nhãn) xen kẽ. Rỗng nghĩa là không ai dùng.
    static String liet(Object... capDemNhan) {
        var sb = new StringBuilder();
        for (int i = 0; i < capDemNhan.length; i += 2) {
            long n = (Long) capDemNhan[i];
            if (n <= 0) continue;
            if (sb.length() > 0) sb.append(", ");
            sb.append(n).append(' ').append(capDemNhan[i + 1]);
        }
        return sb.toString();
    }

    // Sửa (không phải xoá) thứ booking đang dựa vào: chặn 409, chỉ đường Ngừng + tạo mới
    static void chanSuaNeuCoBooking(long soBooking, String cai, String lyDo) {
        if (soBooking > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể sửa " + lyDo + ": đang có " + soBooking
                    + " booking chưa huỷ dùng " + cai + ". Hãy huỷ các booking đó, hoặc Ngừng " + cai + " và tạo mới.");
        }
    }

    // Có ai đang dùng → chặn 409, thông báo liệt kê từng loại (người xoá biết cần gỡ cái nào trước).
    static void chanNeuDangDung(String dem, String cai) {
        if (!dem.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể xoá: đang có " + dem + " dùng " + cai + ". Muốn ngừng sử dụng, hãy dùng nút Đổi trạng thái.");
        }
    }

    // Như chanNeuDangDung nhưng nêu luôn tên những bản ghi đang dùng ("đang có 2 tuyến dùng chặng này (A, B)").
    static void chanNeuDangDungKemTen(String dem, String cai, java.util.List<String> ten) {
        if (!dem.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể xoá: đang có " + dem + " dùng " + cai
                    + (ten.isEmpty() ? "" : " (" + String.join(", ", ten) + ")") + ". Muốn ngừng sử dụng, hãy dùng nút Đổi trạng thái.");
        }
    }

    // Xoá rồi flush NGAY trong try: Hibernate hoãn DELETE đến commit, tức sau khi method trả về —
    // lỗi FK khi người khác vừa tạo bản ghi trỏ tới sẽ nổ ngoài try và ra 500. Flush sớm đưa nó vào
    // catch → 409. FK ở DB (không CASCADE) là chốt chặn cuối của khe giữa "đếm" và "xoá".
    static <T> void xoaCoFk(JpaRepository<T, ?> repo, T entity) {
        try {
            repo.delete(entity);
            repo.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xoá: vừa có bản ghi mới dùng mục này, tải lại danh sách rồi thử lại");
        } catch (ObjectOptimisticLockingFailureException e) {
            // hai người xoá cùng một bản ghi: người sau thấy hàng đã mất → 404, không phải 500
            throw khongTimThay("mục này (đã bị xoá)");
        }
    }

    // Ngày hợp lý: Jackson ép số nguyên thành ngày (20270101 → năm 57467) và nhận năm 0000 — chặn ở đây.
    static void ngayHopLe(String truong, java.time.LocalDate d) {
        if (d.getYear() < 2000 || d.getYear() > 2100) {
            throw loi(HttpStatus.BAD_REQUEST, truong, "Ngày không hợp lệ (năm từ 2000 đến 2100)");
        }
    }

    // Giá VND: số nguyên, trong [toiThieu, 1e12]. Thập phân / âm / quá lớn → 400 đúng ô.
    static long giaHopLe(String truong, BigDecimal v, long toiThieu) {
        if (v.stripTrailingZeros().scale() > 0) {
            throw loi(HttpStatus.BAD_REQUEST, truong, "Giá phải là số nguyên (đồng)");
        }
        if (v.compareTo(BigDecimal.valueOf(toiThieu)) < 0) {
            throw loi(HttpStatus.BAD_REQUEST, truong, toiThieu == 0 ? "Giá không được âm" : "Giá phải từ " + toiThieu + " trở lên");
        }
        if (v.compareTo(BigDecimal.valueOf(1_000_000_000_000L)) > 0) {
            throw loi(HttpStatus.BAD_REQUEST, truong, "Giá quá lớn");
        }
        return v.longValueExact();
    }

    // ---- vòng 18 ----

    // 7 thành phố Nhật gõ cứng của CMS v2 (vòng 14) — chưa có bảng danh mục (ROADMAP §3)
    static final java.util.List<String> THANH_PHO = java.util.List.of("Osaka", "Kyoto", "Tokyo", "Nara", "Hiroshima", "Kobe", "Nagoya");

    // Trả tên chuẩn trong danh sách (không phân biệt hoa thường); ngoài danh sách → 400 đúng ô
    static String thanhPhoHopLe(String truong, String v) {
        sach(truong, v);
        var t = v == null ? "" : v.trim();
        return THANH_PHO.stream().filter(x -> x.equalsIgnoreCase(t)).findFirst()
                .orElseThrow(() -> loi(HttpStatus.BAD_REQUEST, truong, "Thành phố không hợp lệ, hãy chọn trong danh sách"));
    }

    // Số nguyên trong [min, max]; null → mặc định. Thập phân / ngoài miền → 400 đúng ô.
    static int nguyenTrongMien(String truong, BigDecimal v, int min, int max, String nhan, int macDinh) {
        if (v == null) return macDinh;
        if (v.stripTrailingZeros().scale() > 0) throw loi(HttpStatus.BAD_REQUEST, truong, nhan + " phải là số nguyên");
        if (v.compareTo(BigDecimal.valueOf(min)) < 0 || v.compareTo(BigDecimal.valueOf(max)) > 0) {
            throw loi(HttpStatus.BAD_REQUEST, truong, nhan + " phải từ " + min + " đến " + max);
        }
        return v.intValueExact();
    }

    // Phần tử null trong mảng: Bean Validation không bắt (chỉ bắt được phần tử có ràng buộc) → 400 thay vì NPE 500
    static void khongNull(String truong, java.util.List<?> ds) {
        // stream thay vì contains(null): List.of() bất biến ném NPE khi hỏi contains(null)
        if (ds != null && ds.stream().anyMatch(java.util.Objects::isNull)) throw loi(HttpStatus.BAD_REQUEST, truong, "Có phần tử rỗng trong danh sách");
    }

    // ---- vòng 19: khoá lạc quan (AC-80) ----

    static final String MSG_LECH_PHIEN_BAN = "Bản ghi vừa được người khác sửa, tải lại để xem bản mới";

    // 409 chuẩn cho mọi kiểu "lệch phiên bản": so tay không khớp, hoặc UPDATE ... WHERE version = ? không trúng hàng (đua hai request)
    static ResponseStatusException lechPhienBan() {
        return loi(HttpStatus.CONFLICT, "version", MSG_LECH_PHIEN_BAN);
    }

    // Thiếu version → 400; version gửi lên khác version đang lưu → 409. Gọi NGAY sau khi tìm được bản ghi, trước khi kiểm/gán.
    static void khoa(Long gui, long hienTai) {
        if (gui == null) throw loi(HttpStatus.BAD_REQUEST, "version", "Thiếu số phiên bản, hãy tải lại trang");
        // version âm chưa bao giờ tồn tại → 400 chứ không phải "bản ghi đã bị sửa" (dogfood breaker vòng 19)
        if (gui < 0) throw loi(HttpStatus.BAD_REQUEST, "version", "Số phiên bản không hợp lệ, hãy tải lại trang");
        if (gui != hienTai) throw lechPhienBan();
    }

    // @Version tự tăng chỉ khi CHÍNH hàng cha bị sửa. Thực thể ghi kiểu thay-dòng-con (Điểm/Tuyến/Tour/Khách sạn/Nhà hàng/Khuyến mại)
    // có thể chỉ đổi dòng con mà cha không "dơ" → ép tăng: UPDATE ... SET version = version + 1 WHERE version = <đã đọc> chạy NGAY
    // (không trúng hàng → 409). Nếu cha cũng dơ thì lần flush sau tăng thêm một nấc — version chỉ cần đơn điệu, không cần +1 đúng.
    static void epTangPhienBan(EntityManager em, Object e) {
        try {
            em.lock(e, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
        } catch (jakarta.persistence.OptimisticLockException | ObjectOptimisticLockingFailureException ex) {
            throw lechPhienBan();
        }
    }
}
