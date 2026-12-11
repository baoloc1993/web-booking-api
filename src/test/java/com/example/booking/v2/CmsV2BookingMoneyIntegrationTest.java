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
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Vòng 24 pha P1 — luồng TIỀN và DỮ LIỆU của Booking · Đại lý · Cấu hình Đại lý, bổ sung cho CmsV2BookingIntegrationTest
 * (không lặp lại ca đã có ở đó). Postgres thật. Mọi test tự tạo dữ liệu; test nào đổi Cấu hình Đại lý (dòng duy nhất,
 * dùng chung) thì đặt lại về mặc định ở finally để không làm lệch test khác.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CmsV2BookingMoneyIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired private MockMvc mvc;

    private static final AtomicInteger DEM = new AtomicInteger();
    private final ObjectMapper json = new ObjectMapper();

    private static String auth() {
        return "Basic " + Base64.getEncoder().encodeToString("admin:CHANGE_ME_IN_PROD".getBytes());
    }

    // mỗi lời gọi một IP riêng — không chạm giới hạn tốc độ theo IP, an toàn khi gọi từ nhiều luồng
    private static String ip() {
        int n = DEM.incrementAndGet();
        return "13." + (n / 62500 % 250) + "." + (n / 250 % 250) + "." + (n % 250);
    }

    private ResultActions gui(MockHttpServletRequestBuilder rb, Object body) throws Exception {
        rb.header("Authorization", auth()).header("X-Forwarded-For", ip());
        if (body != null) rb.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(rb);
    }

    private int guiMa(MockHttpServletRequestBuilder rb, Object body) throws Exception {
        return gui(rb, body).andReturn().getResponse().getStatus();
    }

    private JsonNode doc(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private JsonNode tao(String path, Map<String, Object> body) throws Exception {
        var r = gui(post("/api/v2/admin/" + path), body);
        var p = r.andReturn().getResponse();
        if (p.getStatus() != 201) throw new AssertionError("POST " + path + " -> " + p.getStatus() + " " + p.getContentAsString());
        return doc(r);
    }

    private static String uniq() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    /** Chạy các việc cùng lúc (chốt chặn bằng latch) và trả danh sách kết quả theo thứ tự. */
    private static <T> List<T> dongThoi(List<Callable<T>> viecs) throws Exception {
        var pool = Executors.newFixedThreadPool(viecs.size());
        try {
            var sanSang = new CountDownLatch(viecs.size());
            var xuatPhat = new CountDownLatch(1);
            var ket = new ArrayList<Future<T>>();
            for (var v : viecs) {
                ket.add(pool.submit(() -> {
                    sanSang.countDown();
                    xuatPhat.await();
                    return v.call();
                }));
            }
            assertTrue(sanSang.await(30, TimeUnit.SECONDS));
            xuatPhat.countDown();
            var out = new ArrayList<T>();
            for (var f : ket) out.add(f.get(120, TimeUnit.SECONDS));
            return out;
        } finally {
            pool.shutdownNow();
        }
    }

    // ---- Cấu hình Đại lý ----

    private static Map<String, Object> cauHinhMacDinh() {
        var m = new LinkedHashMap<String, Object>();
        m.put("chietKhau", new LinkedHashMap<>(Map.of("chienLuoc", 15, "tieuChuan", 12, "ctv", 7, "choPhepRieng", true, "phamVi", "ve", "thoiDiemChot", "tao")));
        m.put("giuCho", new LinkedHashMap<>(Map.of("soNgayToiDa", 7, "soKhachToiDa", 8, "truocKhoiHanhToiThieu", 22, "khiHetHan", "tu_huy", "canhBao24h", true)));
        m.put("huyTour", new LinkedHashMap<>(Map.of("truoc30", 0, "tu15Den29", 30, "tu7Den14", 50, "duoi7", 100)));
        m.put("khoiHanh", new LinkedHashMap<>(Map.of("soKhachToiThieu", 20, "chotTruoc", 7, "canhBaoChuaDu", true, "tuHuy", false)));
        m.put("thanhToan", new LinkedHashMap<>(Map.of("hanTruocKhoiHanh", 15, "canNgayDuoi", 14, "laiCham", 1, "phuongThuc", "ck_the")));
        m.put("hoanTien", new LinkedHashMap<>(Map.of("soNgayXuLy", 7, "phiXuLy", 0, "phuongThuc", "goc", "capDuyet", "admin")));
        m.put("vanHanh", new LinkedHashMap<>(Map.of("hanBoSungNgaySinh", 7, "donVi", "truoc_khoi_hanh", "emailXacNhan", true, "ghiNhatKy", true, "lyDoDoiCk", true)));
        return m;
    }

    @SuppressWarnings("unchecked")
    private void luuCauHinh(Consumer<Map<String, Object>> sua) throws Exception {
        var ch = cauHinhMacDinh();
        sua.accept(ch);
        var hienTai = doc(gui(get("/api/v2/admin/cau-hinh-dai-ly"), null));
        var body = new LinkedHashMap<String, Object>();
        body.put("cauHinh", ch);
        body.put("version", hienTai.get("version").asLong());
        var r = gui(put("/api/v2/admin/cau-hinh-dai-ly"), body);
        assertEquals(200, r.andReturn().getResponse().getStatus(), r.andReturn().getResponse().getContentAsString());
    }

    @SuppressWarnings("unchecked")
    private static void datCk(Map<String, Object> ch, String khoa, Object giaTri) {
        ((Map<String, Object>) ch.get("chietKhau")).put(khoa, giaTri);
    }

    private void datLaiMacDinh() throws Exception {
        luuCauHinh(c -> {});
    }

    // ---- dữ liệu nền (cùng mô hình với CmsV2BookingIntegrationTest) ----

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

    private record TuyenMau(String id, List<String> diem, String notId, LocalDate ngay, String xeId,
                            Map<String, Object> tuyenBody, Map<String, Object> xeBody, Map<String, Object> notBody) {}

    // Tuyến A→B→C→D (3 chặng), Nốt chạy thứ 2, xe `soGhe` ghế
    private TuyenMau tuyenCoNot(int soGhe) throws Exception {
        var n = nen();
        var a = diem("A"); var b = diem("B"); var c = diem("C"); var d = diem("D");
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", "Tuyến " + uniq());
        m.put("mau", "do");
        m.put("dieuChinhGia", 0);
        m.put("changIds", List.of(chang(n, a, b), chang(n, b, c), chang(n, c, d)));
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
        var ngay = LocalDate.now().plusDays(40).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        return new TuyenMau(tuyenId, List.of(a, b, c, d), notId, ngay, xeId, m, xe, not);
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

    private Map<String, Object> daiLyBody(String hang, Object tyLe) {
        var ma = "DL-" + uniq().toUpperCase();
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
        m.put("khach", List.of(khach("Nguyễn Huy Hoàng", "nguoi_lon", "0901234567"), khach("Trần Mai", "nguoi_lon", null)));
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

    private String taoKhuyenMai(LocalDate tu, LocalDate den) throws Exception {
        var ma = "KM" + uniq().toUpperCase();
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", "Khuyến mại " + ma);
        m.put("ma", ma);
        m.put("loai", "phan_tram");
        m.put("giaTri", 10);
        m.put("doiTuong", "toan_he_thong");
        m.put("tuNgay", tu.toString());
        m.put("denNgay", den.toString());
        m.put("trangThai", "hoat_dong");
        tao("khuyen-mai", m);
        return ma;
    }

    // ================================================================ (1) Chiết khấu · phạm vi · phụ thu · mã khuyến mại

    @Test
    void tongTien_phamViVeKhacToanBo_phuThuCongNguyen_lamTronDong() throws Exception {
        var tour = tourXuatBan();
        var ngay = LocalDate.now().plusDays(60);
        var dl10 = tao("dai-ly", daiLyBody("tieu_chuan", 10)).get("id").asText();
        try {
            // phạm vi "ve" và "ve_dich_vu": chiết khấu CHỈ trên tiền gốc, phụ thu cộng nguyên → 10.000.000 × 90% + 1.000.000
            for (var phamVi : List.of("ve", "ve_dich_vu")) {
                luuCauHinh(c -> datCk(c, "phamVi", phamVi));
                var b = bookingTour(tour, dl10, ngay, 10_000_000);
                b.put("phuThu", 1_000_000);
                assertEquals(10_000_000, doc(gui(post("/api/v2/admin/booking"), b).andExpect(status().isCreated())).get("tongThanhToan").asLong(), phamVi);
            }
            // phạm vi "toan_bo": chiết khấu trên (gốc + phụ thu) → 11.000.000 × 90%
            luuCauHinh(c -> datCk(c, "phamVi", "toan_bo"));
            var b = bookingTour(tour, dl10, ngay, 10_000_000);
            b.put("phuThu", 1_000_000);
            var tao1 = doc(gui(post("/api/v2/admin/booking"), b).andExpect(status().isCreated()));
            assertEquals(9_900_000, tao1.get("tongThanhToan").asLong());

            // sửa phụ thu → server tính lại + nhật ký ghi đúng số cũ/mới
            b.put("phuThu", 2_000_000);
            b.put("version", tao1.get("version").asLong());
            var sua = doc(gui(put("/api/v2/admin/booking/" + tao1.get("id").asText()), b).andExpect(status().isOk()));
            assertEquals(10_800_000, sua.get("tongThanhToan").asLong());   // 12.000.000 × 90%
            assertTrue(sua.get("nhatKy").asText().contains("Phụ thu: 1000000 → 2000000"));

            // khách tự đặt: không chiết khấu — tổng = gốc + phụ thu ở cả hai phạm vi
            for (var phamVi : List.of("ve", "toan_bo")) {
                luuCauHinh(c -> datCk(c, "phamVi", phamVi));
                var td = bookingTour(tour, null, ngay, 5_000_000);
                td.put("phuThu", 300_000);
                assertEquals(5_300_000, doc(gui(post("/api/v2/admin/booking"), td).andExpect(status().isCreated())).get("tongThanhToan").asLong(), phamVi);
            }

            // làm tròn đồng (HALF_UP): 1.000.001 × (1 − 12,5%) = 875.000,875 → 875.001
            luuCauHinh(c -> datCk(c, "phamVi", "ve"));
            var dl125 = tao("dai-ly", daiLyBody("tieu_chuan", 12.5)).get("id").asText();
            assertEquals(875_001, doc(gui(post("/api/v2/admin/booking"), bookingTour(tour, dl125, ngay, 1_000_001)).andExpect(status().isCreated()))
                    .get("tongThanhToan").asLong());

            // chiết khấu 100%: vé miễn phí nhưng phụ thu vẫn phải trả (phạm vi "ve"); "toan_bo" thì về 0
            var dl100 = tao("dai-ly", daiLyBody("tieu_chuan", 100)).get("id").asText();
            var mp = bookingTour(tour, dl100, ngay, 4_000_000);
            mp.put("phuThu", 250_000);
            assertEquals(250_000, doc(gui(post("/api/v2/admin/booking"), mp).andExpect(status().isCreated())).get("tongThanhToan").asLong());
            luuCauHinh(c -> datCk(c, "phamVi", "toan_bo"));
            var mp2 = bookingTour(tour, dl100, ngay, 4_000_000);
            mp2.put("phuThu", 250_000);
            assertEquals(0, doc(gui(post("/api/v2/admin/booking"), mp2).andExpect(status().isCreated())).get("tongThanhToan").asLong());

            // phụ thu âm / quá lớn không lọt qua
            var am = bookingTour(tour, dl10, ngay, 1_000_000);
            am.put("phuThu", -1);
            gui(post("/api/v2/admin/booking"), am).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("phuThu:")));
        } finally {
            datLaiMacDinh();
        }
    }

    @Test
    void maKhuyenMai_chiGhiNhan_khongDoiTien_maSaiHoacHetHanBi400() throws Exception {
        var tour = tourXuatBan();
        var ngay = LocalDate.now().plusDays(60);
        var dl = tao("dai-ly", daiLyBody("tieu_chuan", 12)).get("id").asText();
        var homNay = LocalDate.now();
        var maTot = taoKhuyenMai(homNay.minusDays(1), homNay.plusDays(30));
        var maHet = taoKhuyenMai(homNay.minusDays(30), homNay.minusDays(1));

        var khong = doc(gui(post("/api/v2/admin/booking"), bookingTour(tour, dl, ngay, 10_000_000)).andExpect(status().isCreated()));
        var co = bookingTour(tour, dl, ngay, 10_000_000);
        co.put("maKhuyenMai", maTot.toLowerCase());
        var coKm = doc(gui(post("/api/v2/admin/booking"), co).andExpect(status().isCreated()));
        // mã được lưu HOA; tổng KHÔNG đổi (giảm giá = chiết khấu đại lý, mã chỉ ghi nhận — không trừ tiền hai lần)
        assertEquals(maTot, coKm.get("maKhuyenMai").asText());
        assertEquals(khong.get("tongThanhToan").asLong(), coKm.get("tongThanhToan").asLong());
        assertEquals(8_800_000, coKm.get("tongThanhToan").asLong());

        var la = bookingTour(tour, dl, ngay, 10_000_000);
        la.put("maKhuyenMai", "KHONGCO" + uniq());
        gui(post("/api/v2/admin/booking"), la).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("maKhuyenMai:")));
        var het = bookingTour(tour, dl, ngay, 10_000_000);
        het.put("maKhuyenMai", maHet);
        gui(post("/api/v2/admin/booking"), het).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("maKhuyenMai:")));
    }

    @Test
    void chotChietKhauKhiThanhToan_layTyLeHienHanhDungMotLan() throws Exception {
        var tour = tourXuatBan();
        var ngay = LocalDate.now().plusDays(60);
        try {
            luuCauHinh(c -> datCk(c, "thoiDiemChot", "thanh_toan"));
            var dl = tao("dai-ly", daiLyBody("tieu_chuan", 12));
            var dlId = dl.get("id").asText();
            var b = doc(gui(post("/api/v2/admin/booking"), bookingTour(tour, dlId, ngay, 10_000_000)).andExpect(status().isCreated()));
            assertEquals(8_800_000, b.get("tongThanhToan").asLong());

            // đại lý lên mức 20% trước khi khách trả tiền
            var sua = daiLyBody("tieu_chuan", 20);
            sua.put("ma", dl.get("ma").asText());
            sua.put("version", dl.get("version").asLong());
            gui(put("/api/v2/admin/dai-ly/" + dlId), sua).andExpect(status().isOk());

            // trả đủ → chốt theo mức hiện hành (20%) và nhật ký nói rõ; FE gửi lại chiết khấu đang lưu (12)
            var tt = bookingTour(tour, dlId, ngay, 10_000_000);
            tt.put("chietKhau", 12);
            tt.put("trangThaiTt", "du");
            tt.put("version", b.get("version").asLong());
            var chot = doc(gui(put("/api/v2/admin/booking/" + b.get("id").asText()), tt).andExpect(status().isOk()));
            assertEquals(8_000_000, chot.get("tongThanhToan").asLong());
            assertTrue(chot.get("nhatKy").asText().contains("Chốt chiết khấu khi thanh toán: 12% → 20%"));

            // đại lý xuống 5% sau đó: booking đã chốt, không bị tính lại
            var sua2 = daiLyBody("tieu_chuan", 5);
            sua2.put("ma", dl.get("ma").asText());
            sua2.put("version", doc(gui(get("/api/v2/admin/dai-ly/" + dlId), null)).get("version").asLong());
            gui(put("/api/v2/admin/dai-ly/" + dlId), sua2).andExpect(status().isOk());
            var lai = bookingTour(tour, dlId, ngay, 10_000_000);
            lai.put("chietKhau", 20);
            lai.put("trangThaiTt", "du");
            lai.put("ghiChu", "đã nhận đủ");
            lai.put("version", chot.get("version").asLong());
            var sau = doc(gui(put("/api/v2/admin/booking/" + b.get("id").asText()), lai).andExpect(status().isOk()));
            assertEquals(8_000_000, sau.get("tongThanhToan").asLong());
        } finally {
            datLaiMacDinh();
        }
    }

    // ================================================================ (2) Ghế trống · đồng thời

    @Test
    void gheCuoiCung_namRequestDongThoiCungChang_chiDungSoGheDuocDat() throws Exception {
        var t = tuyenCoNot(3);
        // 6 người cùng giành 3 ghế (mỗi booking 1 người lớn + 1 em bé không chiếm ghế)
        List<Callable<Integer>> viec = new ArrayList<>();
        for (int i = 0; i < 6; i++) viec.add(() -> guiMa(post("/api/v2/admin/booking"), bookingDoan(t, 0, 3, 1)));
        var kq = dongThoi(viec);
        long thanhCong = kq.stream().filter(s -> s == 201).count();
        long biTuChoi = kq.stream().filter(s -> s == 400).count();
        assertEquals(3, thanhCong, "chỉ được đặt đúng 3 ghế, kết quả: " + kq);
        assertEquals(3, biTuChoi, "request thua phải nhận 400 'hết ghế', không phải 500/409: " + kq);
        var cho = doc(gui(get("/api/v2/admin/booking/cho-trong?tuyenId=" + t.id() + "&notId=" + t.notId() + "&ngayDi=" + t.ngay()
                + "&diemLenId=" + t.diem().get(0) + "&diemXuongId=" + t.diem().get(3)), null));
        assertEquals(0, cho.get("conTrong").asInt());
    }

    @Test
    void haiBookingChongLanChang_haiRequestDongThoi_chiMotThanhCong() throws Exception {
        // A→C và B→D cùng chiếm chặng B→C; xe 3 ghế, mỗi bên cần 2 ghế → chỉ một bên vào được. Lặp 3 vòng để không "may mà qua".
        for (int vong = 0; vong < 3; vong++) {
            var t = tuyenCoNot(3);
            var kq = dongThoi(List.<Callable<Integer>>of(
                    () -> guiMa(post("/api/v2/admin/booking"), bookingDoan(t, 0, 2, 2)),
                    () -> guiMa(post("/api/v2/admin/booking"), bookingDoan(t, 1, 3, 2))));
            assertEquals(1, kq.stream().filter(s -> s == 201).count(), "vòng " + vong + ": " + kq);
            assertEquals(1, kq.stream().filter(s -> s == 400).count(), "vòng " + vong + ": " + kq);
        }
    }

    @Test
    void suaBookingDaChiemHetGhe_khongTuDemGheCuaChinhNo() throws Exception {
        var t = tuyenCoNot(3);
        var body = bookingDoan(t, 0, 3, 3);   // 3 người lớn lấp đầy xe
        var b = tao("booking", body);
        body.put("ghiChu", "đổi ghi chú");
        body.put("version", b.get("version").asLong());
        gui(put("/api/v2/admin/booking/" + b.get("id").asText()), body).andExpect(status().isOk());
        // trong khi đó người khác vẫn không chen được
        gui(post("/api/v2/admin/booking"), bookingDoan(t, 1, 2, 1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Chỉ còn 0 ghế")));
    }

    @Test
    void guiHaiLanDongThoiCungKhoaChongTrung_khongTaoBookingTrung_khongLoi500() throws Exception {
        var tour = tourXuatBan();
        var ngay = LocalDate.now().plusDays(60);
        var truoc = doc(gui(get("/api/v2/admin/booking/thong-ke"), null)).get("tong").asLong();
        var body = bookingTour(tour, null, ngay, 3_000_000);
        var kq = dongThoi(List.<Callable<Integer>>of(
                () -> guiMa(post("/api/v2/admin/booking"), body),
                () -> guiMa(post("/api/v2/admin/booking"), body),
                () -> guiMa(post("/api/v2/admin/booking"), body)));
        assertTrue(kq.stream().allMatch(s -> s == 200 || s == 201 || s == 409), "không được 500: " + kq);
        assertEquals(1, kq.stream().filter(s -> s == 201).count(), kq.toString());
        var sau = doc(gui(get("/api/v2/admin/booking/thong-ke"), null)).get("tong").asLong();
        assertEquals(truoc + 1, sau, "ba lần gửi cùng khoá chỉ được ra một booking");
        // gửi lại sau khi đã xong → 200 và vẫn một booking
        gui(post("/api/v2/admin/booking"), body).andExpect(status().isOk());
        assertEquals(truoc + 1, doc(gui(get("/api/v2/admin/booking/thong-ke"), null)).get("tong").asLong());
    }

    // ================================================================ (3) Khoá lạc quan

    @Test
    void khoaLacQuan_booking_versionCuHoacThieu_khongGhiDe_haiNguoiSuaCungLuc409() throws Exception {
        var tour = tourXuatBan();
        var ngay = LocalDate.now().plusDays(60);
        var dl = tao("dai-ly", daiLyBody("tieu_chuan", 12)).get("id").asText();
        var b = tao("booking", bookingTour(tour, dl, ngay, 10_000_000));
        var id = b.get("id").asText();
        var v0 = b.get("version").asLong();

        // thiếu version → 400 (không mặc định ghi đè)
        var thieu = bookingTour(tour, dl, ngay, 10_000_000);
        gui(put("/api/v2/admin/booking/" + id), thieu).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("version")));

        // hai người cùng giữ v0, cùng lúc: một thành công, một 409 — và số tiền cuối cùng là của người thắng
        List<Callable<Integer>> viec = new ArrayList<>();
        for (long goc : new long[]{20_000_000L, 30_000_000L}) {
            viec.add(() -> {
                var m = bookingTour(tour, dl, ngay, goc);
                m.put("version", v0);
                return guiMa(put("/api/v2/admin/booking/" + id), m);
            });
        }
        var kq = dongThoi(viec);
        assertEquals(1, kq.stream().filter(s -> s == 200).count(), kq.toString());
        assertEquals(1, kq.stream().filter(s -> s == 409).count(), kq.toString());
        var cuoi = doc(gui(get("/api/v2/admin/booking/" + id), null));
        assertTrue(cuoi.get("version").asLong() > v0);
        assertTrue(cuoi.get("tongGoc").asLong() == 20_000_000L || cuoi.get("tongGoc").asLong() == 30_000_000L);

        // gửi lại version cũ sau đó → 409, dữ liệu không đổi
        var cu = bookingTour(tour, dl, ngay, 99_000_000);
        cu.put("version", v0);
        gui(put("/api/v2/admin/booking/" + id), cu).andExpect(status().isConflict());
        assertEquals(cuoi.get("tongGoc").asLong(), doc(gui(get("/api/v2/admin/booking/" + id), null)).get("tongGoc").asLong());
    }

    @Test
    void khoaLacQuan_daiLy_suaVaDoiTrangThaiVoiVersionCu409() throws Exception {
        var d = tao("dai-ly", daiLyBody("tieu_chuan", 12));
        var id = d.get("id").asText();
        var v0 = d.get("version").asLong();

        var sua = daiLyBody("tieu_chuan", 15);
        sua.put("ma", d.get("ma").asText());
        sua.put("version", v0);
        var daSua = doc(gui(put("/api/v2/admin/dai-ly/" + id), sua).andExpect(status().isOk()));
        assertTrue(daSua.get("version").asLong() > v0);

        // người thứ hai vẫn cầm v0: sửa, đổi trạng thái, đều bị chặn — tỷ lệ 15% của người thứ nhất không bị ghi đè
        var ghiDe = daiLyBody("tieu_chuan", 1);
        ghiDe.put("ma", d.get("ma").asText());
        ghiDe.put("version", v0);
        gui(put("/api/v2/admin/dai-ly/" + id), ghiDe).andExpect(status().isConflict());
        gui(put("/api/v2/admin/dai-ly/" + id + "/trang-thai"), Map.of("trangThai", "ngung", "version", v0)).andExpect(status().isConflict());
        var hienTai = doc(gui(get("/api/v2/admin/dai-ly/" + id), null));
        assertEquals(15, hienTai.get("tyLeChietKhau").asInt());
        assertEquals("hoat_dong", hienTai.get("trangThai").asText());
    }

    @Test
    void khoaLacQuan_cauHinh_haiNguoiLuuCungVersion_chiMotThangVaKhongMatGiaTri() throws Exception {
        try {
            datLaiMacDinh();
            var goc = doc(gui(get("/api/v2/admin/cau-hinh-dai-ly"), null));
            var v0 = goc.get("version").asLong();
            List<Callable<Integer>> viec = new ArrayList<>();
            for (int ck : new int[]{21, 22}) {
                viec.add(() -> {
                    var ch = cauHinhMacDinh();
                    datCk(ch, "chienLuoc", ck);
                    var body = new LinkedHashMap<String, Object>();
                    body.put("cauHinh", ch);
                    body.put("version", v0);
                    return guiMa(put("/api/v2/admin/cau-hinh-dai-ly"), body);
                });
            }
            var kq = dongThoi(viec);
            assertEquals(1, kq.stream().filter(s -> s == 200).count(), kq.toString());
            assertEquals(1, kq.stream().filter(s -> s == 409).count(), kq.toString());
            var cuoi = doc(gui(get("/api/v2/admin/cau-hinh-dai-ly"), null));
            int ck = cuoi.get("cauHinh").get("chietKhau").get("chienLuoc").asInt();
            assertTrue(ck == 21 || ck == 22);
            assertTrue(cuoi.get("version").asLong() > v0);
            // thiếu version → 400
            var ch = cauHinhMacDinh();
            gui(put("/api/v2/admin/cau-hinh-dai-ly"), Map.of("cauHinh", ch)).andExpect(status().isBadRequest());
        } finally {
            datLaiMacDinh();
        }
    }

    // ================================================================ (4) Đơn web v2 → booking

    private Map<String, Object> donWeb(String tour, JsonNode chiTiet, String email, int nl, int te, int ngayToi) {
        var don = new LinkedHashMap<String, Object>();
        don.put("tourId", tour);
        don.put("ngayLichTrinhId", chiTiet.get("lichTrinh").get(0).get("id").asText());
        don.put("ngayThamGia", LocalDate.now().plusDays(ngayToi).toString());
        don.put("soNguoiLon", nl);
        don.put("soTreEm", te);
        don.put("soTreDuoi2", 0);
        don.put("phuongThuc", "CHUYEN_KHOAN");
        don.put("hoTen", "Phạm Quỳnh Như");
        don.put("soDienThoai", "0903123456");
        don.put("email", email);
        return don;
    }

    private JsonNode guiDonWeb(Map<String, Object> don) throws Exception {
        var p = mvc.perform(post("/api/v2/public/don-hang").header("X-Forwarded-For", ip())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(don))).andReturn().getResponse();
        assertEquals(201, p.getStatus(), p.getContentAsString());
        return json.readTree(p.getContentAsString());
    }

    private JsonNode chiTietTourCongKhai(String tour) throws Exception {
        return json.readTree(mvc.perform(get("/api/v2/public/tours/" + tour).header("X-Forwarded-For", ip()))
                .andReturn().getResponse().getContentAsString());
    }

    private List<JsonNode> bookingTheoMaDon(String maDon) throws Exception {
        var out = new ArrayList<JsonNode>();
        for (var x : doc(gui(get("/api/v2/admin/booking?nguon=khach_tu_dat"), null))) if (maDon.equals(x.path("maDonHang").asText())) out.add(x);
        return out;
    }

    @Test
    void donWeb_bamHaiLanLienTiep_chiMotDonVaMotBooking_tongBangTongDon() throws Exception {
        var tour = tourXuatBan();
        var ct = chiTietTourCongKhai(tour);
        var email = "nhu" + uniq() + "@example.com";
        var don = donWeb(tour, ct, email, 2, 1, 21);
        var truoc = doc(gui(get("/api/v2/admin/booking/thong-ke"), null)).get("tong").asLong();
        var r1 = guiDonWeb(don);
        var r2 = guiDonWeb(don);   // double-click: cùng nội dung trong cửa sổ chống trùng
        assertEquals(r1.get("maDon").asText(), r2.get("maDon").asText(), "bấm trùng phải trả lại đơn cũ");
        var bks = bookingTheoMaDon(r1.get("maDon").asText());
        assertEquals(1, bks.size(), "một đơn chỉ được sinh một booking");
        assertEquals(truoc + 1, doc(gui(get("/api/v2/admin/booking/thong-ke"), null)).get("tong").asLong());
        // tiền booking == tiền đơn (2 NL × 1.000.000 + 1 TE × 800.000)
        assertEquals(2_800_000, bks.get(0).get("tongThanhToan").asLong());
        assertEquals(2_800_000, bks.get(0).get("tongGoc").asLong());
        assertEquals(3, bks.get(0).get("soKhach").asInt());

        // đơn KHÁC nội dung (cùng email, cùng ngày) là yêu cầu khác → booking thứ hai, tiền theo đơn mới
        var khac = donWeb(tour, ct, email, 1, 0, 21);
        var r3 = guiDonWeb(khac);
        assertNotEquals(r1.get("maDon").asText(), r3.get("maDon").asText());
        var b3 = bookingTheoMaDon(r3.get("maDon").asText());
        assertEquals(1, b3.size());
        assertEquals(1_000_000, b3.get(0).get("tongThanhToan").asLong());
    }

    @Test
    void bookingTuDonWeb_khongGanDaiLyKhongDoiKenh_nhungSuaTrangThaiDuoc_vaTourCuaNoKhongXoaDuoc() throws Exception {
        var tour = tourXuatBan();
        var ct = chiTietTourCongKhai(tour);
        var dl = tao("dai-ly", daiLyBody("tieu_chuan", 12)).get("id").asText();
        var maDon = guiDonWeb(donWeb(tour, ct, "web" + uniq() + "@example.com", 2, 1, 25)).get("maDon").asText();
        var bk = bookingTheoMaDon(maDon).get(0);
        var id = bk.get("id").asText();
        var ngay = LocalDate.now().plusDays(25);

        // cùng nguồn nhưng gắn đại lý → 400 ô daiLyId; đổi kênh → 400 ô kenh
        var gan = bookingTour(tour, dl, ngay, 2_800_000);
        gan.put("nguon", "khach_tu_dat");
        gan.put("version", bk.get("version").asLong());
        gui(put("/api/v2/admin/booking/" + id), gan).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("daiLyId:")));
        var kenh = bookingTour(tour, null, ngay, 2_800_000);
        kenh.put("version", bk.get("version").asLong());   // bookingTour(null) đặt kenh = tong_dai
        gui(put("/api/v2/admin/booking/" + id), kenh).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("kenh:")));

        // sửa hợp lệ (giữ nguồn + kênh gốc): xác nhận thanh toán → vẫn là booking "Khách tự đặt", không chiết khấu
        var ok = bookingTour(tour, null, ngay, 2_800_000);
        ok.remove("kenh");
        ok.put("trangThaiTt", "du");
        ok.put("trangThai", "xac_nhan");
        ok.put("version", bk.get("version").asLong());
        var daSua = doc(gui(put("/api/v2/admin/booking/" + id), ok).andExpect(status().isOk()));
        assertEquals("khach_tu_dat", daSua.get("nguon").asText());
        assertEquals("cong_khach_hang", daSua.get("kenh").asText());
        assertEquals(maDon, daSua.get("maDonHang").asText());
        assertEquals(2_800_000, daSua.get("tongThanhToan").asLong());

        // tour đã có đơn web/booking → xoá 409, không mất đơn
        gui(delete("/api/v2/admin/tour/" + tour), null).andExpect(status().isConflict());
        assertEquals(1, bookingTheoMaDon(maDon).size());
    }

    // ================================================================ (5) Xoá khi đang có booking

    @Test
    void xoaDaiLyTourTuyenNot_dangCoBooking409_khongCoBookingThiXoaDuoc() throws Exception {
        var homNay = LocalDate.now();
        // --- đại lý + tour ---
        var tour = tourXuatBan();
        var dl = tao("dai-ly", daiLyBody("tieu_chuan", 12));
        var dlId = dl.get("id").asText();
        var b = tao("booking", bookingTour(tour, dlId, homNay.plusDays(60), 5_000_000));
        gui(delete("/api/v2/admin/dai-ly/" + dlId), null).andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("booking")));
        gui(delete("/api/v2/admin/tour/" + tour), null).andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("booking")));

        // huỷ booking vẫn là lịch sử công nợ/doanh thu → vẫn không xoá được
        var huy = bookingTour(tour, dlId, homNay.plusDays(60), 5_000_000);
        huy.put("trangThai", "da_huy");
        huy.put("version", b.get("version").asLong());
        gui(put("/api/v2/admin/booking/" + b.get("id").asText()), huy).andExpect(status().isOk());
        gui(delete("/api/v2/admin/dai-ly/" + dlId), null).andExpect(status().isConflict());
        gui(delete("/api/v2/admin/tour/" + tour), null).andExpect(status().isConflict());

        // lối thoát: Ngừng hoạt động đổi được, booking nguyên vẹn
        var hienTai = doc(gui(get("/api/v2/admin/dai-ly/" + dlId), null));
        gui(put("/api/v2/admin/dai-ly/" + dlId + "/trang-thai"), Map.of("trangThai", "ngung", "version", hienTai.get("version").asLong())).andExpect(status().isOk());
        gui(get("/api/v2/admin/booking/" + b.get("id").asText()), null).andExpect(status().isOk());

        // --- tuyến + nốt ---
        var t = tuyenCoNot(5);
        tao("booking", bookingDoan(t, 0, 2, 1));
        gui(delete("/api/v2/admin/tuyen/" + t.id() + "/not/" + t.notId()), null).andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("booking")));
        gui(delete("/api/v2/admin/tuyen/" + t.id()), null).andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("booking")));
        gui(get("/api/v2/admin/tuyen/" + t.id()), null).andExpect(status().isOk());

        // --- đối chứng: không có booking thì xoá được (chặn không phải do chặn bừa) ---
        var trong = tao("dai-ly", daiLyBody("ctv", null)).get("id").asText();
        gui(delete("/api/v2/admin/dai-ly/" + trong), null).andExpect(status().isNoContent());
        var tourTrong = tourXuatBan();
        gui(delete("/api/v2/admin/tour/" + tourTrong), null).andExpect(status().isNoContent());
    }

    // ================================================================ (6) Guest không token

    @Test
    void khachKhongDangNhap_moiEndpointDaiLyBookingCauHinh_deu401() throws Exception {
        var id = UUID.randomUUID();
        var body = "{}";
        var yeuCau = new ArrayList<Supplier<MockHttpServletRequestBuilder>>();
        yeuCau.add(() -> get("/api/v2/admin/dai-ly"));
        yeuCau.add(() -> get("/api/v2/admin/dai-ly/" + id));
        yeuCau.add(() -> post("/api/v2/admin/dai-ly").contentType(MediaType.APPLICATION_JSON).content(body));
        yeuCau.add(() -> put("/api/v2/admin/dai-ly/" + id).contentType(MediaType.APPLICATION_JSON).content(body));
        yeuCau.add(() -> put("/api/v2/admin/dai-ly/" + id + "/trang-thai").contentType(MediaType.APPLICATION_JSON).content(body));
        yeuCau.add(() -> delete("/api/v2/admin/dai-ly/" + id));
        yeuCau.add(() -> get("/api/v2/admin/cau-hinh-dai-ly"));
        yeuCau.add(() -> put("/api/v2/admin/cau-hinh-dai-ly").contentType(MediaType.APPLICATION_JSON).content(body));
        yeuCau.add(() -> get("/api/v2/admin/booking"));
        yeuCau.add(() -> get("/api/v2/admin/booking/thong-ke"));
        yeuCau.add(() -> get("/api/v2/admin/booking/goi-y-gia?hinhThuc=tour"));
        yeuCau.add(() -> get("/api/v2/admin/booking/cho-trong?tuyenId=" + id + "&notId=" + id + "&ngayDi=2030-01-07&diemLenId=" + id + "&diemXuongId=" + id));
        yeuCau.add(() -> get("/api/v2/admin/booking/" + id));
        yeuCau.add(() -> post("/api/v2/admin/booking").contentType(MediaType.APPLICATION_JSON).content(body));
        yeuCau.add(() -> put("/api/v2/admin/booking/" + id).contentType(MediaType.APPLICATION_JSON).content(body));
        yeuCau.add(() -> delete("/api/v2/admin/booking/" + id));
        int i = 0;
        for (var y : yeuCau) {
            var rb = y.get();
            assertEquals(401, mvc.perform(rb.header("X-Forwarded-For", ip())).andReturn().getResponse().getStatus(), "guest #" + i + " " + rb.buildRequest(new org.springframework.mock.web.MockServletContext()).getRequestURI());
            var sai = y.get();
            assertEquals(401, mvc.perform(sai.header("X-Forwarded-For", ip())
                    .header("Authorization", "Basic " + Base64.getEncoder().encodeToString("admin:sai-mat-khau".getBytes()))).andReturn().getResponse().getStatus(),
                    "sai mật khẩu #" + i);
            i++;
        }
    }

    // P1 vòng 24 — sửa Tuyến/Nốt/Xe khi còn booking đoạn chưa huỷ phải bị chặn 409 (lệch chỉ số chặng, bán vượt ghế)
    @Test
    void suaTuyenNotXe_conBookingChuaHuy409_huyXongThiSuaDuoc() throws Exception {
        var t = tuyenCoNot(10);
        var bk = doc(gui(post("/api/v2/admin/booking"), bookingDoan(t, 0, 2, 2)).andExpect(status().isCreated()));

        // Tuyến: đảo thứ tự chặng → 409; giữ nguyên danh sách chặng, đổi tên → 200
        var tuyen = new LinkedHashMap<>(t.tuyenBody());
        var dao = new ArrayList<>((List<String>) t.tuyenBody().get("changIds"));
        Collections.reverse(dao);
        tuyen.put("changIds", dao);
        tuyen.put("version", doc(gui(get("/api/v2/admin/tuyen/" + t.id()), null)).get("version").asLong());
        gui(put("/api/v2/admin/tuyen/" + t.id()), tuyen).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("booking")));
        var tenMoi = new LinkedHashMap<>(t.tuyenBody());
        tenMoi.put("ten", "Tuyến đổi tên " + uniq());
        tenMoi.put("version", doc(gui(get("/api/v2/admin/tuyen/" + t.id()), null)).get("version").asLong());
        gui(put("/api/v2/admin/tuyen/" + t.id()), tenMoi).andExpect(status().isOk());

        // Xe: giảm ghế → 409; tăng ghế → 200
        var xe = new LinkedHashMap<>(t.xeBody());
        xe.put("soGhe", 5);
        xe.put("version", doc(gui(get("/api/v2/admin/xe/" + t.xeId()), null)).get("version").asLong());
        gui(put("/api/v2/admin/xe/" + t.xeId()), xe).andExpect(status().isConflict());
        xe.put("soGhe", 12);
        xe.put("version", doc(gui(get("/api/v2/admin/xe/" + t.xeId()), null)).get("version").asLong());
        gui(put("/api/v2/admin/xe/" + t.xeId()), xe).andExpect(status().isOk());

        // Nốt: đổi ngày chạy → 409; giữ xe + ngày, đổi giờ → 200
        var not = new LinkedHashMap<>(t.notBody());
        not.put("xeId", t.xeId());
        not.put("cacThu", List.of("t2", "t4"));
        gui(put("/api/v2/admin/tuyen/" + t.id() + "/not/" + t.notId()), not).andExpect(status().isConflict());
        var gio = new LinkedHashMap<>(t.notBody());
        gio.put("xeId", t.xeId());
        gio.put("gioXuatPhat", "23:" + String.format("%02d", 10 + new Random().nextInt(40)));
        gui(put("/api/v2/admin/tuyen/" + t.id() + "/not/" + t.notId()), gio).andExpect(status().isOk());

        // Huỷ booking → không còn chiếm → giảm ghế xe được
        var huy = bookingDoan(t, 0, 2, 2);
        huy.put("trangThai", "da_huy");
        huy.put("version", bk.get("version").asLong());
        gui(put("/api/v2/admin/booking/" + bk.get("id").asText()), huy).andExpect(status().isOk());
        xe.put("soGhe", 5);
        xe.put("version", doc(gui(get("/api/v2/admin/xe/" + t.xeId()), null)).get("version").asLong());
        gui(put("/api/v2/admin/xe/" + t.xeId()), xe).andExpect(status().isOk());
    }
}
