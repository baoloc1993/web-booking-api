package com.example.booking.v2;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CMS v2 vòng 14 (AC-54..AC-59) — Postgres thật (Testcontainers), Basic Auth thật, đi qua
 * API như frontend: dịch vụ → loại xe → xe → điểm, kèm các ca chặn của AC-59 và phép kiểm
 * "v1 không hề hấn" (AC-59d).
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CmsV2FlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private MockMvc mvc;

    private final ObjectMapper json = new ObjectMapper();

    private static String auth() {
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:CHANGE_ME_IN_PROD".getBytes());
    }

    private ResultActions gui(MockHttpServletRequestBuilder rb, Object body) throws Exception {
        body = V2TestPhienBan.them(mvc, rb, body, auth());   // vòng 19: PUT cần version — helper chỉ nhét version hiện tại
        rb.header("Authorization", auth());
        if (body != null) rb.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(rb);
    }

    private JsonNode tao(String path, Map<String, Object> body) throws Exception {
        var s = gui(post("/api/v2/admin/" + path), body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(s);
    }

    private JsonNode dichVu(String ten, String ma) throws Exception {
        var m = new java.util.LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("ma", ma);
        m.put("trangThai", "hoat_dong");
        return tao("dich-vu", m);
    }

    private JsonNode loaiXe(String ten, int soCho, String dichVuId) throws Exception {
        return tao("loai-xe", Map.of("ten", ten, "soCho", soCho, "dichVuId", dichVuId, "trangThai", "hoat_dong"));
    }

    private Map<String, Object> diem(String ten, String loai, String thanhPho) {
        var m = new java.util.LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("loaiDiem", loai);
        m.put("quocGia", "Nhật Bản");
        m.put("thanhPho", thanhPho);
        m.put("trangThai", "hoat_dong");
        return m;
    }

    @Test
    void chuaDangNhapBiChan_vaV1KhongDoi() throws Exception {
        mvc.perform(get("/api/v2/admin/dich-vu")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v2/admin/uploads")).andExpect(status().isUnauthorized());
        // v1: admin vẫn cần auth, API công khai vẫn mở — không bị chuỗi lọc v2 nuốt
        mvc.perform(get("/api/admin/tours")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/tours").header("Authorization", auth())).andExpect(status().isOk());
        mvc.perform(get("/api/tours")).andExpect(status().isOk());
    }

    @Test
    void dichVu_maTuSinh_suaTayDuoc_trungBaoDungO() throws Exception {
        var a = dichVu("Đưa đón sân bay", "");
        org.junit.jupiter.api.Assertions.assertEquals("DUA_DON_SAN_BAY", a.get("ma").asText());

        // sửa tay được
        gui(put("/api/v2/admin/dich-vu/" + a.get("id").asText()),
                Map.of("ten", "Đưa đón sân bay", "ma", "airport transfer", "trangThai", "hoat_dong"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.ma", is("AIRPORT_TRANSFER")));

        // trùng mã → 409, message mang tiền tố đúng ô
        gui(post("/api/v2/admin/dich-vu"), Map.of("ten", "Khác", "ma", "AIRPORT_TRANSFER", "trangThai", "hoat_dong"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", startsWith("ma: ")));

        // thiếu tên → 400 đúng trường
        gui(post("/api/v2/admin/dich-vu"), Map.of("ten", "  ", "trangThai", "hoat_dong"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("ten: ")));
    }

    @Test
    void xoaChanKhiConBanGhiCon_vaXoaDuocKhiTrong() throws Exception {
        var dv = dichVu("Xe tour chặn xoá", "XE_TOUR_CHAN_XOA");
        var lx = loaiXe("Xe 45 chỗ", 45, dv.get("id").asText());
        var xe = tao("xe", Map.of("bienKiemSoat", "51b-12345", "hangXe", "Toyota", "soGhe", 45, "loaiXeId", lx.get("id").asText(), "trangThai", "dang_chay"));

        // biển số chuẩn hoá HOA + số ghế giữ đúng số gửi lên (vòng 30: bắt buộc, FE tự điền theo loại xe)
        org.junit.jupiter.api.Assertions.assertEquals("51B-12345", xe.get("bienKiemSoat").asText());
        org.junit.jupiter.api.Assertions.assertEquals(45, xe.get("soGhe").asInt());

        gui(delete("/api/v2/admin/dich-vu/" + dv.get("id").asText()), null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("1 loại xe")));
        gui(delete("/api/v2/admin/loai-xe/" + lx.get("id").asText()), null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("1 xe")));

        // trùng biển số (khác chữ hoa/thường) → 409 đúng ô
        gui(post("/api/v2/admin/xe"), Map.of("bienKiemSoat", "51B-12345", "hangXe", "Toyota", "soGhe", 16, "loaiXeId", lx.get("id").asText(), "trangThai", "dang_chay"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", startsWith("bienKiemSoat: ")));

        // xe hoán cải: số ghế sửa tay; đổi so_cho loại xe KHÔNG hồi tố
        gui(put("/api/v2/admin/xe/" + xe.get("id").asText()),
                Map.of("bienKiemSoat", "51B-12345", "hangXe", "Toyota", "loaiXeId", lx.get("id").asText(), "soGhe", 50, "trangThai", "bao_tri"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.soGhe", is(50)));
        gui(put("/api/v2/admin/loai-xe/" + lx.get("id").asText()),
                Map.of("ten", "Xe 45 chỗ", "soCho", 47, "dichVuId", dv.get("id").asText(), "trangThai", "hoat_dong")).andExpect(status().isOk());
        gui(get("/api/v2/admin/xe/" + xe.get("id").asText()), null).andExpect(jsonPath("$.soGhe", is(50)));

        // gỡ từ lá lên gốc
        gui(delete("/api/v2/admin/xe/" + xe.get("id").asText()), null).andExpect(status().isNoContent());
        gui(delete("/api/v2/admin/loai-xe/" + lx.get("id").asText()), null).andExpect(status().isNoContent());
        gui(delete("/api/v2/admin/dich-vu/" + dv.get("id").asText()), null).andExpect(status().isNoContent());
    }

    @Test
    void dichVuNgung_khongChonChoBanGhiMoi_nhungBanGhiCuVanSuaDuoc() throws Exception {
        var dv = dichVu("Dịch vụ sẽ ngừng", "SE_NGUNG");
        var lx = loaiXe("Loại xe cũ", 16, dv.get("id").asText());
        gui(put("/api/v2/admin/dich-vu/" + dv.get("id").asText() + "/trang-thai"), Map.of("trangThai", "ngung")).andExpect(status().isOk());

        // bản ghi MỚI chọn dịch vụ đã ngừng → chặn
        gui(post("/api/v2/admin/loai-xe"), Map.of("ten", "Mới", "soCho", 7, "dichVuId", dv.get("id").asText(), "trangThai", "hoat_dong"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("dichVuId: ")));
        // bản ghi CŨ vẫn sửa được field khác, vẫn hiện đúng tên dịch vụ
        gui(put("/api/v2/admin/loai-xe/" + lx.get("id").asText()),
                Map.of("ten", "Loại xe cũ (sửa)", "soCho", 17, "dichVuId", dv.get("id").asText(), "trangThai", "hoat_dong"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.dichVuTen", is("Dịch vụ sẽ ngừng")));
    }

    @Test
    void diem_maTheoTienTo_giaChiChoThamQuan_toaDoDuCap() throws Exception {
        var a = diem("Sân bay Kansai", "don_tra", "Osaka");
        var d1 = tao("diem", a);
        org.junit.jupiter.api.Assertions.assertEquals("OSA-001", d1.get("ma").asText());

        // Osaki cùng tiền tố OSA → KHÔNG được ra OSA-001 lần nữa
        var d2 = tao("diem", diem("Ga Osaki", "chung", "Osaki"));
        org.junit.jupiter.api.Assertions.assertEquals("OSA-002", d2.get("ma").asText());

        // xoá điểm đầu rồi thêm: số kế = MAX+1, không COUNT+1 (COUNT+1 sẽ đụng OSA-002 đang sống)
        gui(delete("/api/v2/admin/diem/" + d1.get("id").asText()), null).andExpect(status().isNoContent());
        var d3 = tao("diem", diem("Lâu đài Osaka", "chung", "Osaka"));
        org.junit.jupiter.api.Assertions.assertEquals("OSA-003", d3.get("ma").asText());

        // Thăm quan: cả hai giá bắt buộc, giaTu ≤ giaDen
        var tq = diem("Fushimi Inari", "tham_quan", "Kyoto");
        gui(post("/api/v2/admin/diem"), tq).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("giaTu: ")));
        tq.put("giaTu", 100);
        tq.put("giaDen", 50);
        gui(post("/api/v2/admin/diem"), tq).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("giaDen: ")));
        tq.put("giaDen", 300);
        var kyo = tao("diem", tq);
        org.junit.jupiter.api.Assertions.assertEquals("KYO-001", kyo.get("ma").asText());

        // Đổi sang Điểm nghỉ → khoảng giá về NULL, không giữ giá mồ côi
        var sua = diem("Fushimi Inari", "nghi", "Kyoto");
        sua.put("giaTu", 100);
        sua.put("giaDen", 300);
        gui(put("/api/v2/admin/diem/" + kyo.get("id").asText()), sua)
                .andExpect(status().isOk()).andExpect(jsonPath("$.giaTu").doesNotExist()).andExpect(jsonPath("$.giaDen").doesNotExist())
                .andExpect(jsonPath("$.ma", is("KYO-001")));

        // Nửa toạ độ → 400; đủ cặp → lưu; ngoài dải → 400
        var td = diem("Ga Kyoto", "chung", "Kyoto");
        td.put("viDo", 34.985);
        gui(post("/api/v2/admin/diem"), td).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("kinhDo: ")));
        td.put("kinhDo", 135.758);
        gui(post("/api/v2/admin/diem"), td).andExpect(status().isCreated()).andExpect(jsonPath("$.viDo", is(34.985)));
        td.put("viDo", 91);
        gui(post("/api/v2/admin/diem"), td).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("viDo: ")));

        // Thành phố không có chữ Latin → tiền tố DIA; ít hơn 3 chữ → đệm X
        var kanji = tao("diem", diem("Chùa", "chung", "京都"));
        org.junit.jupiter.api.Assertions.assertEquals("DIA-001", kanji.get("ma").asText());
        var ngan = tao("diem", diem("Điểm", "chung", "Hà"));
        org.junit.jupiter.api.Assertions.assertEquals("HAX-001", ngan.get("ma").asText());
    }

    @Test
    void diem_galleryThayTheVaChiNhanDuongDanDoUploadTraVe() throws Exception {
        // Vòng 19 (AC-82d): đường dẫn nội bộ phải trỏ file đã upload THẬT — test cũ dùng /uploads/a.jpg bịa, nay upload thật rồi dùng URL trả về
        var a = uploadThat();
        var u1 = uploadThat();
        var u2 = uploadThat();
        var body = diem("Có ảnh", "chung", "Nagoya");
        body.put("anhBiaUrl", a);
        body.put("anh", java.util.List.of(u1, u2));
        var d = tao("diem", body);
        gui(get("/api/v2/admin/diem/" + d.get("id").asText()), null)
                .andExpect(jsonPath("$.anh[0]", is(u1))).andExpect(jsonPath("$.anh[1]", is(u2)));

        // URL ngoài / có ".." bị từ chối
        body.put("anhBiaUrl", "http://evil.example/x.jpg");
        gui(put("/api/v2/admin/diem/" + d.get("id").asText()), body).andExpect(status().isBadRequest());

        // anh = null → giữ nguyên; anh = [] → xoá hết
        body.put("anhBiaUrl", a);
        body.remove("anh");
        gui(put("/api/v2/admin/diem/" + d.get("id").asText()), body).andExpect(jsonPath("$.anh.length()", is(2)));
        body.put("anh", java.util.List.of());
        gui(put("/api/v2/admin/diem/" + d.get("id").asText()), body).andExpect(jsonPath("$.anh.length()", is(0)));
    }

    private String uploadThat() throws Exception {
        var png = new MockMultipartFile("file", "x.png", "image/png",
                new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0});
        var r = mvc.perform(multipart("/api/v2/admin/uploads").file(png).header("Authorization", auth()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(r).get("url").asText();
    }

    @Test
    void upload_chiNhanAnhThat() throws Exception {
        var gia = new MockMultipartFile("file", "x.jpg", "image/jpeg", "khong-phai-anh-that".getBytes());
        mvc.perform(multipart("/api/v2/admin/uploads").file(gia).header("Authorization", auth())).andExpect(status().isBadRequest());

        var png = new MockMultipartFile("file", "x.png", "image/png",
                new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0});
        mvc.perform(multipart("/api/v2/admin/uploads").file(png).header("Authorization", auth()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.url", startsWith("/uploads/")));
    }

    @Test
    void requestSai_traMaDung_khongPhaiNamTram() throws Exception {
        // NUL trong chuỗi → 400 đúng ô (trước đây rơi xuống 500 từ Postgres)
        gui(post("/api/v2/admin/dich-vu"), Map.of("ten", "a" + (char) 0 + "b", "trangThai", "hoat_dong"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("ten: ")));
        // giá có trần
        var tq = diem("Giá khổng lồ", "tham_quan", "Tokyo");
        tq.put("giaTu", 0);
        tq.put("giaDen", new java.math.BigDecimal("1e30"));
        gui(post("/api/v2/admin/diem"), tq).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("giaDen: ")));
        // đường không tồn tại / sai method / thiếu part → không 500
        gui(get("/api/v2/admin/nope"), null).andExpect(status().isNotFound());
        gui(get("/api/v2/admin/xe-may"), null).andExpect(status().isNotFound()); // vòng 18: 11 danh mục v2 đã có thật, dùng đường không thuộc mô hình nào
        gui(patch("/api/v2/admin/dich-vu"), null).andExpect(status().isMethodNotAllowed());
        mvc.perform(post("/api/v2/admin/uploads").header("Authorization", auth()).contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().is4xxClientError());
    }
}
