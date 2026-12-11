package com.example.booking.v2;

import com.example.booking.common.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.Environment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Arrays;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Vòng 22 (AC-101) — upload v2 nới 10MB, quá cỡ/HEIC trả 400 JSON tiếng Việt; v1 vẫn giữ 5MB.
 * MockMvc không đi qua Tomcat/multipart resolver thật nên giới hạn multipart và max-swallow-size chỉ kiểm bằng cấu hình,
 * còn nhánh MaxUploadSizeExceededException kiểm bằng gọi thẳng handler.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CmsV2UploadGioiHanIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired private MockMvc mvc;
    @Autowired private Environment env;

    private static String auth() {
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:CHANGE_ME_IN_PROD".getBytes());
    }

    private static byte[] png(int size) {
        var b = new byte[size];
        Arrays.fill(b, (byte) 0);
        b[0] = (byte) 0x89; b[1] = 'P'; b[2] = 'N'; b[3] = 'G';
        return b;
    }

    private static final long MB = 1024L * 1024;

    @Test
    void v2_anh8MB_hopLe_200() throws Exception {
        var f = new MockMultipartFile("file", "a.png", "image/png", png((int) (8 * MB)));
        mvc.perform(multipart("/api/v2/admin/uploads").file(f).header("Authorization", auth()).header("X-Forwarded-For", "10.22.1.1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.url", containsString("/uploads/")));
    }

    @Test
    void v2_anh12MB_400_noi10MB() throws Exception {
        var f = new MockMultipartFile("file", "a.png", "image/png", png((int) (12 * MB)));
        mvc.perform(multipart("/api/v2/admin/uploads").file(f).header("Authorization", auth()).header("X-Forwarded-For", "10.22.1.2"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("10MB")));
    }

    @Test
    void v2_heic_400_noiHEIC() throws Exception {
        var f = new MockMultipartFile("file", "IMG_1.heic", "image/heic", new byte[]{0, 0, 0, 24, 'f', 't', 'y', 'p'});
        mvc.perform(multipart("/api/v2/admin/uploads").file(f).header("Authorization", auth()).header("X-Forwarded-For", "10.22.1.3"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("HEIC")));
    }

    // Ca biên đúng ngưỡng (ARCHITECTURE §6 vòng 22): controller so `> MAX_SIZE_BYTES` — đổi nhầm thành `>=`
    // sẽ chặn oan đúng 10MB; đổi nhầm điều kiện ngược lại sẽ lọt 10MB+1.
    @Test
    void v2_anhDung10MB_hopLe_200() throws Exception {
        var f = new MockMultipartFile("file", "dung10mb.png", "image/png", png((int) (10 * MB)));
        mvc.perform(multipart("/api/v2/admin/uploads").file(f).header("Authorization", auth()).header("X-Forwarded-For", "10.22.1.5"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.url", containsString("/uploads/")));
    }

    @Test
    void v2_anh10MBCongMotByte_400_noi10MB() throws Exception {
        var f = new MockMultipartFile("file", "vuot10mb.png", "image/png", png((int) (10 * MB) + 1));
        mvc.perform(multipart("/api/v2/admin/uploads").file(f).header("Authorization", auth()).header("X-Forwarded-For", "10.22.1.6"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("10MB")));
    }

    // Request multipart không kèm phần "file" (client hỏng/gửi thiếu) — từng là lớp lỗi rơi xuống 500 ở
    // các endpoint khác (GlobalExceptionHandler#missingPart, dogfood vòng 14); kiểm riêng cho upload v2.
    @Test
    void v2_thieuPhanFile_400_khong500() throws Exception {
        mvc.perform(multipart("/api/v2/admin/uploads").header("Authorization", auth()).header("X-Forwarded-For", "10.22.1.7"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("Thiếu dữ liệu")));
    }

    @Test
    void v1_anh7MB_vanBiChan5MB() throws Exception {
        var f = new MockMultipartFile("file", "a.png", "image/png", png((int) (7 * MB)));
        mvc.perform(multipart("/api/admin/uploads").file(f).header("Authorization", auth()).header("X-Forwarded-For", "10.22.1.4"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("5MB")));
    }

    @Test
    void handler_chonCauTheoDuongDan() {
        var h = new GlobalExceptionHandler();
        var e = new MaxUploadSizeExceededException(11 * MB);
        var v2 = h.fileTooLarge(e, new MockHttpServletRequest("POST", "/api/v2/admin/uploads"));
        var v1 = h.fileTooLarge(e, new MockHttpServletRequest("POST", "/api/admin/uploads"));
        assertEquals(400, v2.getStatusCode().value());
        assertEquals(400, v1.getStatusCode().value());
        assertTrue(v2.getBody().toString().contains("10MB"));
        assertTrue(v1.getBody().toString().contains("5MB"));
    }

    @Test
    void cauHinh_multipart11MB_swallow12MB() {
        assertEquals("11MB", env.getProperty("spring.servlet.multipart.max-file-size"));
        assertEquals("11MB", env.getProperty("spring.servlet.multipart.max-request-size"));
        assertEquals("12MB", env.getProperty("server.tomcat.max-swallow-size"));
    }

    // Vòng 30 (AC-134): PDF chỉ nhận khi ô khai ?cho=giay-to (Giấy đăng kiểm Xe); ô ảnh thường vẫn từ chối
    private static byte[] pdf() {
        return new byte[]{'%', 'P', 'D', 'F', '-', '1', '.', '4', 10, 0, 0, 0};
    }

    @Test
    void v2_pdfChoGiayTo_200_duoiPdf() throws Exception {
        var f = new MockMultipartFile("file", "dangkiem.pdf", "application/pdf", pdf());
        mvc.perform(multipart("/api/v2/admin/uploads").file(f).param("cho", "giay-to").header("Authorization", auth()).header("X-Forwarded-For", "10.22.1.8"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.url", containsString(".pdf")));
    }

    @Test
    void v2_pdfOAnhThuong_400() throws Exception {
        var f = new MockMultipartFile("file", "dangkiem.pdf", "application/pdf", pdf());
        mvc.perform(multipart("/api/v2/admin/uploads").file(f).header("Authorization", auth()).header("X-Forwarded-For", "10.22.1.9"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("Chỉ nhận ảnh")));
    }

    @Test
    void v2_pdfGia_400() throws Exception {
        var f = new MockMultipartFile("file", "gia.pdf", "application/pdf", new byte[]{'M', 'Z', 0, 0, 0, 0, 0, 0});
        mvc.perform(multipart("/api/v2/admin/uploads").file(f).param("cho", "giay-to").header("Authorization", auth()).header("X-Forwarded-For", "10.22.1.10"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("không phải PDF")));
    }

    // Vòng 30: file tải lên phục vụ kèm X-Content-Type-Options: nosniff (chặn polyglot PDF/HTML bị đoán lại thành HTML)
    @Test
    void uploadsPhucVuKemNosniff() throws Exception {
        var pdf = new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[]{'%', 'P', 'D', 'F', '-', '1', '.', '4', 10, 0, 0, 0});
        var kq = mvc.perform(multipart("/api/v2/admin/uploads").file(pdf).param("cho", "giay-to").header("Authorization", auth()).header("X-Forwarded-For", "10.22.1.11"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var url = kq.replaceAll(".*\"url\":\"([^\"]+)\".*", "$1");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("X-Content-Type-Options", "nosniff"));
    }
}
