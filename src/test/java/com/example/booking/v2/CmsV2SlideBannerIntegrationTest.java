package com.example.booking.v2;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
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

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Vòng 28 (AC-127..AC-130) — Slide banner: CRUD v2 + khoá lạc quan + dùng chung bảng với v1 + banner công khai đọc slide.
 * Ảnh dùng link ngoài https (nhánh `choPhepNgoai` của V2Support) để không phụ thuộc file upload.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CmsV2SlideBannerIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired private MockMvc mvc;
    @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;

    private static final String IP = "10." + (int) (Math.random() * 250) + "." + (int) (Math.random() * 250);
    private static int dem = 0;
    private static final String ANH = "https://example.com/anh.jpg";
    private final ObjectMapper json = new ObjectMapper();

    private static String auth() {
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:CHANGE_ME_IN_PROD".getBytes());
    }

    private ResultActions gui(MockHttpServletRequestBuilder rb, Object body) throws Exception {
        rb.header("Authorization", auth()).header("X-Forwarded-For", IP + "." + (dem++ / 60));
        if (body != null) rb.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(rb);
    }

    private ResultActions khach(String url) throws Exception {
        return mvc.perform(get(url).header("X-Forwarded-For", IP + "." + (dem++ / 60)));
    }

    private JsonNode doc(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private static Map<String, Object> slide(String ten, Object nl) {
        var m = new LinkedHashMap<String, Object>();
        m.put("anhUrl", ANH);
        m.put("tenAnh", ten + ".jpg");
        m.put("ten", ten);
        m.put("giaCapDoi", nl);
        m.put("trangThai", "hoat_dong");
        return m;
    }

    private JsonNode tao(Map<String, Object> body) throws Exception {
        return doc(gui(post("/api/v2/admin/slides"), body).andExpect(status().isCreated()));
    }

    // Bảng hero_slide có dữ liệu seed V8 — dọn sạch để các ca đếm/xếp thứ tự không phụ thuộc seed
    @BeforeEach
    void donSach() throws Exception {
        for (var s : doc(gui(get("/api/v2/admin/slides"), null))) {
            gui(delete("/api/v2/admin/slides/" + s.get("id").asText()), null).andExpect(status().isNoContent());
        }
    }

    @Test
    void taoSuaXoaVaViTri() throws Exception {
        var a = tao(slide("Slide A", 18990000));
        var b = tao(slide("Slide B", null));
        assertEquals(1, a.get("thuTu").asInt());
        assertEquals(2, b.get("thuTu").asInt());
        assertEquals("admin", a.get("nguoiDang").asText());
        assertTrue(b.get("giaCapDoi").isNull(), "giá trống = null, không phải 0");

        // đổi vị trí: B lên trước A; đầu danh sách mà bấm lên nữa → 400
        var ds = doc(gui(put("/api/v2/admin/slides/" + b.get("id").asText() + "/thu-tu"), Map.of("huong", "len")).andExpect(status().isOk()));
        assertEquals("Slide B", ds.get(0).get("ten").asText());
        gui(put("/api/v2/admin/slides/" + b.get("id").asText() + "/thu-tu"), Map.of("huong", "len")).andExpect(status().isBadRequest());
        // đổi vị trí không tăng version (sắp xếp không phải sửa nội dung)
        var aSau = doc(gui(get("/api/v2/admin/slides/" + a.get("id").asText()), null));
        assertEquals(a.get("version").asLong(), aSau.get("version").asLong());

        // sửa với version đúng → version tăng; version cũ → 409; thiếu version → 400
        var sua = slide("Slide A đổi", 20000000);
        sua.put("version", aSau.get("version").asLong());
        var a2 = doc(gui(put("/api/v2/admin/slides/" + a.get("id").asText()), sua).andExpect(status().isOk()));
        assertEquals("Slide A đổi", a2.get("ten").asText());
        assertTrue(a2.get("version").asLong() > aSau.get("version").asLong());
        gui(put("/api/v2/admin/slides/" + a.get("id").asText()), sua).andExpect(status().isConflict());
        sua.remove("version");
        gui(put("/api/v2/admin/slides/" + a.get("id").asText()), sua).andExpect(status().isBadRequest());

        gui(delete("/api/v2/admin/slides/" + a.get("id").asText()), null).andExpect(status().isNoContent());
        gui(get("/api/v2/admin/slides/" + a.get("id").asText()), null).andExpect(status().isNotFound());
    }

    @Test
    void chiBaTruongBatBuocVaGiaLaSo() throws Exception {
        // chỉ Ảnh nền, Tên ảnh, Tiêu đề bắt buộc: không mô tả/lịch/giá vẫn tạo được
        var toiThieu = new LinkedHashMap<String, Object>();
        toiThieu.put("anhUrl", ANH);
        toiThieu.put("tenAnh", "a.jpg");
        toiThieu.put("ten", "Chỉ ba trường");
        toiThieu.put("trangThai", "an");
        var ok = doc(gui(post("/api/v2/admin/slides"), toiThieu).andExpect(status().isCreated()));
        assertTrue(ok.get("moTa").isNull());
        assertTrue(ok.get("lichKhoiHanh").isNull());

        var thieuAnh = slide("X", null); thieuAnh.remove("anhUrl");
        gui(post("/api/v2/admin/slides"), thieuAnh).andExpect(status().isBadRequest());
        var tenTrang = slide("X", null); tenTrang.put("ten", "​ ㅤ");
        gui(post("/api/v2/admin/slides"), tenTrang).andExpect(status().isBadRequest());
        // giá âm / thập phân / chuỗi → 400 đúng ô
        gui(post("/api/v2/admin/slides"), slide("X", -1)).andExpect(status().isBadRequest());
        gui(post("/api/v2/admin/slides"), slide("X", 1000.5)).andExpect(status().isBadRequest());
        gui(post("/api/v2/admin/slides"), slide("X", "18.990.000đ")).andExpect(status().isBadRequest());
        // ảnh /uploads/ không có file thật → 400; trạng thái lạ → 400
        var anhMa = slide("X", null); anhMa.put("anhUrl", "/uploads/khong-co-file.png");
        gui(post("/api/v2/admin/slides"), anhMa).andExpect(status().isBadRequest());
        var ttLa = slide("X", null); ttLa.put("trangThai", "ngung");
        gui(post("/api/v2/admin/slides"), ttLa).andExpect(status().isBadRequest());
    }

    @Test
    void bannerCongKhaiDocSlideHoatDongTheoViTri() throws Exception {
        var a = slide("Slide Một", 18990000);
        a.put("moTa", "Mô tả một"); a.put("lichKhoiHanh", "Khởi hành hàng tuần");
        a.put("giaTreEm", 15990000); a.put("giaTreDuoi2", 0); a.put("giaCaNhan", 27000000);
        a.put("ghiChu", "ghi chú nội bộ");
        tao(a);
        var an = slide("Slide Ẩn", 1000); an.put("trangThai", "an");
        tao(an);
        tao(slide("Slide Hai", null));

        for (var url : new String[]{"/api/v2/public/hero-slides", "/api/open-tour/hero-slides"}) {
            var r = doc(khach(url).andExpect(status().isOk()));
            assertEquals(2, r.size(), url + ": chỉ slide Hoạt động");
            assertEquals("Slide Một", r.get(0).get("ten").asText());
            assertEquals("18.990.000đ", r.get(0).get("giaCapDoi").asText());
            assertEquals("15.990.000đ", r.get(0).get("giaTreEm").asText());
            assertEquals("Miễn phí", r.get(0).get("giaTreDuoi2").asText(), "trẻ ≤2t nhập 0 = Miễn phí");
            assertTrue(r.get(0).get("giaCaNhan").isNull(), "giá cá nhân là nội bộ, không ra API công khai");
            assertTrue(r.get(0).get("ghiChu").isNull(), "ghi chú là nội bộ");
            assertEquals("Mô tả một", r.get(0).get("moTa").asText());
            assertEquals(ANH, r.get(0).get("anhUrl").asText());
            assertEquals("Slide Hai", r.get(1).get("ten").asText());
            assertTrue(r.get(1).get("giaCapDoi").isNull(), "giá trống → null để banner bỏ dòng");
            assertEquals("", r.get(1).get("moTa").asText(), "mô tả trống → chuỗi rỗng như trước");
        }
    }

    @Test
    void khongCoSlideHoatDongThiMangRong() throws Exception {
        var an = slide("Chỉ có slide ẩn", 1000); an.put("trangThai", "an");
        tao(an);
        assertEquals(0, doc(khach("/api/v2/public/hero-slides").andExpect(status().isOk())).size(),
                "không fallback suy từ tour");
    }

    @Test
    void v1VaV2ChungBangVaV1LamV2409() throws Exception {
        // tạo ở v1 (giá số) → thấy ở v2
        var v1 = slide("Tạo từ v1", 5000000);
        var tao1 = doc(gui(post("/api/admin/slides"), v1).andExpect(status().isCreated()));
        assertEquals(5000000L, tao1.get("giaCapDoi").asLong());
        var thayV2 = doc(gui(get("/api/v2/admin/slides/" + tao1.get("id").asText()), null));
        assertEquals("Tạo từ v1", thayV2.get("ten").asText());

        // người B mở form v2 (giữ version cũ); người A sửa ở v1 KHÔNG gửi version (ghi đè như cũ) → B lưu sau phải 409
        var versionB = thayV2.get("version").asLong();
        var sua1 = slide("A sửa ở v1", 6000000);
        var a = doc(gui(put("/api/admin/slides/" + tao1.get("id").asText()), sua1).andExpect(status().isOk()));
        assertTrue(a.get("version").asLong() > versionB, "lưu từ v1 cũng tăng version");
        var suaB = slide("B sửa ở v2", 7000000);
        suaB.put("version", versionB);
        gui(put("/api/v2/admin/slides/" + tao1.get("id").asText()), suaB).andExpect(status().isConflict());
        assertEquals("A sửa ở v1", doc(gui(get("/api/v2/admin/slides/" + tao1.get("id").asText()), null)).get("ten").asText());

        // v1 cũng chỉ bắt 3 trường
        var toiThieu = new LinkedHashMap<String, Object>();
        toiThieu.put("anhUrl", ANH); toiThieu.put("tenAnh", "b.jpg"); toiThieu.put("ten", "v1 ba trường"); toiThieu.put("trangThai", "hoat_dong");
        gui(post("/api/admin/slides"), toiThieu).andExpect(status().isCreated());
    }

    @Test
    void slideCuAnhLaVanSuaChuDuoc() throws Exception {
        // slide cũ có anh_url không còn hợp lệ theo luật mới (file /uploads đã mất): chỉ sửa chữ, giữ ảnh → vẫn lưu được;
        // đổi sang ảnh /uploads khác không tồn tại → 400
        var s = tao(slide("Slide cũ", 1000));
        jdbc.update("update hero_slide set anh_url = '/uploads/da-mat.png' where id = ?::uuid", s.get("id").asText());
        var cu = doc(gui(get("/api/v2/admin/slides/" + s.get("id").asText()), null));
        var sua = slide("Slide cũ đổi tên", 1000);
        sua.put("anhUrl", "/uploads/da-mat.png");
        sua.put("version", cu.get("version").asLong());
        var ok = doc(gui(put("/api/v2/admin/slides/" + s.get("id").asText()), sua).andExpect(status().isOk()));
        assertEquals("/uploads/da-mat.png", ok.get("anhUrl").asText());
        sua.put("anhUrl", "/uploads/cung-khong-co.png");
        sua.put("version", ok.get("version").asLong());
        gui(put("/api/v2/admin/slides/" + s.get("id").asText()), sua).andExpect(status().isBadRequest());
    }

    @Test
    void doiViTriDongThoiKhong500VaHuongBatBuoc() throws Exception {
        var ids = new java.util.ArrayList<String>();
        for (int i = 1; i <= 6; i++) ids.add(tao(slide("Đồng thời " + i, null)).get("id").asText());
        // hướng thiếu / null → 400 (không được hiểu ngầm là "xuong")
        gui(put("/api/v2/admin/slides/" + ids.get(2) + "/thu-tu"), Map.of()).andExpect(status().isBadRequest());
        var nullHuong = new LinkedHashMap<String, Object>();
        nullHuong.put("huong", null);
        gui(put("/api/v2/admin/slides/" + ids.get(2) + "/thu-tu"), nullHuong).andExpect(status().isBadRequest());

        // 12 request đổi vị trí song song: không có 500 (hàng đợi bằng khoá tư vấn), vị trí cuối cùng vẫn 1..N không trùng
        var pool = java.util.concurrent.Executors.newFixedThreadPool(12);
        var kq = new java.util.ArrayList<java.util.concurrent.Future<Integer>>();
        for (int i = 0; i < 12; i++) {
            final String id = ids.get(i % ids.size());
            final String huong = i % 2 == 0 ? "xuong" : "len";
            kq.add(pool.submit(() -> gui(put("/api/v2/admin/slides/" + id + "/thu-tu"), Map.of("huong", huong)).andReturn().getResponse().getStatus()));
        }
        for (var f : kq) {
            int ma = f.get();
            assertTrue(ma == 200 || ma == 400 || ma == 409, "mã không mong đợi: " + ma);
        }
        pool.shutdown();
        var ds = doc(gui(get("/api/v2/admin/slides"), null));
        var thuTu = new java.util.TreeSet<Integer>();
        for (var s : ds) thuTu.add(s.get("thuTu").asInt());
        assertEquals(ds.size(), thuTu.size(), "Vị trí không được trùng");
    }

    @Test
    void thieuTrangThaiMacDinhHoatDongVaThongBaoTiengViet() throws Exception {
        var body = new LinkedHashMap<String, Object>();
        body.put("anhUrl", ANH); body.put("tenAnh", "a.jpg"); body.put("ten", "Không trạng thái");
        var ok = doc(gui(post("/api/v2/admin/slides"), body).andExpect(status().isCreated()));
        assertEquals("hoat_dong", ok.get("trangThai").asText());
        var dai = slide("X", null); dai.put("anhUrl", "http://a.com/" + "a".repeat(1100));
        var r = gui(post("/api/v2/admin/slides"), dai).andExpect(status().isBadRequest());
        assertTrue(doc(r).get("message").asText().contains("quá dài"), doc(r).toString());
        var ten = slide("X", null); ten.put("ten", "");
        assertTrue(doc(gui(post("/api/v2/admin/slides"), ten).andExpect(status().isBadRequest())).get("message").asText().contains("Bắt buộc nhập tiêu đề"));
    }

    @Test
    void canDangNhap() throws Exception {
        mvc.perform(get("/api/v2/admin/slides").header("X-Forwarded-For", IP + ".99")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/open-tour/hero-slides").header("X-Forwarded-For", IP + ".98")).andExpect(status().isOk());
    }
}
