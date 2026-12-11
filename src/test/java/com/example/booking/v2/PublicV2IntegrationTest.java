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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Vòng 23 (AC-103, AC-105) — nhánh public /api/v2/public/** cho web khách, Postgres thật.
 * Trọng tâm: đúng hình dạng DTO v1, chỉ Tour Đã xuất bản, "ngày" = nhóm chặng theo thứ, giá = bảng giá tour × tỷ lệ ngày,
 * đơn v2 hiện ở admin v1, CMS vẫn lưu lại được tour đã có đơn (không FK vào dòng chặng), xoá tour có đơn → 409.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class PublicV2IntegrationTest {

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

    private ResultActions gui(MockHttpServletRequestBuilder rb, Object body, boolean admin) throws Exception {
        if (admin) {
            body = V2TestPhienBan.them(mvc, rb, body, auth());
            rb.header("Authorization", auth());
        }
        rb.header("X-Forwarded-For", IP + "." + (dem++ / 50));
        if (body != null) rb.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(rb);
    }

    private ResultActions admin(MockHttpServletRequestBuilder rb, Object body) throws Exception {
        return gui(rb, body, true);
    }

    private ResultActions khach(MockHttpServletRequestBuilder rb, Object body) throws Exception {
        return gui(rb, body, false);
    }

    private JsonNode doc(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private JsonNode tao(String path, Map<String, Object> body) throws Exception {
        var r = admin(post("/api/v2/admin/" + path), body);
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
        m.put("denNgay", "2027-12-31");
        m.put("trangThai", "hoat_dong");
        return new Nen(dv, lx, tao("bang-gia", m).get("id").asText());
    }

    private String diem(String ten, String loai, String thanhPho) throws Exception {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("loaiDiem", loai);
        if ("tham_quan".equals(loai)) { m.put("giaTu", 0); m.put("giaDen", 0); }
        m.put("quocGia", "Nhật Bản");
        m.put("thanhPho", thanhPho);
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

    private String tuyen(List<String> changIds) throws Exception {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", "Tuyến " + uniq());
        m.put("mau", "do");
        m.put("dieuChinhGia", 0);
        m.put("changIds", changIds);
        m.put("trangThai", "hoat_dong");
        return tao("tuyen", m).get("id").asText();
    }

    private static Map<String, Object> moc(String gio, String hd) {
        return Map.of("gio", gio, "hoatDong", hd);
    }

    private record TourMau(String id, Map<String, Object> body, String thanhPho) {}

    // 3 "ngày": t2 (c1) · t3 (c2 ở tuyến A + c2 ở tuyến B, gộp) · t4 (c3, tên riêng)
    private TourMau tourXuatBan(String trangThai) throws Exception {
        var n = nen();
        var tp = "Tp" + uniq();
        var xp = diem("Đón " + uniq(), "don_tra", tp);
        var tq = diem("Chùa " + uniq(), "tham_quan", tp);
        var nh = diem("Quán " + uniq(), "an_uong", tp);
        var kh = diem("Khách sạn " + uniq(), "chung", tp);
        var c1 = chang(n, xp, tq);
        var c2 = chang(n, tq, nh);
        var c3 = chang(n, nh, kh);
        var t1 = tuyen(List.of(c1, c2));
        var t2 = tuyen(List.of(c2, c3));
        var body = new LinkedHashMap<String, Object>();
        body.put("ten", "Tour public " + uniq());
        body.put("diemXuatPhatId", xp);
        body.put("moTa", "Hành trình đẹp\n[V1:" + UUID.randomUUID() + "]");
        body.put("anhBiaUrl", "https://example.com/bia.jpg");
        body.put("soNgay", 5);
        body.put("soDem", 4);
        body.put("tanSuat", "Thứ 2 hàng tuần");
        body.put("gios", List.of("08:00"));
        body.put("dichVuId", n.dv());
        body.put("loaiXeId", n.lx());
        body.put("bangGiaId", n.bg());
        body.put("tuyenIds", List.of(t1, t2));
        var changs = new ArrayList<Map<String, Object>>();
        changs.add(Map.of("tuyenId", t1, "changId", c1, "thu", "t2", "mocGios", List.of(moc("08:00", "Đón khách"))));
        changs.add(Map.of("tuyenId", t1, "changId", c2, "thu", "t3", "mocGios", List.of(moc("09:00", "Tham quan"), moc("11:00", "Chụp ảnh"))));
        changs.add(Map.of("tuyenId", t2, "changId", c2, "thu", "t3", "mocGios", List.of(moc("12:00", "Ăn trưa"))));
        changs.add(Map.of("tuyenId", t2, "changId", c3, "thu", "t4", "tenOverride", "Về khách sạn"));
        body.put("changs", changs);
        body.put("diemDuLichIds", List.of());
        body.put("diemDungIds", List.of());
        body.put("bangGiaNoiDung", List.of(Map.of("tieuDe", "Bao gồm", "moTa", "Giá trọn gói", "noiDung", "Vé vào cổng\nBữa trưa")));
        body.put("addons", List.of());
        body.put("trangThai", trangThai);
        return new TourMau(tao("tour", body).get("id").asText(), body, tp);
    }

    private Map<String, Object> don(String tourId, String dau, String cuoi, String email) {
        var m = new LinkedHashMap<String, Object>();
        m.put("tourId", tourId);
        m.put("ngayLichTrinhId", dau);
        if (cuoi != null) m.put("ngayLichTrinhKetThucId", cuoi);
        m.put("ngayThamGia", LocalDate.now().plusDays(10).toString());
        m.put("soNguoiLon", 2);
        m.put("soTreEm", 1);
        m.put("soTreDuoi2", 1);
        m.put("phuongThuc", "CHUYEN_KHOAN");
        m.put("hoTen", "Khách Thử");
        m.put("soDienThoai", "0901234567");
        m.put("email", email);
        return m;
    }

    // ---- kịch bản ----

    @Test
    void chiTiet_dungHinhDangV1_nhomNgayTheoThu_giaTuBangGia() throws Exception {
        var t = tourXuatBan("da_xuat_ban");
        var r = doc(khach(get("/api/v2/public/tours/" + t.id()), null).andExpect(status().isOk()));
        assertEquals(t.body().get("ten"), r.get("tenTuyen").asText());
        assertEquals(r.get("tenTuyen").asText(), r.get("hanhTrinh").asText());
        assertTrue(r.get("ngonNguHdv").isNull());
        assertEquals(1_000_000, r.get("giaCoBanPerKhach").asLong());
        assertEquals(800_000, r.get("giaTreEm").asLong());
        assertEquals(100_000, r.get("giaTreDuoi2").asLong());
        assertEquals(5, r.get("soNgay").asInt());

        var lt = r.get("lichTrinh");
        assertEquals(3, lt.size());
        assertEquals(1, lt.get(0).get("thuTuNgay").asInt());
        assertEquals(3, lt.get(1).get("mocGio").size());   // hai chặng cùng T3 gộp một ngày, mốc nối tiếp
        assertEquals("12:00", lt.get(1).get("mocGio").get(2).get("gio").asText());
        assertEquals("Về khách sạn", lt.get(2).get("tieuDe").asText());
        assertTrue(lt.get(0).get("tieuDe").asText().contains(" – "));

        assertEquals(1, r.get("diemThamQuan").size());
        assertTrue(r.get("diemThamQuan").get(0).get("gia").isNull());   // 0–0 không hiện "Miễn phí"
        assertEquals(2, r.get("diemDung").size());                       // don_tra + an_uong tự suy; 'chung' không vào
        assertEquals("JP", r.get("diemDung").get(0).get("maQuocGia").asText());
        assertEquals("Bao gồm", r.get("bangGia").get(0).get("tieuDe").asText());
        assertEquals("Giá trọn gói", r.get("bangGia").get(0).get("noiDungTieuDe").asText());
        assertEquals(2, r.get("bangGia").get(0).get("noiDungDoanVan").size());

        var ds = doc(khach(get("/api/v2/public/tours"), null).andExpect(status().isOk()));
        boolean thay = false;
        for (var x : ds) if (x.get("id").asText().equals(t.id())) thay = true;
        assertTrue(thay);

        // vòng 28: banner đọc màn Slide banner (hero_slide), không suy từ tour nữa — chi tiết ở CmsV2SlideBannerIntegrationTest
        // khoá lặp [V1:…] của script convert không lộ ra slide
        var slides = doc(khach(get("/api/v2/public/hero-slides"), null).andExpect(status().isOk()));
        for (var s : slides) {
            assertFalse(s.get("moTa").asText().contains("[V1:"));
        }

        // điểm đến gom theo thành phố
        var slug = PublicTourV2Service.slug(t.thanhPho());
        var dd = doc(khach(get("/api/v2/public/destinations/" + slug), null).andExpect(status().isOk()));
        assertEquals("HIỆN CÓ 1 TOUR", dd.get("soTour").asText());
        assertEquals("Châu Á", dd.get("vung").asText());
        assertEquals(t.id(), dd.get("tours").get(0).get("id").asText());
        khach(get("/api/v2/public/destinations/khong-co-dau"), null).andExpect(status().isNotFound());

        // guest vẫn bị chặn ở nhánh admin
        khach(get("/api/v2/admin/tour"), null).andExpect(status().isUnauthorized());
    }

    @Test
    void tourNhap_404_vaKhongDatDuoc() throws Exception {
        var t = tourXuatBan("nhap");
        khach(get("/api/v2/public/tours/" + t.id()), null).andExpect(status().isNotFound());
        var ds = doc(khach(get("/api/v2/public/tours"), null));
        for (var x : ds) assertNotEquals(t.id(), x.get("id").asText());
        khach(post("/api/v2/public/don-hang"), don(t.id(), UUID.randomUUID().toString(), null, "a@b.vn"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("không còn mở bán")));
    }

    @Test
    void datTour_tyLeNgay_chongTrung_hienAdminV1_cmsVanLuuDuoc_xoa409() throws Exception {
        var t = tourXuatBan("da_xuat_ban");
        var lt = doc(khach(get("/api/v2/public/tours/" + t.id()), null)).get("lichTrinh");
        var ngay1 = lt.get(0).get("id").asText();
        var ngay2 = lt.get(1).get("id").asText();
        var email = "khach" + uniq() + "@vd.vn";

        // (2×1tr + 1×800k + 1×100k) × 2/5 ngày = 1.160.000
        var r = doc(khach(post("/api/v2/public/don-hang"), don(t.id(), ngay1, ngay2, email)).andExpect(status().isCreated()));
        assertEquals(1_160_000, r.get("tongTien").asLong());
        assertEquals(2, r.get("soNguoiLon").asInt());
        // bấm lại ngay → trả lại đúng đơn cũ
        var r2 = doc(khach(post("/api/v2/public/don-hang"), don(t.id(), ngay1, ngay2, email)).andExpect(status().isCreated()));
        assertEquals(r.get("maDon").asText(), r2.get("maDon").asText());

        // cùng tour + ngày + email trong 5s nhưng KHÁC số khách → đơn mới, không trả lặng lẽ đơn cũ
        var khac = don(t.id(), ngay1, ngay2, email);
        khac.put("soNguoiLon", 3);
        var r4 = doc(khach(post("/api/v2/public/don-hang"), khac).andExpect(status().isCreated()));
        assertNotEquals(r.get("maDon").asText(), r4.get("maDon").asText());
        assertEquals(3, r4.get("soNguoiLon").asInt());

        // không chọn điểm kết thúc = trọn gói như v1
        var r3 = doc(khach(post("/api/v2/public/don-hang"), don(t.id(), ngay2, null, "khac" + uniq() + "@vd.vn")).andExpect(status().isCreated()));
        assertEquals(2_900_000, r3.get("tongTien").asLong());

        // kết thúc trước điểm tham gia → 400
        khach(post("/api/v2/public/don-hang"), don(t.id(), ngay2, ngay1, "x" + uniq() + "@vd.vn"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("sau điểm tham gia")));

        // admin v1 thấy đơn với tên Tour v2 + số ngày thực đi
        var ds = doc(admin(get("/api/admin/don-hang"), null).andExpect(status().isOk()));
        JsonNode dong = null;
        for (var x : ds) if (x.get("maDon").asText().equals(r.get("maDon").asText())) dong = x;
        assertNotNull(dong);
        assertEquals(t.body().get("ten"), dong.get("tenTour").asText());
        assertEquals(2, dong.get("soNgayThucTe").asInt());
        assertEquals(1, dong.get("soTreDuoi2").asInt());

        // CMS lưu lại tour đã có đơn: dòng chặng bị thay, không vướng FK
        admin(put("/api/v2/admin/tour/" + t.id()), t.body()).andExpect(status().isOk());
        // id "ngày" cũ không còn → 400 yêu cầu tải lại
        khach(post("/api/v2/public/don-hang"), don(t.id(), ngay1, null, "y" + uniq() + "@vd.vn"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("tải lại trang")));

        // xoá tour có đơn → 409, dữ liệu còn nguyên
        admin(delete("/api/v2/admin/tour/" + t.id()), null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("đơn hàng")));
        khach(get("/api/v2/public/tours/" + t.id()), null).andExpect(status().isOk());
    }

    // Dogfood breaker vòng 23: NUL trong họ tên từng ra 500; họ tên toàn ký tự vô hình từng được nhận; ngày quá xa
    @Test
    void datTour_kyTuLa_ngayQuaXa_400() throws Exception {
        var t = tourXuatBan("da_xuat_ban");
        var ngay1 = doc(khach(get("/api/v2/public/tours/" + t.id()), null)).get("lichTrinh").get(0).get("id").asText();
        var nul = don(t.id(), ngay1, null, "n" + uniq() + "@vd.vn");
        nul.put("hoTen", "abc def");
        khach(post("/api/v2/public/don-hang"), nul).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("ký tự không hợp lệ")));
        var vohinh = don(t.id(), ngay1, null, "v" + uniq() + "@vd.vn");
        vohinh.put("hoTen", "​​​");
        khach(post("/api/v2/public/don-hang"), vohinh).andExpect(status().isBadRequest());
        var xa = don(t.id(), ngay1, null, "x" + uniq() + "@vd.vn");
        xa.put("ngayThamGia", "9999-12-26");
        khach(post("/api/v2/public/don-hang"), xa).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("2 năm")));
    }

    @Test
    void v1_khongDoi_tourVaDonHangCu() throws Exception {
        khach(get("/api/tours"), null).andExpect(status().isOk());
        khach(get("/api/open-tour/hero-slides"), null).andExpect(status().isOk());
    }
}
