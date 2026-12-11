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

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Vòng 30 (AC-134) — Xe: Hãng xe + Số ghế bắt buộc ở POST/PUT (đổi trạng thái KHÔNG đòi), cột giấy đăng kiểm,
 * danh sách Nốt đang gán xe. Postgres thật (Testcontainers) + Basic Auth thật như các test CMS v2.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CmsV2XeVong30IntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    private static String auth() {
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:CHANGE_ME_IN_PROD".getBytes());
    }

    private ResultActions gui(MockHttpServletRequestBuilder rb, Object body) throws Exception {
        body = V2TestPhienBan.them(mvc, rb, body, auth());
        rb.header("Authorization", auth());
        if (body != null) rb.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(rb);
    }

    private JsonNode tao(String path, Map<String, Object> body) throws Exception {
        var s = gui(post("/api/v2/admin/" + path), body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(s);
    }

    private String loaiXeId() throws Exception {
        var dv = tao("dich-vu", Map.of("ten", "DV " + UUID.randomUUID(), "ma", "", "trangThai", "hoat_dong"));
        return tao("loai-xe", Map.of("ten", "LX " + UUID.randomUUID(), "soCho", 16, "dichVuId", dv.get("id").asText(), "trangThai", "hoat_dong")).get("id").asText();
    }

    private Map<String, Object> xe(String lx) {
        var m = new LinkedHashMap<String, Object>();
        m.put("bienKiemSoat", "51V-" + UUID.randomUUID().toString().substring(0, 6));
        m.put("hangXe", "Toyota");
        m.put("loaiXeId", lx);
        m.put("soGhe", 16);
        m.put("trangThai", "dang_chay");
        return m;
    }

    @Test
    void thieuHangXeHoacSoGhe_400_dungO() throws Exception {
        var lx = loaiXeId();
        var thieuHang = xe(lx);
        thieuHang.remove("hangXe");
        gui(post("/api/v2/admin/xe"), thieuHang).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("hangXe: ")));
        var hangTrang = xe(lx);
        hangTrang.put("hangXe", "   ");
        gui(post("/api/v2/admin/xe"), hangTrang).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("hangXe: ")));
        var thieuGhe = xe(lx);
        thieuGhe.remove("soGhe");
        gui(post("/api/v2/admin/xe"), thieuGhe).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("soGhe: ")));
    }

    private String taiPdfLen() throws Exception {
        var pdf = new org.springframework.mock.web.MockMultipartFile("file", "dk.pdf", "application/pdf", new byte[]{'%', 'P', 'D', 'F', '-', '1', '.', '4', 10, 0, 0, 0});
        var kq = mvc.perform(multipart("/api/v2/admin/uploads").file(pdf).param("cho", "giay-to").header("Authorization", auth()).header("X-Forwarded-For", "10.30.0." + (int) (Math.random() * 200)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(kq).get("url").asText();
    }

    @Test
    void giayDangKiem_luuVaDoc_boTrongThiNull_chiNhanUploadCoThat() throws Exception {
        var lx = loaiXeId();
        var url = taiPdfLen();
        var m = xe(lx);
        m.put("giayDangKiemUrl", url);
        var x = tao("xe", m);
        org.junit.jupiter.api.Assertions.assertEquals(url, x.get("giayDangKiemUrl").asText());
        m.put("giayDangKiemUrl", "  ");
        gui(put("/api/v2/admin/xe/" + x.get("id").asText()), m).andExpect(status().isOk()).andExpect(jsonPath("$.giayDangKiemUrl").doesNotExist());
    }

    // Trang chi tiết dùng giayDangKiemUrl làm href → không nhận javascript:, http ngoài, đường dẫn thoát thư mục, file không tồn tại
    @Test
    void giayDangKiem_urlLa_400() throws Exception {
        var lx = loaiXeId();
        for (var xau : new String[]{"javascript:alert(1)", "https://evil.example/x.pdf", "/uploads/../etc/passwd", "/uploads/khong-co-file.pdf", "data:text/html,<script>1</script>"}) {
            var m = xe(lx);
            m.put("giayDangKiemUrl", xau);
            gui(post("/api/v2/admin/xe"), m).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("giayDangKiemUrl: ")));
        }
    }

    // Đổi trạng thái đi endpoint riêng, không đòi hãng/ghế; PUT đầy đủ thiếu hãng thì 400 đúng ô.
    @Test
    void doiTrangThaiKhongDoiHang_putDayDuThieuHangThi400() throws Exception {
        var lx = loaiXeId();
        var x = tao("xe", xe(lx));
        var id = x.get("id").asText();
        gui(put("/api/v2/admin/xe/" + id + "/trang-thai"), Map.of("trangThai", "bao_tri"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.trangThai", is("bao_tri")));
        var thieu = xe(lx);
        thieu.put("bienKiemSoat", x.get("bienKiemSoat").asText());
        thieu.remove("hangXe");
        gui(put("/api/v2/admin/xe/" + id), thieu).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", startsWith("hangXe: ")));
    }

    @Test
    void notDangGan_rongKhiChuaGan_xeLaThi404_chuaDangNhapThi401() throws Exception {
        var x = tao("xe", xe(loaiXeId()));
        mvc.perform(get("/api/v2/admin/xe/" + x.get("id").asText() + "/not").header("Authorization", auth()))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/v2/admin/xe/" + UUID.randomUUID() + "/not").header("Authorization", auth()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v2/admin/xe/" + x.get("id").asText() + "/not")).andExpect(status().isUnauthorized());
    }
}
