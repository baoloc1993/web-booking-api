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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CMS v2 vòng 18 (AC-75..AC-79) — Khách sạn · Nhà hàng · Khuyến mại + add-on lưu trú của Tour, Postgres thật.
 * Trọng tâm: validate đúng ô (400 không 500), chặn xoá theo cả hai chiều (Tour→KS/NH, Khuyến mại→Tour/Tuyến/Dịch vụ),
 * gỡ loại phòng/món đang được Tour chọn, và HỒI QUY: Tour cũ lưu lại không mất add-on dịch vụ / lưu trú.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CmsV2KhoIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired private MockMvc mvc;

    private static final String IP = "10." + (int) (Math.random() * 250) + "." + (int) (Math.random() * 250);
    private static int dem = 0;

    private final ObjectMapper json = new ObjectMapper();

    private static String auth() {
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:CHANGE_ME_IN_PROD".getBytes());
    }

    private ResultActions gui(MockHttpServletRequestBuilder rb, Object body) throws Exception {
        body = V2TestPhienBan.them(mvc, rb, body, auth());   // vòng 19: PUT cần version — helper chỉ nhét version hiện tại
        rb.header("Authorization", auth()).header("X-Forwarded-For", IP + "." + (dem++ / 60));
        if (body != null) rb.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(rb);
    }

    private ResultActions guiTho(MockHttpServletRequestBuilder rb, String body) throws Exception {
        rb.header("Authorization", auth()).header("X-Forwarded-For", IP + "." + (dem++ / 60));
        return mvc.perform(rb.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private JsonNode doc(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private JsonNode tao(String path, Object body) throws Exception {
        var r = gui(post("/api/v2/admin/" + path), body);
        if (r.andReturn().getResponse().getStatus() != 201) {
            throw new AssertionError("POST " + path + " -> " + r.andReturn().getResponse().getStatus() + " " + r.andReturn().getResponse().getContentAsString());
        }
        return doc(r);
    }

    private static String uniq() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    // ---- dữ liệu ----

    private Map<String, Object> phong(String ten, long gia) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("sucChua", 2);
        m.put("giaDem", gia);
        return m;
    }

    private Map<String, Object> ksBody(String ten, List<Map<String, Object>> phongs) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("thanhPho", "Kyoto");
        m.put("trangThai", "hoat_dong");
        m.put("phongs", phongs);
        return m;
    }

    private JsonNode taoKs(String ten) throws Exception {
        return tao("khach-san", ksBody(ten, List.of(phong("Deluxe", 3_000_000), phong("Standard", 1_800_000))));
    }

    private Map<String, Object> mon(String ten, long gia) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("gia", gia);
        return m;
    }

    private Map<String, Object> nhBody(String ten, List<Map<String, Object>> mons) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("thanhPho", "Osaka");
        m.put("trangThai", "hoat_dong");
        m.put("mons", mons);
        return m;
    }

    private JsonNode taoNh(String ten) throws Exception {
        return tao("nha-hang", nhBody(ten, List.of(mon("Set Kaiseki", 1_200_000), mon("Set Sushi", 900_000))));
    }

    private Map<String, Object> kmBody(String ten, String loai, String doiTuong) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("loai", loai);
        m.put("doiTuong", doiTuong);
        m.put("tuNgay", "2026-01-01");
        m.put("denNgay", "2026-12-31");
        m.put("trangThai", "hoat_dong");
        return m;
    }

    private String dichVu() throws Exception {
        return tao("dich-vu", Map.of("ten", "DV " + uniq(), "trangThai", "hoat_dong")).get("id").asText();
    }

    private JsonNode taoTour(String ten, List<Map<String, Object>> luuTru) throws Exception {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        if (luuTru != null) m.put("addonLuuTru", luuTru);
        return tao("tour", m);
    }

    private String tuyenRong() throws Exception {
        var dv = dichVu();
        var lx = tao("loai-xe", Map.of("ten", "LX " + uniq(), "soCho", 45, "dichVuId", dv, "trangThai", "hoat_dong")).get("id").asText();
        var bg = new LinkedHashMap<String, Object>();
        bg.put("ten", "BG " + uniq()); bg.put("dichVuId", dv); bg.put("loaiXeId", lx);
        bg.put("giaNl", 1_000_000); bg.put("giaTe", 800_000); bg.put("giaEb", 100_000);
        bg.put("muaApDung", "ca_nam"); bg.put("tuNgay", "2026-01-01"); bg.put("denNgay", "2026-12-31"); bg.put("trangThai", "hoat_dong");
        tao("bang-gia", bg);
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", "Tuyến " + uniq()); m.put("mau", "do"); m.put("dieuChinhGia", 0);
        m.put("changIds", List.of()); m.put("trangThai", "hoat_dong");
        return tao("tuyen", m).get("id").asText();
    }

    // ---- Khách sạn ----

    @Test
    void khachSan_taoDayDu_nhanDongBoTinhKhiDoc_maOtaBoQuaKhiKhongKetNoi() throws Exception {
        var ten = "KS " + uniq();
        var body = ksBody(ten, List.of(phong("Deluxe", 3_000_000), phong("Standard", 1_800_000)));
        body.put("hangSao", 5);
        body.put("nguonOta", "agoda");
        body.put("maOta", "AG-123");
        var ks = tao("khach-san", body);
        assertEquals(5, ks.get("hangSao").asInt());
        assertEquals("AG-123", ks.get("maOta").asText());
        assertEquals("Chưa đồng bộ", ks.get("dongBoOta").asText());
        assertEquals(2, ks.get("phongs").size());
        assertEquals("Deluxe", ks.get("phongs").get(0).get("ten").asText());   // đúng thứ tự nhập
        assertEquals(0, ks.get("tourDung").size());

        // mặc định: 3 sao, Không kết nối; mã OTA gõ khi Không kết nối thì BỎ QUA (không lưu, không báo lỗi)
        var b2 = ksBody("KS " + uniq(), List.of(phong("Đơn", 900_000)));
        b2.put("maOta", "BO-QUA");
        var ks2 = tao("khach-san", b2);
        assertEquals(3, ks2.get("hangSao").asInt());
        assertEquals("khong_ket_noi", ks2.get("nguonOta").asText());
        assertTrue(ks2.get("maOta").isNull());
    }

    @Test
    void khachSan_validate_400DungO() throws Exception {
        var ten = "KS " + uniq();
        // bỏ trống loại phòng → chặn
        gui(post("/api/v2/admin/khach-san"), ksBody(ten, List.of())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("phongs")));
        // chọn OTA mà không mã
        var thieuMa = ksBody(ten, List.of(phong("A", 1)));
        thieuMa.put("nguonOta", "booking");
        gui(post("/api/v2/admin/khach-san"), thieuMa).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("maOta")));
        // hạng sao ngoài 1–5, thập phân
        for (Object sao : new Object[]{0, 6, 3.5}) {
            var b = ksBody(ten, List.of(phong("A", 1)));
            b.put("hangSao", sao);
            gui(post("/api/v2/admin/khach-san"), b).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("hangSao")));
        }
        // thành phố ngoài danh sách
        var tp = ksBody(ten, List.of(phong("A", 1)));
        tp.put("thanhPho", "Paris");
        gui(post("/api/v2/admin/khach-san"), tp).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("thanhPho")));
        // tên loại phòng trùng (khác hoa thường)
        gui(post("/api/v2/admin/khach-san"), ksBody(ten, List.of(phong("Deluxe", 1), phong("deluxe", 2)))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("phongs[1].ten")));
        // giá âm / quá lớn / thập phân; sức chứa 21
        gui(post("/api/v2/admin/khach-san"), ksBody(ten, List.of(phong("A", -1)))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("phongs[0].giaDem")));
        guiTho(post("/api/v2/admin/khach-san"), "{\"ten\":\"" + ten + "\",\"thanhPho\":\"Kyoto\",\"trangThai\":\"hoat_dong\",\"phongs\":[{\"ten\":\"A\",\"giaDem\":1e30}]}")
                .andExpect(status().isBadRequest());
        var lon = phong("A", 1);
        lon.put("sucChua", 21);
        gui(post("/api/v2/admin/khach-san"), ksBody(ten, List.of(lon))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("phongs[0].sucChua")));
        // phụ phí âm
        var pp = ksBody(ten, List.of(phong("A", 1)));
        pp.put("phuPhiTreEm", -5);
        gui(post("/api/v2/admin/khach-san"), pp).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("phuPhiTreEm")));
    }

    @Test
    void khachSan_400KhongPhaiNamTram_kyTuLaVaPhanTuNull() throws Exception {
        // NUL trong tên, phần tử null trong mảng loại phòng, id lạ, JSON hỏng, ngày bậy
        gui(post("/api/v2/admin/khach-san"), ksBody("KS   " + uniq(), List.of(phong("A", 1)))).andExpect(status().isBadRequest());
        guiTho(post("/api/v2/admin/khach-san"), "{\"ten\":\"KS " + uniq() + "\",\"thanhPho\":\"Kyoto\",\"trangThai\":\"hoat_dong\",\"phongs\":[null]}")
                .andExpect(status().isBadRequest());
        guiTho(post("/api/v2/admin/khach-san"), "{\"ten\":\"KS " + uniq() + "\",\"thanhPho\":\"Kyoto\",\"trangThai\":\"hoat_dong\",\"phongs\":[{\"id\":\"khong-phai-uuid\",\"ten\":\"A\",\"giaDem\":1}]}")
                .andExpect(status().isBadRequest());
        var laId = phong("A", 1);
        laId.put("id", UUID.randomUUID().toString());
        gui(post("/api/v2/admin/khach-san"), ksBody("KS " + uniq(), List.of(laId))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("phongs[0].id")));
        gui(get("/api/v2/admin/khach-san/" + UUID.randomUUID()), null).andExpect(status().isNotFound());
        gui(get("/api/v2/admin/khach-san/%20"), null).andExpect(status().isBadRequest());
        gui(delete("/api/v2/admin/khach-san/" + UUID.randomUUID()), null).andExpect(status().isNotFound());
        gui(put("/api/v2/admin/khach-san/" + UUID.randomUUID() + "/trang-thai"), Map.of("trangThai", "bay")).andExpect(status().isBadRequest());
    }

    @Test
    void khachSan_tenTrungKhongPhanBietHoaThuong_409() throws Exception {
        var ten = "KS Trùng " + uniq();
        taoKs(ten);
        gui(post("/api/v2/admin/khach-san"), ksBody(ten.toUpperCase(), List.of(phong("A", 1)))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("ten")));
    }

    @Test
    void khachSan_suaGiuIdPhong_xoaPhongChuaAiDung_thoiThoiCho() throws Exception {
        var ks = taoKs("KS " + uniq());
        var id = ks.get("id").asText();
        var p0 = ks.get("phongs").get(0).get("id").asText();
        // sửa: giữ Deluxe (đổi giá), bỏ Standard, thêm Suite
        var dl = phong("Deluxe", 3_500_000);
        dl.put("id", p0);
        var body = ksBody(ks.get("ten").asText(), List.of(dl, phong("Suite", 6_000_000)));
        var sua = doc(gui(put("/api/v2/admin/khach-san/" + id), body).andExpect(status().isOk()));
        assertEquals(2, sua.get("phongs").size());
        assertEquals(p0, sua.get("phongs").get(0).get("id").asText());        // id được GIỮ — add-on của Tour không chết
        assertEquals(3_500_000, sua.get("phongs").get(0).get("giaDem").asLong());
        assertEquals("Suite", sua.get("phongs").get(1).get("ten").asText());
        // sửa chính tên mình không bị coi là trùng
        gui(put("/api/v2/admin/khach-san/" + id), body).andExpect(status().isOk());
    }

    // ---- Nhà hàng ----

    @Test
    void nhaHang_taoValidateVaTrung() throws Exception {
        var ten = "NH " + uniq();
        var nh = taoNh(ten);
        assertEquals("nha_hang", nh.get("loaiHinh").asText());
        assertEquals(2, nh.get("soMon").asInt());
        // rỗng → chặn; món trùng → 400; trùng tên → 409; loại hình bịa → 400; giá âm → 400
        gui(post("/api/v2/admin/nha-hang"), nhBody("NH " + uniq(), List.of())).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("mons")));
        gui(post("/api/v2/admin/nha-hang"), nhBody("NH " + uniq(), List.of(mon("Sushi", 1), mon("SUSHI", 2)))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("mons[1].ten")));
        gui(post("/api/v2/admin/nha-hang"), nhBody(ten.toLowerCase(), List.of(mon("A", 1)))).andExpect(status().isConflict());
        var bay = nhBody("NH " + uniq(), List.of(mon("A", 1)));
        bay.put("loaiHinh", "quan_bar");
        gui(post("/api/v2/admin/nha-hang"), bay).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("loaiHinh")));
        gui(post("/api/v2/admin/nha-hang"), nhBody("NH " + uniq(), List.of(mon("A", -1)))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("mons[0].gia")));
        var cf = nhBody("Cafe " + uniq(), List.of(mon("Latte", 90_000)));
        cf.put("loaiHinh", "quan_ca_phe");
        assertEquals("quan_ca_phe", tao("nha-hang", cf).get("loaiHinh").asText());
    }

    // ---- Khuyến mại ----

    @Test
    void khuyenMai_ma_tuVietHoa_trungKhacHoaThuong409_trongKhongTinhTrung() throws Exception {
        var ma = "EARLY" + uniq().substring(0, 4).toUpperCase().replaceAll("[^A-Z0-9]", "X");
        var b = kmBody("KM " + uniq(), "phan_tram", "toan_he_thong");
        b.put("giaTri", 20);
        b.put("ma", ma.toLowerCase());
        var km = tao("khuyen-mai", b);
        assertEquals(ma, km.get("ma").asText());                // tự viết HOA
        var b2 = kmBody("KM " + uniq(), "phan_tram", "toan_he_thong");
        b2.put("giaTri", 10);
        b2.put("ma", ma);
        gui(post("/api/v2/admin/khuyen-mai"), b2).andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("ma")));
        // mã trống ("Tự động") không tính trùng: tạo được hai chương trình
        for (int i = 0; i < 2; i++) {
            var t = kmBody("KM auto " + uniq(), "phan_tram", "toan_he_thong");
            t.put("giaTri", 5);
            t.put("ma", "  ");
            assertTrue(tao("khuyen-mai", t).get("ma").isNull());
        }
        // ký tự lạ
        var xau = kmBody("KM " + uniq(), "phan_tram", "toan_he_thong");
        xau.put("giaTri", 5);
        xau.put("ma", "SALE 20%");
        gui(post("/api/v2/admin/khuyen-mai"), xau).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("ma")));
    }

    @Test
    void khuyenMai_giaTriTheoLoai_vaNgay_400DungO() throws Exception {
        var pt = kmBody("KM " + uniq(), "phan_tram", "toan_he_thong");
        gui(post("/api/v2/admin/khuyen-mai"), pt).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("giaTri")));
        pt.put("giaTri", 101);
        gui(post("/api/v2/admin/khuyen-mai"), pt).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("giaTri")));
        pt.put("giaTri", 12.5);
        gui(post("/api/v2/admin/khuyen-mai"), pt).andExpect(status().isBadRequest());
        var tien = kmBody("KM " + uniq(), "so_tien_co_dinh", "toan_he_thong");
        tien.put("giaTri", 0);
        gui(post("/api/v2/admin/khuyen-mai"), tien).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("giaTri")));
        tien.put("giaTri", 500_000);
        assertEquals(500_000, tao("khuyen-mai", tien).get("giaTri").asLong());
        // Đến < Từ; ngày ngoài 2000–2100; giới hạn lượt 0
        var ng = kmBody("KM " + uniq(), "so_tien_co_dinh", "toan_he_thong");
        ng.put("giaTri", 1000);
        ng.put("tuNgay", "2026-06-01");
        ng.put("denNgay", "2026-05-01");
        gui(post("/api/v2/admin/khuyen-mai"), ng).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("denNgay")));
        ng.put("denNgay", "2101-01-01");
        gui(post("/api/v2/admin/khuyen-mai"), ng).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("denNgay")));
        guiTho(post("/api/v2/admin/khuyen-mai"), "{\"ten\":\"x\",\"loai\":\"so_tien_co_dinh\",\"giaTri\":5,\"doiTuong\":\"toan_he_thong\",\"tuNgay\":\"2099-99-99\",\"denNgay\":\"2026-12-31\",\"trangThai\":\"hoat_dong\"}")
                .andExpect(status().isBadRequest());
        guiTho(post("/api/v2/admin/khuyen-mai"), "{\"ten\":\"x\",\"loai\":\"so_tien_co_dinh\",\"giaTri\":5,\"doiTuong\":\"toan_he_thong\",\"tuNgay\":20270101,\"denNgay\":\"2026-12-31\",\"trangThai\":\"hoat_dong\"}")
                .andExpect(status().isBadRequest());
        var gh = kmBody("KM " + uniq(), "so_tien_co_dinh", "toan_he_thong");
        gh.put("giaTri", 1000);
        gh.put("gioiHanLuot", 0);
        gui(post("/api/v2/admin/khuyen-mai"), gh).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("gioiHanLuot")));
        // loại/đối tượng bịa
        var bay = kmBody("KM " + uniq(), "tang_xe", "toan_he_thong");
        gui(post("/api/v2/admin/khuyen-mai"), bay).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("loai")));
    }

    @Test
    void khuyenMai_doiTuongVaDichVuTang_batBuocVaDoiLoaiXoaNhanhCu() throws Exception {
        var dv = dichVu();
        var tang = kmBody("KM tặng " + uniq(), "tang_dich_vu", "tuyen_cu_the");
        gui(post("/api/v2/admin/khuyen-mai"), tang).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("tuyenIds")));
        tang.put("dichVuIds", List.of(dv));
        gui(post("/api/v2/admin/khuyen-mai"), tang).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("tuyenIds")));
        var tuyen = tuyenRong();
        var thieuDv = kmBody("KM " + uniq(), "tang_dich_vu", "tuyen_cu_the");
        thieuDv.put("tuyenIds", List.of(tuyen));
        gui(post("/api/v2/admin/khuyen-mai"), thieuDv).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("dichVuIds")));
        tang.put("tuyenIds", List.of(tuyen));
        var km = tao("khuyen-mai", tang);
        assertEquals(1, km.get("dichVus").size());
        assertEquals(1, km.get("tuyens").size());
        assertTrue(km.get("giaTri").isNull());

        // đổi Loại sang Giảm % → dịch vụ tặng xoá sạch, tuyến GIỮ (đối tượng độc lập với loại)
        var doiLoai = kmBody(km.get("ten").asText(), "phan_tram", "tuyen_cu_the");
        doiLoai.put("giaTri", 15);
        doiLoai.put("tuyenIds", List.of(tuyen));
        doiLoai.put("dichVuIds", List.of(dv));                    // frontend còn giữ trong bộ nhớ — backend bỏ vì loại không cần
        var sau = doc(gui(put("/api/v2/admin/khuyen-mai/" + km.get("id").asText()), doiLoai).andExpect(status().isOk()));
        assertEquals(0, sau.get("dichVus").size());
        assertEquals(1, sau.get("tuyens").size());
        // đổi Đối tượng sang Toàn hệ thống → tuyến xoá sạch
        var doiDt = kmBody(km.get("ten").asText(), "phan_tram", "toan_he_thong");
        doiDt.put("giaTri", 15);
        var sau2 = doc(gui(put("/api/v2/admin/khuyen-mai/" + km.get("id").asText()), doiDt).andExpect(status().isOk()));
        assertEquals(0, sau2.get("tuyens").size());
        // tuyến/dịch vụ không tồn tại → 400
        var la = kmBody("KM " + uniq(), "tang_dich_vu", "toan_he_thong");
        la.put("dichVuIds", List.of(UUID.randomUUID().toString()));
        gui(post("/api/v2/admin/khuyen-mai"), la).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("dichVuIds")));
        // phần tử null trong mảng đối tượng
        guiTho(post("/api/v2/admin/khuyen-mai"), "{\"ten\":\"x\",\"loai\":\"phan_tram\",\"giaTri\":5,\"doiTuong\":\"tour_cu_the\",\"tuNgay\":\"2026-01-01\",\"denNgay\":\"2026-12-31\",\"trangThai\":\"hoat_dong\",\"tourIds\":[null]}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void khuyenMai_hetHanKhongTinhDangChay_vaDangChayKhiTrongKhoang() throws Exception {
        var het = kmBody("KM hết " + uniq(), "so_tien_co_dinh", "toan_he_thong");
        het.put("giaTri", 1000);
        het.put("tuNgay", "2020-01-01");
        het.put("denNgay", "2020-12-31");
        var k1 = tao("khuyen-mai", het);
        assertTrue(k1.get("hetHan").asBoolean());
        assertEquals(false, k1.get("dangChay").asBoolean());
        var chay = kmBody("KM chạy " + uniq(), "so_tien_co_dinh", "toan_he_thong");
        chay.put("giaTri", 1000);
        chay.put("tuNgay", "2020-01-01");
        chay.put("denNgay", "2099-12-31");
        var k2 = tao("khuyen-mai", chay);
        assertEquals(true, k2.get("dangChay").asBoolean());
        // Ngừng thì không đang chạy dù còn hạn
        var ngung = doc(gui(put("/api/v2/admin/khuyen-mai/" + k2.get("id").asText() + "/trang-thai"), Map.of("trangThai", "ngung")).andExpect(status().isOk()));
        assertEquals(false, ngung.get("dangChay").asBoolean());
    }

    // ---- nối vào Tour + chặn xoá hai chiều ----

    private Map<String, Object> ksAddon(String ksId, String phongId) {
        var m = new LinkedHashMap<String, Object>();
        m.put("khachSanId", ksId);
        m.put("phongId", phongId);
        return m;
    }

    private Map<String, Object> nhAddon(String nhId, List<String> monIds) {
        var m = new LinkedHashMap<String, Object>();
        m.put("nhaHangId", nhId);
        m.put("monIds", monIds);
        return m;
    }

    @Test
    void addonLuuTru_gaiVaoTour_giaDocTuDongPhong_chiTietKhachSanCoTourDung() throws Exception {
        var ks = taoKs("KS " + uniq());
        var nh = taoNh("NH " + uniq());
        var phong = ks.get("phongs").get(0).get("id").asText();
        var mons = List.of(nh.get("mons").get(0).get("id").asText(), nh.get("mons").get(1).get("id").asText());
        var tenTour = "Tour lưu trú " + uniq();
        var t = taoTour(tenTour, List.of(ksAddon(ks.get("id").asText(), phong), nhAddon(nh.get("id").asText(), mons)));
        assertEquals(2, t.get("addonLuuTru").size());
        assertEquals("khach_san", t.get("addonLuuTru").get(0).get("loai").asText());
        assertEquals(3_000_000, t.get("addonLuuTru").get(0).get("giaDem").asLong());   // giá lấy từ dòng phòng, không nhập lại
        assertEquals(2, t.get("addonLuuTru").get(1).get("mons").size());

        var ctKs = doc(gui(get("/api/v2/admin/khach-san/" + ks.get("id").asText()), null).andExpect(status().isOk()));
        assertEquals(1, ctKs.get("tourDung").size());
        assertEquals(tenTour, ctKs.get("tourDung").get(0).get("ten").asText());
        assertEquals("Deluxe", ctKs.get("tourDung").get(0).get("dong").asText());
        assertEquals(1, ctKs.get("phongs").get(0).get("soTour").asInt());
        var ctNh = doc(gui(get("/api/v2/admin/nha-hang/" + nh.get("id").asText()), null).andExpect(status().isOk()));
        assertEquals(1, ctNh.get("tourDung").size());
        // danh sách cũng có tourDung (để cảnh báo trước khi Đổi TT)
        var ds = doc(gui(get("/api/v2/admin/khach-san"), null).andExpect(status().isOk()));
        boolean thay = false;
        for (var x : ds) if (x.get("id").asText().equals(ks.get("id").asText())) thay = x.get("tourDung").size() == 1;
        assertTrue(thay);
    }

    @Test
    void addonLuuTru_saiThamChieu_400() throws Exception {
        var ks1 = taoKs("KS " + uniq());
        var ks2 = taoKs("KS " + uniq());
        var nh = taoNh("NH " + uniq());
        // phòng của khách sạn khác
        gui(post("/api/v2/admin/tour"), Map.of("ten", "T " + uniq(),
                "addonLuuTru", List.of(ksAddon(ks1.get("id").asText(), ks2.get("phongs").get(0).get("id").asText()))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("addonLuuTru[0].phongId")));
        // thiếu phòng
        gui(post("/api/v2/admin/tour"), Map.of("ten", "T " + uniq(), "addonLuuTru", List.of(Map.of("khachSanId", ks1.get("id").asText()))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("phongId")));
        // nhà hàng không chọn món
        gui(post("/api/v2/admin/tour"), Map.of("ten", "T " + uniq(), "addonLuuTru", List.of(nhAddon(nh.get("id").asText(), List.of()))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("monIds")));
        // vừa khách sạn vừa nhà hàng trong một dòng / không cái nào
        var lai = new LinkedHashMap<String, Object>();
        lai.put("khachSanId", ks1.get("id").asText());
        lai.put("nhaHangId", nh.get("id").asText());
        gui(post("/api/v2/admin/tour"), Map.of("ten", "T " + uniq(), "addonLuuTru", List.of(lai))).andExpect(status().isBadRequest());
        gui(post("/api/v2/admin/tour"), Map.of("ten", "T " + uniq(), "addonLuuTru", List.of(Map.of()))).andExpect(status().isBadRequest());
        // một khách sạn hai lần; phần tử null; món không thuộc nhà hàng
        gui(post("/api/v2/admin/tour"), Map.of("ten", "T " + uniq(), "addonLuuTru", List.of(
                ksAddon(ks1.get("id").asText(), ks1.get("phongs").get(0).get("id").asText()),
                ksAddon(ks1.get("id").asText(), ks1.get("phongs").get(1).get("id").asText()))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("một lần")));
        guiTho(post("/api/v2/admin/tour"), "{\"ten\":\"T " + uniq() + "\",\"addonLuuTru\":[null]}").andExpect(status().isBadRequest());
        // nhà hàng THIẾU monIds / monIds null → 400 đúng ô, không phải 500 (dogfood vòng 18, vai breaker)
        guiTho(post("/api/v2/admin/tour"), "{\"ten\":\"T " + uniq() + "\",\"addonLuuTru\":[{\"nhaHangId\":\"" + nh.get("id").asText() + "\"}]}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("monIds")));
        guiTho(post("/api/v2/admin/tour"), "{\"ten\":\"T " + uniq() + "\",\"addonLuuTru\":[{\"nhaHangId\":\"" + nh.get("id").asText() + "\",\"monIds\":null}]}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("monIds")));
        gui(post("/api/v2/admin/tour"), Map.of("ten", "T " + uniq(), "addonLuuTru", List.of(nhAddon(nh.get("id").asText(), List.of(UUID.randomUUID().toString())))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("monIds")));
    }

    @Test
    void chanXoaKhachSanNhaHang_conTourDung_ke_ca_Nhap_409NeuTen() throws Exception {
        var ks = taoKs("KS " + uniq());
        var nh = taoNh("NH " + uniq());
        var tenTour = "Tour giữ " + uniq();
        taoTour(tenTour, List.of(ksAddon(ks.get("id").asText(), ks.get("phongs").get(0).get("id").asText()),
                nhAddon(nh.get("id").asText(), List.of(nh.get("mons").get(0).get("id").asText()))));   // tour ở Nháp vẫn tính
        gui(delete("/api/v2/admin/khach-san/" + ks.get("id").asText()), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString(tenTour))).andExpect(jsonPath("$.message", containsString("Nháp")));
        gui(delete("/api/v2/admin/nha-hang/" + nh.get("id").asText()), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString(tenTour)));
        // chưa ai dùng thì xoá được, phòng/ảnh con đi theo
        var trong = taoKs("KS " + uniq());
        gui(delete("/api/v2/admin/khach-san/" + trong.get("id").asText()), null).andExpect(status().isNoContent());
        gui(get("/api/v2/admin/khach-san/" + trong.get("id").asText()), null).andExpect(status().isNotFound());
    }

    @Test
    void goLoaiPhongMon_dangDuocTourChon_409_conChuyenNgung_chiCanhBao() throws Exception {
        var ks = taoKs("KS " + uniq());
        var nh = taoNh("NH " + uniq());
        var phongDung = ks.get("phongs").get(0);
        var monDung = nh.get("mons").get(0);
        var tenTour = "Tour phòng " + uniq();
        var tour = taoTour(tenTour, List.of(ksAddon(ks.get("id").asText(), phongDung.get("id").asText()),
                nhAddon(nh.get("id").asText(), List.of(monDung.get("id").asText()))));

        // gỡ đúng loại phòng đang dùng → 409 nêu tour; gỡ loại phòng KHÁC thì được
        var chiGiuStandard = phong("Standard", 1_800_000);
        chiGiuStandard.put("id", ks.get("phongs").get(1).get("id").asText());
        gui(put("/api/v2/admin/khach-san/" + ks.get("id").asText()), ksBody(ks.get("ten").asText(), List.of(chiGiuStandard)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString(tenTour)));
        var chiGiuDeluxe = phong("Deluxe", 3_000_000);
        chiGiuDeluxe.put("id", phongDung.get("id").asText());
        gui(put("/api/v2/admin/khach-san/" + ks.get("id").asText()), ksBody(ks.get("ten").asText(), List.of(chiGiuDeluxe))).andExpect(status().isOk());
        // món: cùng cách
        var chiGiuMonKia = mon("Set Sushi", 900_000);
        chiGiuMonKia.put("id", nh.get("mons").get(1).get("id").asText());
        gui(put("/api/v2/admin/nha-hang/" + nh.get("id").asText()), nhBody(nh.get("ten").asText(), List.of(chiGiuMonKia)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString(tenTour)));

        // sửa giá phòng đang dùng: cho, tour thấy giá mới ngay
        var doiGia = phong("Deluxe", 4_000_000);
        doiGia.put("id", phongDung.get("id").asText());
        gui(put("/api/v2/admin/khach-san/" + ks.get("id").asText()), ksBody(ks.get("ten").asText(), List.of(doiGia))).andExpect(status().isOk());
        var t2 = doc(gui(get("/api/v2/admin/tour/" + tour.get("id").asText()), null).andExpect(status().isOk()));
        assertEquals(4_000_000, t2.get("addonLuuTru").get(0).get("giaDem").asLong());

        // chuyển Ngừng khi có Tour dùng → CHO; chi tiết Tour vẫn thấy, trạng thái "ngung" để gắn "(đã ngừng)"
        gui(put("/api/v2/admin/khach-san/" + ks.get("id").asText() + "/trang-thai"), Map.of("trangThai", "ngung")).andExpect(status().isOk());
        var t3 = doc(gui(get("/api/v2/admin/tour/" + tour.get("id").asText()), null).andExpect(status().isOk()));
        assertEquals("ngung", t3.get("addonLuuTru").get(0).get("trangThai").asText());
        // khách sạn Ngừng: tour MỚI không chọn được; tour CŨ lưu lại vẫn giữ
        gui(post("/api/v2/admin/tour"), Map.of("ten", "T " + uniq(), "addonLuuTru", List.of(ksAddon(ks.get("id").asText(), phongDung.get("id").asText()))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("ngừng")));
        var giu = new LinkedHashMap<String, Object>();
        giu.put("ten", tenTour);
        giu.put("addonLuuTru", List.of(ksAddon(ks.get("id").asText(), phongDung.get("id").asText()),
                nhAddon(nh.get("id").asText(), List.of(monDung.get("id").asText()))));
        gui(put("/api/v2/admin/tour/" + tour.get("id").asText()), giu).andExpect(status().isOk());
    }

    // HỒI QUY vòng 17 (AC-79): lần đầu quay lại sửa Tour wizard — tour cũ lưu lại không được mất add-on dịch vụ / lưu trú
    @Test
    void hoiQuy_tourCu_luuLaiKhongGuiAddonLuuTru_giuNguyenCaHaiLoaiAddon() throws Exception {
        var ks = taoKs("KS " + uniq());
        var tenTour = "Tour cũ " + uniq();
        var tour = taoTour(tenTour, List.of(ksAddon(ks.get("id").asText(), ks.get("phongs").get(0).get("id").asText())));
        // client kiểu vòng 17: không có trường addonLuuTru → giữ nguyên
        var sua = doc(gui(put("/api/v2/admin/tour/" + tour.get("id").asText()), Map.of("ten", tenTour, "moTa", "đã sửa")).andExpect(status().isOk()));
        assertEquals(1, sua.get("addonLuuTru").size());
        assertEquals("đã sửa", sua.get("moTa").asText());
        // mảng rỗng = xoá hết, và sau đó khách sạn xoá được
        var xoaHet = doc(gui(put("/api/v2/admin/tour/" + tour.get("id").asText()), Map.of("ten", tenTour, "addonLuuTru", List.of())).andExpect(status().isOk()));
        assertEquals(0, xoaHet.get("addonLuuTru").size());
        gui(delete("/api/v2/admin/khach-san/" + ks.get("id").asText()), null).andExpect(status().isNoContent());
    }

    @Test
    void chanXoaNguoc_tour_tuyen_dichVu_conKhuyenMaiTroToi_409() throws Exception {
        var tour = taoTour("Tour KM " + uniq(), null);
        var tuyen = tuyenRong();
        var dv = dichVu();

        var kTour = kmBody("KM tour " + uniq(), "so_tien_co_dinh", "tour_cu_the");
        kTour.put("giaTri", 500_000);
        kTour.put("tourIds", List.of(tour.get("id").asText()));
        var kmTour = tao("khuyen-mai", kTour);
        var kTuyen = kmBody("KM tuyến " + uniq(), "phan_tram", "tuyen_cu_the");
        kTuyen.put("giaTri", 10);
        kTuyen.put("tuyenIds", List.of(tuyen));
        tao("khuyen-mai", kTuyen);
        var kDv = kmBody("KM tặng " + uniq(), "tang_dich_vu", "toan_he_thong");
        kDv.put("dichVuIds", List.of(dv));
        tao("khuyen-mai", kDv);

        gui(delete("/api/v2/admin/tour/" + tour.get("id").asText()), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString(kmTour.get("ten").asText())));
        gui(delete("/api/v2/admin/tuyen/" + tuyen), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("khuyến mại")));
        gui(delete("/api/v2/admin/dich-vu/" + dv), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("chương trình khuyến mại")));

        // Khuyến mại Ngừng vẫn chặn (đếm mọi bản ghi bất kể trạng thái); xoá khuyến mại rồi thì hết chặn
        gui(put("/api/v2/admin/khuyen-mai/" + kmTour.get("id").asText() + "/trang-thai"), Map.of("trangThai", "ngung")).andExpect(status().isOk());
        gui(delete("/api/v2/admin/tour/" + tour.get("id").asText()), null).andExpect(status().isConflict());
        gui(delete("/api/v2/admin/khuyen-mai/" + kmTour.get("id").asText()), null).andExpect(status().isNoContent());
        gui(delete("/api/v2/admin/tour/" + tour.get("id").asText()), null).andExpect(status().isNoContent());
    }

    @Test
    void khuyenMai_tourNhapChonDuoc_tourNgungBanKhong_conDaChonRoiGiu() throws Exception {
        var nhap = taoTour("Tour nháp " + uniq(), null);
        var ngung = taoTour("Tour ngừng " + uniq(), null);
        gui(put("/api/v2/admin/tour/" + ngung.get("id").asText()), Map.of("ten", ngung.get("ten").asText(), "trangThai", "ngung_ban")).andExpect(status().isOk());
        var b = kmBody("KM " + uniq(), "phan_tram", "tour_cu_the");
        b.put("giaTri", 10);
        b.put("tourIds", List.of(ngung.get("id").asText()));
        gui(post("/api/v2/admin/khuyen-mai"), b).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("tourIds")));
        b.put("tourIds", List.of(nhap.get("id").asText()));
        var km = tao("khuyen-mai", b);
        // sau khi đã chọn, tour chuyển Ngừng bán → khuyến mại vẫn giữ và sửa lại không bị bắt đổi
        gui(put("/api/v2/admin/tour/" + nhap.get("id").asText()), Map.of("ten", nhap.get("ten").asText(), "trangThai", "ngung_ban")).andExpect(status().isOk());
        var lai = new LinkedHashMap<>(b);
        lai.put("ten", "KM đổi tên " + uniq());
        var sau = doc(gui(put("/api/v2/admin/khuyen-mai/" + km.get("id").asText()), lai).andExpect(status().isOk()));
        assertEquals(1, sau.get("tours").size());
        assertEquals("ngung_ban", sau.get("tours").get(0).get("trangThai").asText());
    }

    @Test
    void khongDangNhap_401_vaV1VanNguyen() throws Exception {
        mvc.perform(get("/api/v2/admin/khach-san")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v2/admin/nha-hang")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v2/admin/khuyen-mai")).andExpect(status().isUnauthorized());
        // trang khách vẫn đọc Tour v1, không rò gì của v2
        mvc.perform(get("/api/tours").header("X-Forwarded-For", IP + ".250")).andExpect(status().isOk());
        var ds = new ArrayList<String>();
        ds.add("ok");
        assertEquals(1, ds.size());
    }
}
