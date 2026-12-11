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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CMS v2 vòng 17 (AC-70..AC-74) — Tour v2 wizard, Postgres thật, Basic Auth thật.
 * Trọng tâm: lưu dở ở Nháp, xuất bản đòi đủ, một request thay trọn dòng con, chặn xoá đếm MỌI trạng thái tour,
 * ba ô dịch vụ/loại xe/bảng giá ràng nhau, chặng thuộc đúng tuyến, add-on đúng dịch vụ.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CmsV2TourIntegrationTest {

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
        return new Nen(dv, lx, bangGia(dv, lx, 1_000_000, 800_000, 100_000));
    }

    private String bangGia(String dv, String lx, long nl, long te, long eb) throws Exception {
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
        return tao("bang-gia", m).get("id").asText();
    }

    private String diem(String loai) throws Exception {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", "Điểm " + uniq());
        m.put("loaiDiem", loai);
        if ("tham_quan".equals(loai)) { m.put("giaTu", 0); m.put("giaDen", 0); }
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

    private String tuyen(String ten, List<String> changIds) throws Exception {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("mau", "do");
        m.put("dieuChinhGia", 0);
        m.put("changIds", changIds);
        m.put("trangThai", "hoat_dong");
        return tao("tuyen", m).get("id").asText();
    }

    private Map<String, Object> tourBody(String ten) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        return m;
    }

    private JsonNode taoTour(Map<String, Object> body) throws Exception {
        return tao("tour", body);
    }

    private Map<String, Object> moc(String gio, String hd) {
        return Map.of("gio", gio, "hoatDong", hd);
    }

    // ---- kịch bản ----

    @Test
    void luuDoBuocMot_thanhNhap_moLaiDungDuLieu() throws Exception {
        var ten = "Tour dở " + uniq();
        var t = taoTour(tourBody(ten));
        assertEquals("nhap", t.get("trangThai").asText());
        assertEquals(0, t.get("tuyens").size());

        // đã nhập ô nào thì ô đó phải hợp lệ dù đang lưu dở
        var xau = tourBody(ten + "x");
        xau.put("soNgay", 0);
        gui(post("/api/v2/admin/tour"), xau).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("soNgay")));

        var buoc2 = tourBody(ten);
        buoc2.put("soNgay", 5);
        buoc2.put("soDem", 4);
        buoc2.put("tanSuat", "Hằng ngày");
        buoc2.put("gios", List.of("09:00", "07:30"));
        var sua = doc(gui(put("/api/v2/admin/tour/" + t.get("id").asText()), buoc2).andExpect(status().isOk()));
        assertEquals(5, sua.get("soNgay").asInt());
        assertEquals("07:30", sua.get("gios").get(0).asText());   // sắp tăng dần
        assertEquals("nhap", sua.get("trangThai").asText());
    }

    @Test
    void tenTour_khongTrungKhongPhanBietHoaThuong_409() throws Exception {
        var ten = "Tour Trùng " + uniq();
        taoTour(tourBody(ten));
        gui(post("/api/v2/admin/tour"), tourBody(ten.toUpperCase())).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("ten:")));
    }

    @Test
    void xuatBan_doiDu_thieuTuyenThi400() throws Exception {
        var n = nen();
        var d1 = diem("chung");
        var body = tourBody("Tour XB " + uniq());
        body.put("trangThai", "da_xuat_ban");
        gui(post("/api/v2/admin/tour"), body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("diemXuatPhatId")));
        body.put("diemXuatPhatId", d1);
        body.put("soNgay", 2);
        body.put("soDem", 1);
        body.put("tanSuat", "T2");
        body.put("gios", List.of("08:00"));
        body.put("dichVuId", n.dv());
        body.put("loaiXeId", n.lx());
        body.put("bangGiaId", n.bg());
        gui(post("/api/v2/admin/tour"), body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("tuyenIds")));
    }

    @Test
    void ganBaOO_lechThi400_dungO() throws Exception {
        var n = nen();
        var n2 = nen();
        var body = tourBody("Tour ba ô " + uniq());
        body.put("dichVuId", n.dv());
        body.put("loaiXeId", n2.lx());   // loại xe của dịch vụ khác
        gui(post("/api/v2/admin/tour"), body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("loaiXeId")));
        body.put("loaiXeId", n.lx());
        body.put("bangGiaId", n2.bg());  // bảng giá của bộ khác
        gui(post("/api/v2/admin/tour"), body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("bangGiaId")));
    }

    @Test
    void dayDu_haiTuyen_lichTrinhThuTu_diemTuDong_addon_tongThamKhao() throws Exception {
        var n = nen();
        var xp = diem("don_tra");
        var tq = diem("tham_quan");
        var nh = diem("an_uong");
        var kh = diem("chung");
        var c1 = chang(n, xp, tq);
        var c2 = chang(n, tq, nh);
        var c3 = chang(n, nh, kh);
        var t1 = tuyen("Tuyến A " + uniq(), List.of(c1, c2));
        var t2 = tuyen("Tuyến B " + uniq(), List.of(c2, c3));   // c2 nằm ở CẢ HAI tuyến

        var dvAddon = tao("dich-vu", Map.of("ten", "Add " + uniq(), "trangThai", "hoat_dong")).get("id").asText();
        var lxAddon = tao("loai-xe", Map.of("ten", "LXA " + uniq(), "soCho", 4, "dichVuId", dvAddon, "trangThai", "hoat_dong")).get("id").asText();
        var bgAddon = bangGia(dvAddon, lxAddon, 200_000, 150_000, 1);
        var tqThem = diem("tham_quan");

        var body = tourBody("Tour đủ " + uniq());
        body.put("diemXuatPhatId", xp);
        body.put("soNgay", 5);
        body.put("soDem", 4);
        body.put("tanSuat", "Thứ 2 hàng tuần");
        body.put("cheDoGio", "moc_buoc");
        body.put("mocGioBatDau", "06:00");
        body.put("buocNhayPhut", 120);
        body.put("gios", List.of("09:00"));   // dữ liệu chế độ kia vẫn giữ
        body.put("dichVuId", n.dv());
        body.put("loaiXeId", n.lx());
        body.put("bangGiaId", n.bg());
        body.put("phuThuPhongDon", 300_000);
        body.put("tuyenIds", List.of(t1, t2));
        var changs = new ArrayList<Map<String, Object>>();
        // gửi lộn thứ tự — server phải xếp lại theo tuyến-trong-tour rồi chặng-trong-tuyến
        changs.add(Map.of("tuyenId", t2, "changId", c3, "thu", "t4", "tenOverride", "Về khách sạn"));
        changs.add(Map.of("tuyenId", t1, "changId", c2, "thu", "t3", "mocGios", List.of(moc("14:00", "Tham quan"), moc("14:00", "Chụp ảnh"))));
        changs.add(Map.of("tuyenId", t1, "changId", c1, "thu", "t2"));
        changs.add(Map.of("tuyenId", t2, "changId", c2, "thu", "t3", "mocGios", List.of(moc("09:00", "Ăn trưa"))));
        body.put("changs", changs);
        body.put("diemDuLichIds", List.of(tqThem));
        body.put("bangGiaNoiDung", List.of(Map.of("tieuDe", "Bao gồm", "noiDung", "Vé vào cổng\nBữa trưa")));
        body.put("addons", List.of(Map.of("dichVuId", dvAddon, "bangGiaId", bgAddon)));
        body.put("trangThai", "da_xuat_ban");

        var r = doc(gui(post("/api/v2/admin/tour"), body).andExpect(status().isCreated()));
        assertEquals("da_xuat_ban", r.get("trangThai").asText());
        assertEquals(2, r.get("tuyens").size());
        assertEquals(4, r.get("changs").size());
        assertEquals(c1, r.get("changs").get(0).get("changId").asText());
        assertEquals(c2, r.get("changs").get(1).get("changId").asText());
        assertEquals(t1, r.get("changs").get(1).get("tuyenId").asText());
        assertEquals(t2, r.get("changs").get(2).get("tuyenId").asText());   // c2 lần hai, ở tuyến B, mốc riêng
        assertEquals(2, r.get("changs").get(1).get("mocGios").size());
        assertEquals(1, r.get("changs").get(2).get("mocGios").size());
        assertEquals("Về khách sạn", r.get("changs").get(3).get("tenOverride").asText());
        // moc_buoc 06:00 bước 120' → 06,08,...,22 (9 giờ) — dừng trước nửa đêm
        assertEquals(9, r.get("gioKhoiHanh").size());
        assertEquals("06:00", r.get("gioKhoiHanh").get(0).asText());
        assertEquals("22:00", r.get("gioKhoiHanh").get(8).asText());
        assertEquals(1, r.get("gios").size());
        // điểm tự động: tham_quan (tq) + thêm tay (tqThem); dừng: don_tra (xp) + an_uong (nh); 'chung' không vào nhóm nào
        assertEquals(2, r.get("diemDuLich").size());
        assertEquals(true, r.get("diemDuLich").get(0).get("tuDong").asBoolean());
        assertEquals(false, r.get("diemDuLich").get(1).get("tuDong").asBoolean());
        assertEquals(2, r.get("diemDung").size());
        // giá bán = bảng giá chọn tay; tổng tuyến chỉ là số tham khảo (2 tuyến × 2 chặng × 1tr = 4tr)
        assertEquals(1_000_000, r.get("bangGia").get("giaNl").asLong());
        assertEquals(4_000_000, r.get("tongNl").asLong());
        assertEquals("Vé vào cổng\nBữa trưa", r.get("bangGiaNoiDung").get(0).get("noiDung").asText());
        assertEquals(1, r.get("addons").size());

        // sửa lại y nguyên (cùng giờ, cùng chặng): thay dòng con không vướng UNIQUE
        gui(put("/api/v2/admin/tour/" + r.get("id").asText()), body).andExpect(status().isOk());

        // danh sách
        var ds = doc(gui(get("/api/v2/admin/tour"), null).andExpect(status().isOk()));
        boolean thay = false;
        for (var x : ds) if (x.get("id").asText().equals(r.get("id").asText())) { thay = true; assertEquals(2, x.get("soTuyen").asInt()); }
        assertEquals(true, thay);
    }

    @Test
    void chanXoa_demMoiTrangThai_keTenVaTrangThai_409() throws Exception {
        var n = nen();
        var xp = diem("chung");
        var dd = diem("chung");
        var c1 = chang(n, xp, dd);
        var ty = tuyen("Tuyến chặn " + uniq(), List.of(c1));
        var dvAddon = tao("dich-vu", Map.of("ten", "Add " + uniq(), "trangThai", "hoat_dong")).get("id").asText();
        var lxAddon = tao("loai-xe", Map.of("ten", "LXA " + uniq(), "soCho", 4, "dichVuId", dvAddon, "trangThai", "hoat_dong")).get("id").asText();
        var bgAddon = bangGia(dvAddon, lxAddon, 1000, 1000, 1);
        var diemChon = diem("tham_quan");

        var body = tourBody("Tour chặn " + uniq());   // Nháp — vẫn phải chặn
        body.put("diemXuatPhatId", xp);
        body.put("dichVuId", n.dv());
        body.put("loaiXeId", n.lx());
        body.put("bangGiaId", n.bg());
        body.put("tuyenIds", List.of(ty));
        body.put("diemDuLichIds", List.of(diemChon));
        body.put("addons", List.of(Map.of("dichVuId", dvAddon, "bangGiaId", bgAddon)));
        var t = taoTour(body);

        gui(delete("/api/v2/admin/tuyen/" + ty), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("1 tour dùng tuyến này")))
                .andExpect(jsonPath("$.message", containsString("Nháp")));
        gui(delete("/api/v2/admin/bang-gia/" + n.bg()), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("tour làm giá bán")));
        gui(delete("/api/v2/admin/bang-gia/" + bgAddon), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("tour làm bảng giá add-on")));
        gui(delete("/api/v2/admin/dich-vu/" + n.dv()), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("tour")));
        gui(delete("/api/v2/admin/loai-xe/" + n.lx()), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("tour")));
        gui(delete("/api/v2/admin/diem/" + xp), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("tour làm điểm xuất phát")));
        gui(delete("/api/v2/admin/diem/" + diemChon), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("tour chọn điểm này")));

        // màn chi tiết Tuyến (trả nợ vòng 16) đọc được danh sách tour đang dùng
        var td = doc(gui(get("/api/v2/admin/tuyen/" + ty), null).andExpect(status().isOk()));
        assertEquals(1, td.get("tourDung").size());

        // xoá tour → chặn được gỡ, tuyến/chặng/điểm/bảng giá gốc còn nguyên
        gui(delete("/api/v2/admin/tour/" + t.get("id").asText()), null).andExpect(status().isNoContent());
        gui(get("/api/v2/admin/tour/" + t.get("id").asText()), null).andExpect(status().isNotFound());
        gui(delete("/api/v2/admin/tuyen/" + ty), null).andExpect(status().isNoContent());
        gui(delete("/api/v2/admin/bang-gia/" + bgAddon), null).andExpect(status().isNoContent());
        gui(delete("/api/v2/admin/diem/" + diemChon), null).andExpect(status().isNoContent());
    }

    @Test
    void goChangKhoiTuyen_tourGiuNguyen_motGioMatTheo() throws Exception {
        var n = nen();
        var a = diem("chung");
        var b = diem("chung");
        var c = diem("chung");
        var c1 = chang(n, a, b);
        var c2 = chang(n, b, c);
        var ty = tuyen("Tuyến gỡ " + uniq(), List.of(c1, c2));
        var body = tourBody("Tour gỡ " + uniq());
        body.put("tuyenIds", List.of(ty));
        body.put("changs", List.of(
                Map.of("tuyenId", ty, "changId", c1, "thu", "t2", "mocGios", List.of(moc("08:00", "Đón"))),
                Map.of("tuyenId", ty, "changId", c2, "thu", "t3", "mocGios", List.of(moc("09:00", "Đi")))));
        var t = taoTour(body);
        assertEquals(2, t.get("changs").size());

        // gỡ c2 khỏi tuyến (vẫn cho, xoá lan TourChang) — tour không vỡ
        var sua = new LinkedHashMap<String, Object>();
        sua.put("ten", "Tuyến gỡ " + uniq());
        sua.put("mau", "do");
        sua.put("dieuChinhGia", 0);
        sua.put("changIds", List.of(c1));
        sua.put("trangThai", "hoat_dong");
        gui(put("/api/v2/admin/tuyen/" + ty), sua).andExpect(status().isOk());
        var lai = doc(gui(get("/api/v2/admin/tour/" + t.get("id").asText()), null).andExpect(status().isOk()));
        assertEquals(1, lai.get("changs").size());
        assertEquals(c1, lai.get("changs").get(0).get("changId").asText());
    }

    @Test
    void chang_khongThuocTuyen_thuBia_addonSaiDichVu_400() throws Exception {
        var n = nen();
        var a = diem("chung");
        var b = diem("chung");
        var c1 = chang(n, a, b);
        var ty = tuyen("Tuyến 400 " + uniq(), List.of(c1));
        var lac = chang(n, b, a);
        var base = tourBody("Tour 400 " + uniq());
        base.put("tuyenIds", List.of(ty));

        var bad = new LinkedHashMap<>(base);
        bad.put("changs", List.of(Map.of("tuyenId", ty, "changId", lac, "thu", "t2")));
        gui(post("/api/v2/admin/tour"), bad).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("changs[0].changId")));

        bad.put("changs", List.of(Map.of("tuyenId", ty, "changId", c1, "thu", "t8")));
        gui(post("/api/v2/admin/tour"), bad).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("changs[0].thu")));

        bad.put("changs", List.of(Map.of("tuyenId", ty, "changId", c1, "thu", "t2", "mocGios", List.of(moc("25:99", "x")))));
        gui(post("/api/v2/admin/tour"), bad).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("mocGios[0].gio")));

        bad.put("changs", List.of());
        bad.put("addons", List.of(Map.of("dichVuId", n.dv())));   // thiếu bảng giá
        gui(post("/api/v2/admin/tour"), bad).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("addons[0].bangGiaId")));

        var nk = nen();
        bad.put("addons", List.of(Map.of("dichVuId", n.dv(), "bangGiaId", nk.bg())));   // bảng giá của dịch vụ khác
        gui(post("/api/v2/admin/tour"), bad).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("addons[0].bangGiaId")));

        bad.put("addons", List.of());
        bad.put("anhBiaUrl", "javascript:alert(1)");
        gui(post("/api/v2/admin/tour"), bad).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("anhBiaUrl")));
    }

    @Test
    void requestBay_traMaDung_khongPhaiNamTram() throws Exception {
        var body = tourBody("Tour bậy " + uniq());
        body.put("moTa", "a b");
        gui(post("/api/v2/admin/tour"), body).andExpect(status().isBadRequest());
        body.remove("moTa");
        body.put("gios", List.of("25:99"));
        gui(post("/api/v2/admin/tour"), body).andExpect(status().isBadRequest());
        body.put("gios", List.of("09:00", "09:00"));
        gui(post("/api/v2/admin/tour"), body).andExpect(status().isBadRequest());
        body.remove("gios");
        body.put("phuThuPhongDon", -1);
        gui(post("/api/v2/admin/tour"), body).andExpect(status().isBadRequest());
        body.put("phuThuPhongDon", 0);
        body.put("soDem", 1e30);
        gui(post("/api/v2/admin/tour"), body).andExpect(status().isBadRequest());
        gui(get("/api/v2/admin/tour/-1"), null).andExpect(status().isBadRequest());
        gui(get("/api/v2/admin/tour/" + UUID.randomUUID()), null).andExpect(status().isNotFound());
        gui(delete("/api/v2/admin/tour/" + UUID.randomUUID()), null).andExpect(status().isNotFound());
    }

    // dogfood đợt 2 (breaker): phần tử null trong mảng đối tượng → 400 đúng ô, không NPE 500
    @Test
    void phanTuNullTrongMang_400() throws Exception {
        for (var truong : List.of("changs", "addons", "bangGiaNoiDung")) {
            var body = tourBody("Tour null " + uniq());
            var ds = new ArrayList<Object>();
            ds.add(null);
            body.put(truong, ds);
            gui(post("/api/v2/admin/tour"), body).andExpect(status().isBadRequest());
        }
    }

    // dogfood đợt 2: add-on chọn bảng giá đang Ngừng → 400 (như giá bán)
    @Test
    void addonBangGiaNgung_400() throws Exception {
        var dv = tao("dich-vu", Map.of("ten", "DV " + uniq(), "trangThai", "hoat_dong")).get("id").asText();
        var lx = tao("loai-xe", Map.of("ten", "LX " + uniq(), "soCho", 4, "dichVuId", dv, "trangThai", "hoat_dong")).get("id").asText();
        var bg = bangGia(dv, lx, 100, 100, 1);
        gui(put("/api/v2/admin/bang-gia/" + bg + "/trang-thai"), Map.of("trangThai", "ngung")).andExpect(status().isOk());
        var body = tourBody("Tour addon ngừng " + uniq());
        body.put("addons", List.of(Map.of("dichVuId", dv, "bangGiaId", bg)));
        gui(post("/api/v2/admin/tour"), body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("addons[0].bangGiaId")));
    }

    // dogfood đợt 2: nhiều PUT đồng thời cùng một tour phải xếp hàng (khoá dòng) — không 500 lúc commit
    @Test
    void putDongThoi_khongNamTram() throws Exception {
        var t = taoTour(tourBody("Tour đua " + uniq()));
        var id = t.get("id").asText();
        var body = tourBody(t.get("ten").asText());
        body.put("soNgay", 3);
        body.put("gios", List.of("08:00", "09:00"));
        var pool = java.util.concurrent.Executors.newFixedThreadPool(5);
        var kq = new ArrayList<java.util.concurrent.Future<Integer>>();
        for (int i = 0; i < 5; i++) {
            kq.add(pool.submit(() -> gui(put("/api/v2/admin/tour/" + id), body).andReturn().getResponse().getStatus()));
        }
        for (var f : kq) {
            int s = f.get();
            if (s >= 500) throw new AssertionError("PUT đồng thời trả " + s);
        }
        pool.shutdown();
    }

    // 409 khi xoá nêu tên tour, rút gọn khi nhiều
    @Test
    void chanXoa_nhieuTour_rutGon() throws Exception {
        var n = nen();
        for (int i = 0; i < 7; i++) {
            var b = tourBody("Tour gọn " + i + " " + uniq());
            b.put("dichVuId", n.dv());
            taoTour(b);
        }
        gui(delete("/api/v2/admin/dich-vu/" + n.dv()), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("và 2 tour khác")))
                .andExpect(jsonPath("$.message", containsString("Nháp")));
    }
}
