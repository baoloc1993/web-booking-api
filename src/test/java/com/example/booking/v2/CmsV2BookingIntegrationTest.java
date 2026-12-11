package com.example.booking.v2;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Vòng 24 (AC-109..AC-114) — Đại lý · Cấu hình Đại lý · Booking, Postgres thật.
 * Trọng tâm: server tự tính tổng (chiết khấu % theo hạng/tỷ lệ riêng), áp cấu hình (giữ chỗ, hạn thanh toán, lý do đổi
 * chiết khấu, phí huỷ), ghế trống theo đoạn chồng lấn, ngày đi đúng thứ của Nốt, đơn web v2 tự sinh booking.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CmsV2BookingIntegrationTest {
    // Server tính ngày theo giờ Việt Nam; JVM test chạy múi giờ máy (UTC) → lệch 1 ngày trong 00:00–07:00 giờ VN (vòng 28: test đỏ lúc 00:07)
    private static final java.time.ZoneId VN = java.time.ZoneId.of("Asia/Ho_Chi_Minh");


    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired private MockMvc mvc;

    private static final String IP = "10." + (int) (Math.random() * 250) + "." + (int) (Math.random() * 250);
    private static int dem = 0;
    private final ObjectMapper json = new ObjectMapper();

    private static String auth() {
        return "Basic " + Base64.getEncoder().encodeToString("admin:CHANGE_ME_IN_PROD".getBytes());
    }

    private ResultActions gui(MockHttpServletRequestBuilder rb, Object body) throws Exception {
        body = V2TestPhienBan.them(mvc, rb, body, auth());
        rb.header("Authorization", auth()).header("X-Forwarded-For", IP + "." + (dem++ / 50));
        if (body != null) rb.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(rb);
    }

    private JsonNode doc(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private JsonNode tao(String path, Map<String, Object> body) throws Exception {
        var r = gui(post("/api/v2/admin/" + path), body);
        if (r.andReturn().getResponse().getStatus() != 201) {
            throw new AssertionError("POST " + path + " -> " + r.andReturn().getResponse().getStatus() + " " + r.andReturn().getResponse().getContentAsString());
        }
        return doc(r);
    }

    private static String uniq() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    // ---- dữ liệu nền ----

    private record Nen(String dv, String lx, String bg) {}

    private Nen nen() throws Exception {
        var dv = tao("dich-vu", Map.of("ten", "DV " + uniq(), "trangThai", "hoat_dong")).get("id").asText();
        var lx = tao("loai-xe", Map.of("ten", "LX " + uniq(), "soCho", 45, "dichVuId", dv, "trangThai", "hoat_dong")).get("id").asText();
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", "BG " + uniq());
        m.put("dichVuId", dv);
        m.put("loaiXeId", lx);
        m.put("giaNl", 1_000_000);
        m.put("giaTe", 800_000);
        m.put("giaEb", 100_000);
        m.put("muaApDung", "ca_nam");
        m.put("tuNgay", "2026-01-01");
        m.put("denNgay", "2030-12-31");
        m.put("trangThai", "hoat_dong");
        return new Nen(dv, lx, tao("bang-gia", m).get("id").asText());
    }

    private String diem(String ten) throws Exception {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten + " " + uniq());
        m.put("loaiDiem", "don_tra");
        m.put("quocGia", "Nhật Bản");
        m.put("thanhPho", "Osaka");
        m.put("trangThai", "hoat_dong");
        return tao("diem", m).get("id").asText();
    }

    private String chang(Nen n, String di, String den) throws Exception {
        var m = new LinkedHashMap<String, Object>();
        m.put("diemDiId", di);
        m.put("diemDenId", den);
        m.put("dichVuId", n.dv());
        m.put("loaiXeId", n.lx());
        m.put("bangGiaId", n.bg());
        m.put("trangThai", "hoat_dong");
        return tao("chang", m).get("id").asText();
    }

    private record TuyenMau(String id, List<String> diem, String notId, LocalDate ngay) {}

    // Tuyến 3 chặng A→B→C→D, Nốt chạy thứ 2, xe `soGhe` ghế; ngày = thứ 2 cách hôm nay ≥ 40 ngày
    private TuyenMau tuyenCoNot(int soGhe) throws Exception {
        var n = nen();
        var a = diem("A"); var b = diem("B"); var c = diem("C"); var d = diem("D");
        var c1 = chang(n, a, b); var c2 = chang(n, b, c); var c3 = chang(n, c, d);
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", "Tuyến " + uniq());
        m.put("mau", "do");
        m.put("dieuChinhGia", 0);
        m.put("changIds", List.of(c1, c2, c3));
        m.put("trangThai", "hoat_dong");
        var tuyenId = tao("tuyen", m).get("id").asText();
        var xe = new LinkedHashMap<String, Object>();
        xe.put("bienKiemSoat", "51X-" + uniq());
        xe.put("hangXe", "Toyota");
        xe.put("loaiXeId", n.lx());
        xe.put("soGhe", soGhe);
        xe.put("trangThai", "dang_chay");
        var xeId = tao("xe", xe).get("id").asText();
        var not = new LinkedHashMap<String, Object>();
        not.put("ten", "Nốt " + uniq());
        not.put("gioXuatPhat", String.format("%02d:%02d", 5 + new Random().nextInt(14), new Random().nextInt(60)));
        not.put("xeId", xeId);
        not.put("cacThu", List.of("t2"));
        not.put("trangThai", "hoat_dong");
        var notId = doc(gui(post("/api/v2/admin/tuyen/" + tuyenId + "/not"), not).andExpect(status().isCreated())).get("id").asText();
        var ngay = LocalDate.now(VN).plusDays(40).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        return new TuyenMau(tuyenId, List.of(a, b, c, d), notId, ngay);
    }

    private String tourXuatBan() throws Exception {
        var n = nen();
        var a = diem("Đón"); var b = diem("Tham quan");
        var c1 = chang(n, a, b);
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", "Tuyến T " + uniq());
        m.put("mau", "do");
        m.put("dieuChinhGia", 0);
        m.put("changIds", List.of(c1));
        m.put("trangThai", "hoat_dong");
        var t1 = tao("tuyen", m).get("id").asText();
        var body = new LinkedHashMap<String, Object>();
        body.put("ten", "Tour booking " + uniq());
        body.put("diemXuatPhatId", a);
        body.put("soNgay", 1);
        body.put("soDem", 0);
        body.put("tanSuat", "Thứ 2 hàng tuần");
        body.put("gios", List.of("08:00"));
        body.put("dichVuId", n.dv());
        body.put("loaiXeId", n.lx());
        body.put("bangGiaId", n.bg());
        body.put("tuyenIds", List.of(t1));
        body.put("changs", List.of(Map.of("tuyenId", t1, "changId", c1, "thu", "t2", "mocGios", List.of(Map.of("gio", "08:00", "hoatDong", "Đón")))));
        body.put("diemDuLichIds", List.of());
        body.put("diemDungIds", List.of());
        body.put("bangGiaNoiDung", List.of());
        body.put("addons", List.of());
        body.put("trangThai", "da_xuat_ban");
        return tao("tour", body).get("id").asText();
    }

    private Map<String, Object> daiLyBody(String ma, String hang, Object tyLe) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ma", ma);
        m.put("ten", "Đại lý " + ma);
        m.put("hang", hang);
        m.put("nguoiDaiDien", "Nguyễn Minh Anh");
        m.put("thiTruong", "Nhật Bản");
        m.put("soDienThoai", "+81 90 1234 5678");
        m.put("email", "dl@example.com");
        m.put("diaChi", "Tokyo");
        if (tyLe != null) m.put("tyLeChietKhau", tyLe);
        m.put("trangThai", "hoat_dong");
        return m;
    }

    private static Map<String, Object> khach(String ten, String loai, String sdt) {
        var m = new LinkedHashMap<String, Object>();
        m.put("hoTen", ten);
        m.put("loaiGia", loai);
        m.put("gioiTinh", "nam");
        if (sdt != null) m.put("soDienThoai", sdt);
        return m;
    }

    private Map<String, Object> bookingTour(String tourId, String daiLyId, LocalDate ngay, long goc) {
        var m = new LinkedHashMap<String, Object>();
        m.put("khoaChongTrung", UUID.randomUUID().toString());
        m.put("nguon", daiLyId == null ? "khach_tu_dat" : "dai_ly");
        if (daiLyId != null) m.put("daiLyId", daiLyId);
        m.put("kenh", daiLyId == null ? "tong_dai" : "website_b2b");
        m.put("hinhThuc", "tour");
        m.put("tourId", tourId);
        m.put("ngayKhoiHanh", ngay.toString());
        m.put("khach", List.of(khach("Nguyễn Huy Hoàng", "nguoi_lon", "0901234567"), khach("Trần Mai", "nguoi_lon", null), khach("Bé Khang", "tre_em_ghe", null)));
        m.put("nguoiDatTen", "Nguyễn Huy Hoàng");
        m.put("nguoiDatSdt", "0901234567");
        m.put("tongGoc", goc);
        m.put("phuThu", 0);
        m.put("trangThaiTt", "chua");
        m.put("trangThai", "xac_nhan");
        return m;
    }

    private Map<String, Object> bookingDoan(TuyenMau t, int len, int xuong, int soNguoiLon) {
        var m = new LinkedHashMap<String, Object>();
        m.put("khoaChongTrung", UUID.randomUUID().toString());
        m.put("nguon", "khach_tu_dat");
        m.put("kenh", "tong_dai");
        m.put("hinhThuc", "doan");
        m.put("tuyenId", t.id());
        m.put("notId", t.notId());
        m.put("ngayDi", t.ngay().toString());
        m.put("diemLenId", t.diem().get(len));
        m.put("diemXuongId", t.diem().get(xuong));
        var ks = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < soNguoiLon; i++) ks.add(khach("Khách " + i, "nguoi_lon", i == 0 ? "0902345678" : null));
        ks.add(khach("Em bé", "em_be", null));
        m.put("khach", ks);
        m.put("nguoiDatTen", "Đỗ Anh Tuấn");
        m.put("nguoiDatSdt", "0902345678");
        m.put("tongGoc", 1_000_000);
        m.put("trangThaiTt", "chua");
        m.put("trangThai", "xac_nhan");
        return m;
    }

    // ---------------------------------------------------------------- Đại lý

    @Test
    void daiLy_crud_maTrung_tyLeTheoHang_xoaKhiCoBooking409() throws Exception {
        var ma = "DL-" + uniq().toUpperCase();
        // bỏ trống tỷ lệ → lấy mức theo hạng của cấu hình mặc định (chiến lược 15%)
        var d = tao("dai-ly", daiLyBody(ma, "chien_luoc", null));
        assertEquals(0, d.get("tyLeChietKhau").decimalValue().compareTo(java.math.BigDecimal.valueOf(15)));
        assertEquals(0, d.get("congNo").asLong());
        gui(post("/api/v2/admin/dai-ly"), daiLyBody(ma.toLowerCase(), "ctv", 7))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("ma:")));
        gui(post("/api/v2/admin/dai-ly"), daiLyBody("DL-" + uniq(), "tieu_chuan", 120))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("tyLeChietKhau:")));
        var thieu = daiLyBody("DL-" + uniq(), "tieu_chuan", 12);
        thieu.remove("email");
        gui(post("/api/v2/admin/dai-ly"), thieu).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("email")));

        var id = d.get("id").asText();
        var sua = daiLyBody(ma, "chien_luoc", 18);
        sua.put("ten", "Sakura Travel Tokyo");
        gui(put("/api/v2/admin/dai-ly/" + id), sua).andExpect(status().isOk()).andExpect(jsonPath("$.ten").value("Sakura Travel Tokyo"))
                .andExpect(jsonPath("$.tyLeChietKhau").value(18));

        var tour = tourXuatBan();
        tao("booking", bookingTour(tour, id, LocalDate.now(VN).plusDays(60), 13_200_000));
        var ds = doc(gui(get("/api/v2/admin/dai-ly"), null));
        JsonNode dong = null;
        for (var x : ds) if (x.get("id").asText().equals(id)) dong = x;
        assertNotNull(dong);
        assertEquals(10_824_000, dong.get("congNo").asLong());   // 13.200.000 × (1 − 18%)
        gui(delete("/api/v2/admin/dai-ly/" + id), null).andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("booking")));
    }

    // ---------------------------------------------------------------- Cấu hình

    @Test
    void cauHinh_macDinh_luu_khoaLacQuan_loiDungTab() throws Exception {
        var goc = doc(gui(get("/api/v2/admin/cau-hinh-dai-ly"), null));
        var ch = goc.get("cauHinh");
        if (goc.get("macDinh").asBoolean()) {
            assertEquals(15, ch.get("chietKhau").get("chienLuoc").asInt());
            assertEquals(8, ch.get("giuCho").get("soKhachToiDa").asInt());
            assertEquals(100, ch.get("huyTour").get("duoi7").asInt());
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> m = json.convertValue(ch, Map.class);
        @SuppressWarnings("unchecked")
        var huy = (Map<String, Object>) m.get("huyTour");
        huy.put("tu7Den14", 150);
        var body = new LinkedHashMap<String, Object>();
        body.put("cauHinh", m);
        body.put("version", goc.get("version").asLong());
        gui(put("/api/v2/admin/cau-hinh-dai-ly"), body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("huyTour.tu7Den14:")));
        huy.put("tu7Den14", 50);
        var luu = doc(gui(put("/api/v2/admin/cau-hinh-dai-ly"), body).andExpect(status().isOk()));
        assertFalse(luu.get("macDinh").asBoolean());
        // gửi lại version cũ → 409
        gui(put("/api/v2/admin/cau-hinh-dai-ly"), body).andExpect(status().isConflict());
    }

    // ---------------------------------------------------------------- Booking theo Tour

    @Test
    void bookingTour_tongServerTinh_khachTuDatKhongCk_lyDoDoiCk_phiHuy_chongTrung() throws Exception {
        var tour = tourXuatBan();
        var dl = tao("dai-ly", daiLyBody("DL-" + uniq(), "tieu_chuan", 12)).get("id").asText();
        var ngay = LocalDate.now(VN).plusDays(60);

        // client gửi tổng thấp hơn: bị bỏ qua — server tự tính 13.200.000 × 88%
        var body = bookingTour(tour, dl, ngay, 13_200_000);
        body.put("tongThanhToan", 1);
        var b = tao("booking", body);
        assertEquals(11_616_000, b.get("tongThanhToan").asLong());
        assertTrue(b.get("ma").asText().matches("^OT-\\d{4}-\\d{4,}$"));
        assertEquals(ngay.minusDays(15).toString(), b.get("hanThanhToan").asText());   // hạn gợi ý 15 ngày trước khởi hành

        // gửi lại cùng khoaChongTrung → 200, cùng mã
        var lai = doc(gui(post("/api/v2/admin/booking"), body).andExpect(status().isOk()));
        assertEquals(b.get("ma").asText(), lai.get("ma").asText());

        // khách tự đặt mà có chiết khấu → 400
        var tuDat = bookingTour(tour, null, ngay, 5_000_000);
        tuDat.put("chietKhau", 10);
        gui(post("/api/v2/admin/booking"), tuDat).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("chietKhau:")));

        // đổi chiết khấu khi cấu hình bật "yêu cầu lý do" (mặc định) → thiếu lý do 400, có lý do → nhật ký ghi lại
        var id = b.get("id").asText();
        var sua = bookingTour(tour, dl, ngay, 13_200_000);
        sua.put("chietKhau", 20);
        gui(put("/api/v2/admin/booking/" + id), sua).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("lyDoDoiCk:")));
        sua.put("lyDoDoiCk", "Đoàn lớn");
        var daSua = doc(gui(put("/api/v2/admin/booking/" + id), sua).andExpect(status().isOk()));
        assertEquals(10_560_000, daSua.get("tongThanhToan").asLong());
        assertTrue(daSua.get("nhatKy").asText().contains("Chiết khấu: 12% → 20%"));
        assertTrue(daSua.get("nhatKy").asText().contains("Đoàn lớn"));

        // huỷ khi còn 60 ngày → phí 0% (trước 30 ngày)
        sua.put("trangThai", "da_huy");
        var huy = doc(gui(put("/api/v2/admin/booking/" + id), sua).andExpect(status().isOk()));
        assertEquals(0, huy.get("phiHuy").asLong());

        // giữ chỗ quá sát ngày (mặc định phải ≥ 22 ngày) → 400; cận ngày không nhập hạn → 400
        var gan = bookingTour(tour, dl, LocalDate.now(VN).plusDays(10), 1_000_000);
        gan.put("trangThai", "giu_cho");
        gan.put("hanThanhToan", LocalDate.now(VN).plusDays(3).toString());
        gui(post("/api/v2/admin/booking"), gan).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("trangThai:")));
        gan.put("trangThai", "xac_nhan");
        gan.remove("hanThanhToan");
        gui(post("/api/v2/admin/booking"), gan).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("hanThanhToan:")));

        // gợi ý giá: 2 NL + 1 TE + 1 EB theo bảng giá tour
        var goiY = doc(gui(get("/api/v2/admin/booking/goi-y-gia?hinhThuc=tour&tourId=" + tour + "&nl=2&te=1&eb=1"), null));
        assertEquals(2_900_000, goiY.get("tongGoc").asLong());
    }

    // ---------------------------------------------------------------- Booking tự chọn đón–trả

    @Test
    void bookingDoan_saiThu_diemNguoc_gheTheoDoanChongLan() throws Exception {
        var t = tuyenCoNot(3);

        var saiThu = bookingDoan(t, 0, 1, 1);
        saiThu.put("ngayDi", t.ngay().plusDays(1).toString());
        gui(post("/api/v2/admin/booking"), saiThu).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("ngayDi:")));

        gui(post("/api/v2/admin/booking"), bookingDoan(t, 2, 1, 1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("diemXuongId:")));

        // A→C: 2 người lớn + 1 em bé (em bé không chiếm ghế) → còn 1 ghế trên A→C
        var b1 = tao("booking", bookingDoan(t, 0, 2, 2));
        assertEquals(1, b1.get("changTu").asInt());
        assertEquals(2, b1.get("changDen").asInt());
        var cho = doc(gui(get("/api/v2/admin/booking/cho-trong?tuyenId=" + t.id() + "&notId=" + t.notId() + "&ngayDi=" + t.ngay()
                + "&diemLenId=" + t.diem().get(1) + "&diemXuongId=" + t.diem().get(2)), null));
        assertEquals(3, cho.get("soGhe").asInt());
        assertEquals(1, cho.get("conTrong").asInt());
        assertEquals(1, cho.get("changDiQua").size());

        // B→C cần 2 ghế, chỉ còn 1 → 400; C→D không chồng lấn → đủ 3 ghế
        gui(post("/api/v2/admin/booking"), bookingDoan(t, 1, 2, 2)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Chỉ còn 1 ghế")));
        tao("booking", bookingDoan(t, 2, 3, 3));

        // huỷ b1 → ghế A→C trả lại
        var huy = bookingDoan(t, 0, 2, 2);
        huy.put("trangThai", "da_huy");
        gui(put("/api/v2/admin/booking/" + b1.get("id").asText()), huy).andExpect(status().isOk());
        tao("booking", bookingDoan(t, 1, 2, 2));

        // nốt đã có booking → không xoá được
        gui(delete("/api/v2/admin/tuyen/" + t.id() + "/not/" + t.notId()), null).andExpect(status().isConflict());
    }

    // ---------------------------------------------------------------- Đơn web → booking + thống kê

    @Test
    void donWebV2_tuSinhBookingKhachTuDat_thongKeDem() throws Exception {
        var tour = tourXuatBan();
        var truoc = doc(gui(get("/api/v2/admin/booking/thong-ke"), null));
        var chiTiet = json.readTree(mvc.perform(get("/api/v2/public/tours/" + tour).header("X-Forwarded-For", IP + ".250"))
                .andReturn().getResponse().getContentAsString());
        var ngayId = chiTiet.get("lichTrinh").get(0).get("id").asText();
        var don = new LinkedHashMap<String, Object>();
        don.put("tourId", tour);
        don.put("ngayLichTrinhId", ngayId);
        don.put("ngayThamGia", LocalDate.now(VN).plusDays(20).toString());
        don.put("soNguoiLon", 2);
        don.put("soTreEm", 1);
        don.put("soTreDuoi2", 0);
        don.put("phuongThuc", "CHUYEN_KHOAN");
        don.put("hoTen", "Lê Thùy Dương");
        don.put("soDienThoai", "0903123456");
        don.put("email", "duong" + uniq() + "@example.com");
        var r = mvc.perform(post("/api/v2/public/don-hang").header("X-Forwarded-For", IP + ".251")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(don)));
        var phanHoi = r.andReturn().getResponse();
        assertEquals(201, phanHoi.getStatus(), phanHoi.getContentAsString());
        var maDon = json.readTree(phanHoi.getContentAsString()).get("maDon").asText();

        var ds = doc(gui(get("/api/v2/admin/booking?nguon=khach_tu_dat&kenh=cong_khach_hang"), null));
        JsonNode bk = null;
        for (var x : ds) if (maDon.equals(x.path("maDonHang").asText())) bk = x;
        assertNotNull(bk, "đơn web phải sinh booking");
        assertEquals(3, bk.get("soKhach").asInt());
        assertEquals(2_800_000, bk.get("tongThanhToan").asLong());
        assertEquals("cho_thanh_toan", bk.get("trangThai").asText());
        assertTrue(bk.get("daiLy").isNull());

        var sau = doc(gui(get("/api/v2/admin/booking/thong-ke"), null));
        assertEquals(truoc.get("tong").asLong() + 1, sau.get("tong").asLong());
        assertEquals(truoc.get("khachTuDat").asLong() + 1, sau.get("khachTuDat").asLong());

        // tìm theo tên khách, không dấu
        var tim = doc(gui(get("/api/v2/admin/booking?q=thuy duong"), null));
        assertTrue(tim.size() >= 1);

        // guest không vào được
        mvc.perform(get("/api/v2/admin/booking").header("X-Forwarded-For", IP + ".252")).andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- đầu vào xấu (dogfood đợt 1)

    @Test
    void sdtToanChu_vaTongGocKhong_bi400DungO() throws Exception {
        var xau = daiLyBody("DL-" + uniq(), "tieu_chuan", 12);
        xau.put("soDienThoai", "abc");
        gui(post("/api/v2/admin/dai-ly"), xau).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("soDienThoai:")));

        var tour = tourXuatBan();
        var dl = tao("dai-ly", daiLyBody("DL-" + uniq(), "tieu_chuan", 12)).get("id").asText();
        var khong = bookingTour(tour, dl, LocalDate.now(VN).plusDays(60), 0);
        gui(post("/api/v2/admin/booking"), khong).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("tongGoc:")));
        var sdtXau = bookingTour(tour, dl, LocalDate.now(VN).plusDays(60), 1_000_000);
        sdtXau.put("nguoiDatSdt", "không có số");
        gui(post("/api/v2/admin/booking"), sdtXau).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("nguoiDatSdt:")));
    }

    @Test
    void cauHinh_choTrongVaAm_400_khongPhaiIm() throws Exception {
        var goc = doc(gui(get("/api/v2/admin/cau-hinh-dai-ly"), null));
        @SuppressWarnings("unchecked")
        Map<String, Object> m = json.convertValue(goc.get("cauHinh"), Map.class);
        @SuppressWarnings("unchecked")
        var huy = (Map<String, Object>) m.get("huyTour");
        huy.put("duoi7", null);   // FE gửi null khi ô là chữ/trống
        var body = new LinkedHashMap<String, Object>();
        body.put("cauHinh", m);
        body.put("version", goc.get("version").asLong());
        gui(put("/api/v2/admin/cau-hinh-dai-ly"), body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("huyTour.duoi7:")));
    }

    // ---------------------------------------------------------------- siết chặt theo dogfood đợt 2 (breaker)

    @Test
    void sietChat_nguoiLonDiKem_tenVoHinh_ngayQuaKhu_hanSauKhoiHanh_giuChoNhatQuan_tran() throws Exception {
        var tour = tourXuatBan();
        var dl = tao("dai-ly", daiLyBody("DL-" + uniq(), "tieu_chuan", 12)).get("id").asText();
        var ngay = LocalDate.now(VN).plusDays(60);

        var embe = bookingTour(tour, dl, ngay, 1_000_000);
        embe.put("khach", List.of(khach("Bé A", "em_be", "0901234567")));
        gui(post("/api/v2/admin/booking"), embe).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("khach:")));

        var voHinh = bookingTour(tour, dl, ngay, 1_000_000);
        voHinh.put("nguoiDatTen", "​​");
        gui(post("/api/v2/admin/booking"), voHinh).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("nguoiDatTen:")));
        var dlVoHinh = daiLyBody("DL-" + uniq(), "tieu_chuan", 12);
        dlVoHinh.put("ten", "​​");
        gui(post("/api/v2/admin/dai-ly"), dlVoHinh).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("ten:")));

        var quaKhu = bookingTour(tour, dl, LocalDate.now(VN).minusDays(5), 1_000_000);
        gui(post("/api/v2/admin/booking"), quaKhu).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("ngayKhoiHanh:")));
        quaKhu.put("trangThai", "hoan_tat");   // ghi nhận booking đã hoàn tất thì được
        quaKhu.put("khoaChongTrung", UUID.randomUUID().toString());
        gui(post("/api/v2/admin/booking"), quaKhu).andExpect(status().isCreated());

        var hanSau = bookingTour(tour, dl, ngay, 1_000_000);
        hanSau.put("hanThanhToan", ngay.plusDays(1).toString());
        gui(post("/api/v2/admin/booking"), hanSau).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("hanThanhToan:")));

        // giữ chỗ: hạn thanh toán tự điền (ngày − 15) bị kẹp về hôm nay + 7; tự nhập xa hơn thì 400
        var giu = bookingTour(tour, dl, ngay, 1_000_000);
        giu.put("trangThai", "giu_cho");
        var b = tao("booking", giu);
        assertEquals(LocalDate.now(VN).plusDays(7).toString(), b.get("hanThanhToan").asText());
        var giuXa = bookingTour(tour, dl, ngay, 1_000_000);
        giuXa.put("trangThai", "giu_cho");
        giuXa.put("hanThanhToan", LocalDate.now(VN).plusDays(30).toString());
        gui(post("/api/v2/admin/booking"), giuXa).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("hanThanhToan:")));

        var lon = bookingTour(tour, dl, ngay, 20_000_000_000L);
        gui(post("/api/v2/admin/booking"), lon).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("tongGoc:")));
        gui(get("/api/v2/admin/booking/goi-y-gia?hinhThuc=tour&tourId=" + tour + "&nl=2147483647&te=2147483647"), null)
                .andExpect(status().isBadRequest());
    }

    @Test
    void choTrong_ngaySaiThu_400_vaBookingDonWebKhongDoiNguon() throws Exception {
        var t = tuyenCoNot(5);
        gui(get("/api/v2/admin/booking/cho-trong?tuyenId=" + t.id() + "&notId=" + t.notId() + "&ngayDi=" + t.ngay().plusDays(1)
                + "&diemLenId=" + t.diem().get(0) + "&diemXuongId=" + t.diem().get(1)), null)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("ngayDi:")));

        var tour = tourXuatBan();
        var dl = tao("dai-ly", daiLyBody("DL-" + uniq(), "tieu_chuan", 12)).get("id").asText();
        var ct = json.readTree(mvc.perform(get("/api/v2/public/tours/" + tour).header("X-Forwarded-For", IP + ".240"))
                .andReturn().getResponse().getContentAsString());
        var don = new LinkedHashMap<String, Object>();
        don.put("tourId", tour);
        don.put("ngayLichTrinhId", ct.get("lichTrinh").get(0).get("id").asText());
        don.put("ngayThamGia", LocalDate.now(VN).plusDays(25).toString());
        don.put("soNguoiLon", 1);
        don.put("soTreEm", 0);
        don.put("soTreDuoi2", 0);
        don.put("phuongThuc", "CHUYEN_KHOAN");
        don.put("hoTen", "Web Khách");
        don.put("soDienThoai", "0903123456");
        don.put("email", "web" + uniq() + "@example.com");
        var kq = mvc.perform(post("/api/v2/public/don-hang").header("X-Forwarded-For", IP + ".241")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(don))).andReturn().getResponse();
        assertEquals(201, kq.getStatus(), kq.getContentAsString());
        var maDon = json.readTree(kq.getContentAsString()).get("maDon").asText();
        String id = null;
        for (var x : doc(gui(get("/api/v2/admin/booking?nguon=khach_tu_dat"), null))) if (maDon.equals(x.path("maDonHang").asText())) id = x.get("id").asText();
        assertNotNull(id);
        // đổi nguồn/gắn đại lý cho booking sinh từ đơn web → 400 nêu rõ ô, không im lặng
        gui(put("/api/v2/admin/booking/" + id), bookingTour(tour, dl, LocalDate.now(VN).plusDays(25), 1_000_000))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("nguon:")));
    }
}
