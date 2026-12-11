package com.example.booking.v2;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CMS v2 vòng 19 (AC-80, AC-82, AC-84c) — khoá lạc quan `version`, đầu vào lạ, id lạ trên đường dẫn, /tour/tuy-chon.
 * Test MỚI: tự gửi/ép thiếu/lệch `version` (không dùng V2TestPhienBan). Postgres thật, Basic Auth thật, server thật cho ca đường dẫn.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class CmsV2KhoaLacQuanIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired private MockMvc mvc;
    @LocalServerPort private int port;

    private static final String IP = "10." + (int) (Math.random() * 250) + "." + (int) (Math.random() * 250);
    private static int dem = 0;
    private static final String LECH = "version: Bản ghi vừa được người khác sửa, tải lại để xem bản mới";
    private static final String THIEU = "version: Thiếu số phiên bản, hãy tải lại trang";

    private final ObjectMapper json = new ObjectMapper();

    private static String auth() {
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:CHANGE_ME_IN_PROD".getBytes());
    }

    private ResultActions gui(MockHttpServletRequestBuilder rb, Object body) throws Exception {
        rb.header("Authorization", auth()).header("X-Forwarded-For", IP + "." + (dem++ / 60));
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

    private JsonNode doc(String path) throws Exception {
        return doc(gui(get("/api/v2/admin/" + path), null).andExpect(status().isOk()));
    }

    private static Map<String, Object> voi(Map<String, Object> body, String k, Object v) {
        var m = new LinkedHashMap<>(body);
        m.put(k, v);
        return m;
    }

    private static String uniq() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    // ---- dữ liệu nền ----

    private record Nen(String dv, String lx, String bg) {}

    private Nen nen() throws Exception {
        var dv = tao("dich-vu", Map.of("ten", "DV " + uniq(), "trangThai", "hoat_dong")).get("id").asText();
        var lx = tao("loai-xe", Map.of("ten", "LX " + uniq(), "soCho", 45, "dichVuId", dv, "trangThai", "hoat_dong")).get("id").asText();
        return new Nen(dv, lx, bangGia(dv, lx, 1_000_000, 800_000, 100_000));
    }

    private Map<String, Object> bangGiaBody(String dv, String lx, long nl, long te, long eb) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", "BG " + uniq());
        m.put("dichVuId", dv);
        m.put("loaiXeId", lx);
        m.put("giaNl", nl);
        m.put("giaTe", te);
        m.put("giaEb", eb);
        m.put("muaApDung", "ca_nam");
        m.put("tuNgay", "2026-01-01");
        m.put("denNgay", "2026-12-31");
        m.put("trangThai", "hoat_dong");
        return m;
    }

    private String bangGia(String dv, String lx, long nl, long te, long eb) throws Exception {
        return tao("bang-gia", bangGiaBody(dv, lx, nl, te, eb)).get("id").asText();
    }

    private Map<String, Object> diemBody(String loai) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", "Điểm " + uniq());
        m.put("loaiDiem", loai);
        if ("tham_quan".equals(loai)) { m.put("giaTu", 0); m.put("giaDen", 0); }
        m.put("quocGia", "Nhật Bản");
        m.put("thanhPho", "Osaka");
        m.put("trangThai", "hoat_dong");
        return m;
    }

    private JsonNode diem(String loai) throws Exception {
        return tao("diem", diemBody(loai));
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

    private Map<String, Object> tuyenBody(String ten, List<String> changIds, long dieuChinh) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("mau", "do");
        m.put("dieuChinhGia", dieuChinh);
        m.put("changIds", changIds);
        m.put("trangThai", "hoat_dong");
        return m;
    }

    private Map<String, Object> tourBody(String ten) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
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

    private Map<String, Object> phong(String ten, long gia) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("sucChua", 2);
        m.put("giaDem", gia);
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

    private Map<String, Object> kmBody(String ten, int giaTri) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("loai", "phan_tram");
        m.put("giaTri", giaTri);
        m.put("doiTuong", "toan_he_thong");
        m.put("tuNgay", "2026-01-01");
        m.put("denNgay", "2026-12-31");
        m.put("trangThai", "hoat_dong");
        return m;
    }

    private String uploadAnh() throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0, 0, 0, 0, 0};
        var r = mvc.perform(multipart("/api/v2/admin/uploads").file(new MockMultipartFile("file", "a.png", "image/png", png))
                .header("Authorization", auth())).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(r).get("url").asText();
    }

    // ================= AC-80: khoá lạc quan =================

    @Test
    void haiTab_cungSuaMotTour_tabSauNhan409_duLieuTabTruocConNguyen() throws Exception {
        var t = tao("tour", tourBody("Tour hai tab " + uniq()));
        var id = t.get("id").asText();
        var v = t.get("version").asLong();
        // hai "tab" cùng đọc bản version v
        var tabA = doc("tour/" + id);
        var tabB = doc("tour/" + id);
        assertEquals(v, tabA.get("version").asLong());
        assertEquals(v, tabB.get("version").asLong());

        var banA = voi(voi(tourBody("Tour của A " + uniq()), "soNgay", 3), "version", v);
        var sauA = doc(gui(put("/api/v2/admin/tour/" + id), banA).andExpect(status().isOk()));
        assertTrue(sauA.get("version").asLong() > v, "lưu thành công phải tăng version");

        var banB = voi(voi(tourBody("Tour của B " + uniq()), "soNgay", 9), "version", v);
        gui(put("/api/v2/admin/tour/" + id), banB).andExpect(status().isConflict()).andExpect(jsonPath("$.message", is(LECH)));

        var sau = doc("tour/" + id);
        assertEquals(banA.get("ten"), sau.get("ten").asText());
        assertEquals(3, sau.get("soNgay").asInt());
        assertEquals(sauA.get("version").asLong(), sau.get("version").asLong());
        // dùng version mới nhất thì lưu tiếp được (chuỗi PUT liên tiếp)
        gui(put("/api/v2/admin/tour/" + id), voi(banB, "version", sau.get("version").asLong())).andExpect(status().isOk());
    }

    @Test
    void chiDoiMotMocGioCuaTour_luuVoiVersionCu_409() throws Exception {
        var t = tao("tour", voi(tourBody("Tour mốc giờ " + uniq()), "gios", List.of("08:00")));
        var id = t.get("id").asText();
        var v = t.get("version").asLong();
        // A chỉ đổi khung giờ (dòng con) — hàng cha không có field nào đổi
        var banA = voi(voi(tourBody(t.get("ten").asText()), "gios", List.of("09:30")), "version", v);
        var sauA = doc(gui(put("/api/v2/admin/tour/" + id), banA).andExpect(status().isOk()));
        assertTrue(sauA.get("version").asLong() > v, "chỉ đổi dòng con vẫn phải tăng version của cha");
        assertEquals("09:30", sauA.get("gios").get(0).asText());
        // B còn giữ version cũ, muốn ghi khung giờ khác
        gui(put("/api/v2/admin/tour/" + id), voi(voi(tourBody(t.get("ten").asText()), "gios", List.of("18:00")), "version", v))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", is(LECH)));
        assertEquals("09:30", doc("tour/" + id).get("gios").get(0).asText());
    }

    @Test
    void chiDoiGiaMotLoaiPhongCuaKhachSan_luuVoiVersionCu_409() throws Exception {
        var ks = tao("khach-san", ksBody("KS " + uniq(), List.of(phong("Deluxe", 3_000_000), phong("Standard", 1_800_000))));
        var id = ks.get("id").asText();
        var v = ks.get("version").asLong();
        var phongs = new ArrayList<Map<String, Object>>();
        for (var p : ks.get("phongs")) {
            var m = phong(p.get("ten").asText(), p.get("giaDem").asLong());
            m.put("id", p.get("id").asText());
            phongs.add(m);
        }
        phongs.get(0).put("giaDem", 3_500_000);   // chỉ đổi giá một loại phòng
        var banA = voi(ksBody(ks.get("ten").asText(), phongs), "version", v);
        var sauA = doc(gui(put("/api/v2/admin/khach-san/" + id), banA).andExpect(status().isOk()));
        assertTrue(sauA.get("version").asLong() > v);
        gui(put("/api/v2/admin/khach-san/" + id), banA).andExpect(status().isConflict()).andExpect(jsonPath("$.message", is(LECH)));
        assertEquals(3_500_000, doc("khach-san/" + id).get("phongs").get(0).get("giaDem").asLong());
    }

    @Test
    void nhaHang_khuyenMai_tuyen_diem_moiCaiHaiTabDeuKhoa() throws Exception {
        // Nhà hàng: đổi giá một món
        var nh = tao("nha-hang", nhBody("NH " + uniq(), List.of(Map.of("ten", "Set A", "gia", 100_000))));
        var mon = nh.get("mons").get(0);
        var nhBody = voi(nhBody(nh.get("ten").asText(), List.of(Map.of("id", mon.get("id").asText(), "ten", "Set A", "gia", 150_000))),
                "version", nh.get("version").asLong());
        gui(put("/api/v2/admin/nha-hang/" + nh.get("id").asText()), nhBody).andExpect(status().isOk());
        gui(put("/api/v2/admin/nha-hang/" + nh.get("id").asText()), nhBody).andExpect(status().isConflict()).andExpect(jsonPath("$.message", is(LECH)));

        // Khuyến mại: đổi phần trăm (cha dơ)
        var km = tao("khuyen-mai", kmBody("KM " + uniq(), 10));
        var kmBody = voi(kmBody(km.get("ten").asText(), 20), "version", km.get("version").asLong());
        gui(put("/api/v2/admin/khuyen-mai/" + km.get("id").asText()), kmBody).andExpect(status().isOk());
        gui(put("/api/v2/admin/khuyen-mai/" + km.get("id").asText()), kmBody).andExpect(status().isConflict()).andExpect(jsonPath("$.message", is(LECH)));

        // Tuyến: chỉ đổi thứ tự chặng (dòng nối) — cha không dơ
        var n = nen();
        var d1 = diem("chung").get("id").asText();
        var d2 = diem("chung").get("id").asText();
        var d3 = diem("chung").get("id").asText();
        var c1 = chang(n, d1, d2);
        var c2 = chang(n, d2, d3);
        var ty = tao("tuyen", tuyenBody("Tuyến thứ tự " + uniq(), List.of(c1, c2), 0));
        var tyBody = voi(tuyenBody(ty.get("ten").asText(), List.of(c2, c1), 0), "version", ty.get("version").asLong());
        var sau = doc(gui(put("/api/v2/admin/tuyen/" + ty.get("id").asText()), tyBody).andExpect(status().isOk()));
        assertTrue(sau.get("version").asLong() > ty.get("version").asLong());
        assertEquals(c2, sau.get("changs").get(0).get("id").asText());
        gui(put("/api/v2/admin/tuyen/" + ty.get("id").asText()), tyBody).andExpect(status().isConflict()).andExpect(jsonPath("$.message", is(LECH)));

        // Điểm: chỉ đổi gallery ảnh
        var dm = diem("chung");
        var dmBody = voi(voi(voi(diemBody("chung"), "ten", dm.get("ten").asText()), "anh", List.of(uploadAnh())), "version", dm.get("version").asLong());
        gui(put("/api/v2/admin/diem/" + dm.get("id").asText()), dmBody).andExpect(status().isOk());
        gui(put("/api/v2/admin/diem/" + dm.get("id").asText()), dmBody).andExpect(status().isConflict()).andExpect(jsonPath("$.message", is(LECH)));
    }

    @Test
    void notCuaTuyen_khongDoiVersionTuyen_vaKhongDoiVersion() throws Exception {
        var n = nen();
        var c = chang(n, diem("chung").get("id").asText(), diem("chung").get("id").asText());
        var ty = tao("tuyen", tuyenBody("Tuyến nốt " + uniq(), List.of(c), 0));
        var xe = tao("xe", Map.of("bienKiemSoat", "51B-" + uniq(), "hangXe", "Toyota", "soGhe", 16, "loaiXeId", n.lx(), "trangThai", "dang_chay")).get("id").asText();
        gui(post("/api/v2/admin/tuyen/" + ty.get("id").asText() + "/not"),
                Map.of("gioXuatPhat", "08:00", "xeId", xe, "cacThu", List.of("t2"), "trangThai", "hoat_dong")).andExpect(status().isCreated());
        // Nốt là tài nguyên con, PUT Tuyến không chạm vào Nốt → form Tuyến đang mở vẫn lưu được (đã ghi DECISIONS vòng 19)
        var sau = doc("tuyen/" + ty.get("id").asText());
        assertEquals(ty.get("version").asLong(), sau.get("version").asLong());
        assertEquals(1, sau.get("soNot").asInt());
    }

    @Test
    void cacDanhMucDon_putLechVersion409_thieuVersion400() throws Exception {
        var dv = tao("dich-vu", Map.of("ten", "DV " + uniq(), "trangThai", "hoat_dong"));
        var id = dv.get("id").asText();
        var v = dv.get("version").asLong();
        var body = Map.<String, Object>of("ten", "DV moi " + uniq(), "trangThai", "hoat_dong");
        // thiếu version → 400, đúng câu
        gui(put("/api/v2/admin/dich-vu/" + id), body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", is(THIEU)));
        gui(put("/api/v2/admin/dich-vu/" + id + "/trang-thai"), Map.of("trangThai", "ngung")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is(THIEU)));
        // đúng version → 200 và version tăng
        var sau = doc(gui(put("/api/v2/admin/dich-vu/" + id), voi(body, "version", v)).andExpect(status().isOk()));
        assertTrue(sau.get("version").asLong() > v);
        // version âm → 400 (chưa từng tồn tại), không phải 409 "đã bị người khác sửa" — dogfood breaker vòng 19
        gui(put("/api/v2/admin/dich-vu/" + id), voi(body, "version", -1)).andExpect(status().isBadRequest());
        gui(put("/api/v2/admin/dich-vu/" + id + "/trang-thai"), Map.of("trangThai", "ngung", "version", -5)).andExpect(status().isBadRequest());
        // version cũ → 409
        gui(put("/api/v2/admin/dich-vu/" + id), voi(body, "version", v)).andExpect(status().isConflict()).andExpect(jsonPath("$.message", is(LECH)));
        // đổi trạng thái lệch version → 409, bản ghi không đổi; đúng version → 200
        gui(put("/api/v2/admin/dich-vu/" + id + "/trang-thai"), Map.of("trangThai", "ngung", "version", v)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is(LECH)));
        assertEquals("hoat_dong", doc("dich-vu/" + id).get("trangThai").asText());
        var ngung = doc(gui(put("/api/v2/admin/dich-vu/" + id + "/trang-thai"), Map.of("trangThai", "ngung", "version", sau.get("version").asLong()))
                .andExpect(status().isOk()));
        assertEquals("ngung", ngung.get("trangThai").asText());
        assertTrue(ngung.get("version").asLong() > sau.get("version").asLong());
    }

    @Test
    void putLenBanGhiDaXoa_404_khongTaoLai() throws Exception {
        var dv = tao("dich-vu", Map.of("ten", "DV " + uniq(), "trangThai", "hoat_dong"));
        var id = dv.get("id").asText();
        gui(delete("/api/v2/admin/dich-vu/" + id), null).andExpect(status().isNoContent());
        gui(put("/api/v2/admin/dich-vu/" + id), Map.of("ten", "DV lại", "trangThai", "hoat_dong", "version", 0))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.message", containsString("Không tìm thấy")));
        gui(put("/api/v2/admin/dich-vu/" + id + "/trang-thai"), Map.of("trangThai", "ngung", "version", 0)).andExpect(status().isNotFound());
        gui(get("/api/v2/admin/dich-vu/" + id), null).andExpect(status().isNotFound());

        var t = tao("tour", tourBody("Tour xoá " + uniq()));
        gui(delete("/api/v2/admin/tour/" + t.get("id").asText()), null).andExpect(status().isNoContent());
        gui(put("/api/v2/admin/tour/" + t.get("id").asText()), voi(tourBody("Tour xoá " + uniq()), "version", t.get("version").asLong()))
                .andExpect(status().isNotFound());
    }

    @Test
    void doiTrangThaiKhachSan_lechVersion409() throws Exception {
        var ks = tao("khach-san", ksBody("KS tt " + uniq(), List.of(phong("Deluxe", 1_000_000))));
        var url = "/api/v2/admin/khach-san/" + ks.get("id").asText() + "/trang-thai";
        gui(put(url), Map.of("trangThai", "ngung")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", is(THIEU)));
        gui(put(url), Map.of("trangThai", "ngung", "version", ks.get("version").asLong() + 5)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is(LECH)));
        gui(put(url), Map.of("trangThai", "ngung", "version", ks.get("version").asLong())).andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai", is("ngung")));
    }

    @Test
    void moiRes_coVersion_bangKhongKhiTao() throws Exception {
        for (var p : List.of("dich-vu", "loai-xe", "xe", "diem", "bang-gia", "chang", "tuyen", "khach-san", "nha-hang", "khuyen-mai")) {
            var ds = doc(gui(get("/api/v2/admin/" + p), null).andExpect(status().isOk()));
            for (var row : ds) assertTrue(row.has("version") && row.get("version").isNumber(), p + " thiếu version");
        }
        var t = tao("tour", tourBody("Tour ver " + uniq()));
        assertEquals(0, t.get("version").asLong());
        assertEquals(0, doc("tour/" + t.get("id").asText()).get("version").asLong());
    }

    // ================= AC-82 =================

    @Test
    void nullTrongMang_400_nemDungTenMang_khong500() throws Exception {
        var nul = new ArrayList<>();
        nul.add(null);
        for (var mang : List.of("tuyenIds", "gios", "changs", "addons", "bangGiaNoiDung", "addonLuuTru", "diemDuLichIds", "diemDungIds")) {
            gui(post("/api/v2/admin/tour"), voi(tourBody("Tour null " + uniq()), mang, nul)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message", containsString(mang)));
        }
        gui(post("/api/v2/admin/khach-san"), voi(ksBody("KS null " + uniq(), List.of()), "phongs", nul)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("phongs")));
        gui(post("/api/v2/admin/nha-hang"), voi(nhBody("NH null " + uniq(), List.of()), "mons", nul))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("mons")));
        gui(post("/api/v2/admin/tuyen"), voi(tuyenBody("Tuyến null " + uniq(), List.of(), 0), "changIds", nul)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("changIds")));
        var km = voi(kmBody("KM null " + uniq(), 10), "doiTuong", "tour_cu_the");
        gui(post("/api/v2/admin/khuyen-mai"), voi(km, "tourIds", nul)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("tourIds")));
        gui(post("/api/v2/admin/khuyen-mai"), voi(voi(km, "doiTuong", "tuyen_cu_the"), "tuyenIds", nul)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("tuyenIds")));
        gui(post("/api/v2/admin/khuyen-mai"), voi(voi(km, "loai", "tang_dich_vu"), "dichVuIds", nul)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("dichVuIds")));
        gui(post("/api/v2/admin/diem"), voi(diemBody("chung"), "anh", nul)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("anh")));
        // mảng lồng: mốc giờ null trong một chặng, monIds null trong add-on nhà hàng
        gui(post("/api/v2/admin/tour"), voi(tourBody("Tour lồng " + uniq()), "changs", List.of(Map.of("tuyenId", UUID.randomUUID().toString(),
                "changId", UUID.randomUUID().toString(), "thu", "t2", "mocGios", nul)))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("mocGios")));
        gui(post("/api/v2/admin/tour"), voi(tourBody("Tour lồng " + uniq()), "addonLuuTru", List.of(Map.of("nhaHangId", UUID.randomUUID().toString(),
                "monIds", nul)))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("monIds")));
        // và mảng null trong Nốt (cacThu)
        gui(post("/api/v2/admin/tuyen/" + UUID.randomUUID() + "/not"), Map.of("gioXuatPhat", "08:00", "xeId", UUID.randomUUID().toString(),
                "cacThu", nul, "trangThai", "hoat_dong")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("cacThu")));
    }

    @Test
    void saiKieu_400TaiDungField_chiChoV2() throws Exception {
        var n = nen();
        // ISO date-time vào ô ngày
        gui(post("/api/v2/admin/bang-gia"), voi(bangGiaBody(n.dv(), n.lx(), 1000, 0, 0), "tuNgay", "2026-01-01T00:00:00"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("tuNgay")));
        gui(post("/api/v2/admin/bang-gia"), voi(bangGiaBody(n.dv(), n.lx(), 1000, 0, 0), "denNgay", 20270101))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("denNgay")));
        // "5" và 7.5 vào ô nguyên
        var lx = Map.<String, Object>of("ten", "LX " + uniq(), "dichVuId", n.dv(), "trangThai", "hoat_dong");
        gui(post("/api/v2/admin/loai-xe"), voi(lx, "soCho", "5")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("soCho")));
        gui(post("/api/v2/admin/loai-xe"), voi(lx, "soCho", 7.5)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("soCho")));
        gui(post("/api/v2/admin/loai-xe"), voi(lx, "soCho", 7)).andExpect(status().isCreated());
        // số vào ô chuỗi, chuỗi vào ô giá
        gui(post("/api/v2/admin/dich-vu"), Map.of("ten", 123, "trangThai", "hoat_dong")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("ten")));
        gui(post("/api/v2/admin/bang-gia"), voi(bangGiaBody(n.dv(), n.lx(), 1000, 0, 0), "giaNl", "1000"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("giaNl")));
        // ô lồng nhau: nêu đường dẫn đầy đủ
        gui(post("/api/v2/admin/khach-san"), ksBody("KS kiểu " + uniq(), List.of(voi(phong("A", 100), "sucChua", "2"))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("phongs[0].sucChua")));
        // version sai kiểu
        gui(put("/api/v2/admin/dich-vu/" + UUID.randomUUID()), Map.of("ten", "x", "trangThai", "hoat_dong", "version", "3"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("version")));
    }

    private void duongDanLa(String duong) throws Exception {
        var cl = HttpClient.newHttpClient();
        var r = cl.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + duong)).header("Authorization", auth())
                .header("X-Forwarded-For", "10.9." + (dem % 250) + "." + (dem++ / 250)).GET().build(), HttpResponse.BodyHandlers.ofString());
        var ct = r.headers().firstValue("content-type").orElse("");
        assertTrue(r.statusCode() == 400 || r.statusCode() == 404 || r.statusCode() == 405, duong + " -> " + r.statusCode() + " " + r.body());
        assertTrue(ct.contains("json"), duong + " -> content-type " + ct + " body " + r.body());
        assertFalse(r.body().toLowerCase().contains("<html"), duong + " -> HTML: " + r.body());
    }

    @Test
    void idLaTrenDuongDan_jsonKhongPhaiHtml() throws Exception {
        for (var goc : List.of("/api/v2/admin/dich-vu/", "/api/v2/admin/tuyen/", "/api/v2/admin/tour/", "/api/v2/admin/tuyen/" + UUID.randomUUID() + "/not/")) {
            duongDanLa(goc + "%00");
            duongDanLa(goc + "..%2f");
            duongDanLa(goc + "..%2f..%2fetc");
            duongDanLa(goc + "%20%20%20");
            duongDanLa(goc + "a".repeat(5000));
            duongDanLa(goc + "%2e%2e");
            duongDanLa(goc + "%5c");
        }
    }

    @Test
    void anhNoiBo_phaiTroToiFileDaUploadThat() throws Exception {
        var m = diemBody("chung");
        gui(post("/api/v2/admin/diem"), voi(m, "anhBiaUrl", "/uploads/khong-co-file-" + uniq() + ".png")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("anhBiaUrl")));
        gui(post("/api/v2/admin/diem"), voi(voi(m, "ten", "Điểm " + uniq()), "anh", List.of("/uploads/khong-co-file-" + uniq() + ".png")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("anh")));
        gui(post("/api/v2/admin/diem"), voi(m, "anhBiaUrl", "/uploads/../application.yml")).andExpect(status().isBadRequest());
        var url = uploadAnh();
        gui(post("/api/v2/admin/diem"), voi(m, "anhBiaUrl", url)).andExpect(status().isCreated()).andExpect(jsonPath("$.anhBiaUrl", is(url)));
        // khách sạn dùng chung hàm kiểm
        gui(post("/api/v2/admin/khach-san"), voi(ksBody("KS ảnh " + uniq(), List.of(phong("A", 1))), "anhBiaUrl", "/uploads/khong-co-" + uniq() + ".png"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("anhBiaUrl")));
        // Tour: URL ngoài vẫn nhận, đường dẫn nội bộ phải có file
        gui(post("/api/v2/admin/tour"), voi(tourBody("Tour ảnh " + uniq()), "anhBiaUrl", "https://example.com/a.jpg")).andExpect(status().isCreated());
        gui(post("/api/v2/admin/tour"), voi(tourBody("Tour ảnh " + uniq()), "anhBiaUrl", "/uploads/khong-co-" + uniq() + ".png")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("anhBiaUrl")));
        gui(post("/api/v2/admin/tour"), voi(tourBody("Tour ảnh " + uniq()), "anhBiaUrl", url)).andExpect(status().isCreated());
    }

    @Test
    void tongGiaTuyenAm_400_nemTuyenVaDoiTuong_dieuChinhAmVanDuoc() throws Exception {
        var n = nen();   // NL 1.000.000 · TE 800.000 · EB 100.000
        var c = chang(n, diem("chung").get("id").asText(), diem("chung").get("id").asText());
        var ten = "Tuyến âm " + uniq();
        gui(post("/api/v2/admin/tuyen"), tuyenBody(ten, List.of(c), -1_500_000)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("dieuChinhGia"))).andExpect(jsonPath("$.message", containsString(ten)))
                .andExpect(jsonPath("$.message", containsString("Người lớn")));
        // chỉ Em bé âm (100.000 - 500.000)
        gui(post("/api/v2/admin/tuyen"), tuyenBody(ten, List.of(c), -500_000)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Em bé")));
        // điều chỉnh âm vẫn được khi tổng còn ≥ 0 (đúng bằng 0 cũng được)
        var ok = doc(gui(post("/api/v2/admin/tuyen"), tuyenBody(ten, List.of(c), -100_000)).andExpect(status().isCreated()));
        assertEquals(0, ok.get("tongEb").asLong());
        // sửa tuyến hiện có sang tổng âm cũng bị chặn, và không làm tăng version
        var ver = ok.get("version").asLong();
        gui(put("/api/v2/admin/tuyen/" + ok.get("id").asText()), voi(tuyenBody(ten, List.of(c), -900_000), "version", ver)).andExpect(status().isBadRequest());
        assertEquals(ver, doc("tuyen/" + ok.get("id").asText()).get("version").asLong());
    }

    @Test
    void doiLoaiDiemDangDuocTourChonSaiNhom_409NemSoVaTenTour() throws Exception {
        var dq = diem("tham_quan");   // tham quan → nhóm du_lich của tour
        var tenTour = "Tour giữ điểm " + uniq();
        gui(post("/api/v2/admin/tour"), voi(tourBody(tenTour), "diemDuLichIds", List.of(dq.get("id").asText()))).andExpect(status().isCreated());
        var sua = voi(voi(diemBody("nghi"), "ten", dq.get("ten").asText()), "version", dq.get("version").asLong());
        gui(put("/api/v2/admin/diem/" + dq.get("id").asText()), sua).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("1 tour"))).andExpect(jsonPath("$.message", containsString(tenTour)));
        assertEquals("tham_quan", doc("diem/" + dq.get("id").asText()).get("loaiDiem").asText());
        // đổi sang loại KHÔNG làm lạc nhóm thì vẫn được: nhóm dung (nghi) → an_uong
        var nghi = diem("nghi");
        gui(post("/api/v2/admin/tour"), voi(tourBody("Tour dừng " + uniq()), "diemDungIds", List.of(nghi.get("id").asText()))).andExpect(status().isCreated());
        var sauDoi = doc(gui(put("/api/v2/admin/diem/" + nghi.get("id").asText()),
                voi(voi(diemBody("an_uong"), "ten", nghi.get("ten").asText()), "version", nghi.get("version").asLong())).andExpect(status().isOk()));
        // …nhưng đổi sang tham_quan thì lạc nhóm dung
        var diemTq = voi(voi(voi(diemBody("tham_quan"), "ten", nghi.get("ten").asText()), "version", sauDoi.get("version").asLong()), "giaTu", 1);
        gui(put("/api/v2/admin/diem/" + nghi.get("id").asText()), diemTq).andExpect(status().isConflict());
        // điểm không tour nào chọn đổi loại tự do
        var tuDo = diem("chung");
        gui(put("/api/v2/admin/diem/" + tuDo.get("id").asText()), voi(voi(diemBody("nghi"), "ten", tuDo.get("ten").asText()), "version", tuDo.get("version").asLong()))
                .andExpect(status().isOk());
    }

    @Test
    void addonDichVu_troBangGiaNgung_400_bangGiaHetHanVanNhan() throws Exception {
        var dvAddon = tao("dich-vu", Map.of("ten", "DV addon " + uniq(), "trangThai", "hoat_dong")).get("id").asText();
        var lxAddon = tao("loai-xe", Map.of("ten", "LX addon " + uniq(), "soCho", 7, "dichVuId", dvAddon, "trangThai", "hoat_dong")).get("id").asText();
        var bg = tao("bang-gia", bangGiaBody(dvAddon, lxAddon, 50_000, 0, 0));
        gui(put("/api/v2/admin/bang-gia/" + bg.get("id").asText() + "/trang-thai"), Map.of("trangThai", "ngung", "version", bg.get("version").asLong()))
                .andExpect(status().isOk());
        var addon = List.of(Map.of("dichVuId", dvAddon, "bangGiaId", bg.get("id").asText()));
        gui(post("/api/v2/admin/tour"), voi(tourBody("Tour addon ngừng " + uniq()), "addons", addon)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("addons[0].bangGiaId")));
        // bảng giá hết hạn (denNgay quá khứ) nhưng còn hoạt động vẫn nhận (đúng vòng 15)
        var het = tao("bang-gia", voi(bangGiaBody(dvAddon, lxAddon, 60_000, 0, 0), "denNgay", "2026-01-31"));
        gui(post("/api/v2/admin/tour"), voi(tourBody("Tour addon hết hạn " + uniq()), "addons",
                List.of(Map.of("dichVuId", dvAddon, "bangGiaId", het.get("id").asText())))).andExpect(status().isCreated());
    }

    // ================= AC-84c =================

    @Test
    void tuyChon_traDuBayMang_giongHetEndpointLe() throws Exception {
        var n = nen();
        var c = chang(n, diem("chung").get("id").asText(), diem("tham_quan").get("id").asText());
        tao("tuyen", tuyenBody("Tuyến tc " + uniq(), List.of(c), 0));
        tao("khach-san", ksBody("KS tc " + uniq(), List.of(phong("A", 1_000_000))));
        tao("nha-hang", nhBody("NH tc " + uniq(), List.of(Map.of("ten", "Set", "gia", 1))));

        var tc = doc("tour/tuy-chon");
        assertEquals(7, tc.size());
        var anh = Map.of("diem", "diem", "dichVu", "dich-vu", "loaiXe", "loai-xe", "bangGia", "bang-gia", "tuyen", "tuyen",
                "khachSan", "khach-san", "nhaHang", "nha-hang");
        for (var e : anh.entrySet()) {
            assertTrue(tc.has(e.getKey()), "thiếu " + e.getKey());
            var le = doc(e.getValue());
            assertTrue(le.size() > 0, e.getValue() + " rỗng");
            assertEquals(le, tc.get(e.getKey()), "mảng " + e.getKey() + " phải giống hệt " + e.getValue());
        }
        // không xung đột với chi tiết tour
        var t = tao("tour", tourBody("Tour cạnh tuy-chon " + uniq()));
        gui(get("/api/v2/admin/tour/" + t.get("id").asText()), null).andExpect(status().isOk());
        // cần đăng nhập như mọi API admin
        mvc.perform(get("/api/v2/admin/tour/tuy-chon")).andExpect(status().isUnauthorized());
    }
}
