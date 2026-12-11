package com.example.booking.admin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.booking.tour.NgayLichTrinhEntity;
import com.example.booking.tour.TourEntity;
import com.example.booking.tour.TourRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Luồng quản lý đơn hàng ở trang admin — vòng 6 (ARCHITECTURE.md §7 bước 26-27,
 * PRD.md AC-28/AC-29). Cùng phong cách với AdminTourFlowIntegrationTest — Basic Auth
 * thật, Postgres thật (Testcontainers), tạo đơn qua chính API công khai /api/don-hang
 * rồi thao tác qua API admin.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class AdminDonHangFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TourRepository tourRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static String basicAuth() {
        // Khớp fallback dev trong application.yml (app.admin.username/password), giống
        // AdminTourFlowIntegrationTest.
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:CHANGE_ME_IN_PROD".getBytes());
    }

    private TourEntity tuyenDo() {
        UUID id = tourRepository.findAll().stream()
                .filter(t -> t.getTenTuyen().startsWith("Nagoya - Hakone"))
                .map(TourEntity::getId)
                .findFirst()
                .orElseThrow();
        return tourRepository.findById(id).orElseThrow();
    }

    private UUID taoDonHangMoi() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = new LinkedHashMap<String, Object>();
        body.put("tourId", tour.getId().toString());
        body.put("ngayLichTrinhId", ngay.getId().toString());
        body.put("ngayThamGia", LocalDate.now().plusDays(10).toString());
        body.put("soKhach", 2);
        body.put("phuongThuc", "VAN_PHONG");
        body.put("hoTen", "Trần Thị B");
        body.put("soDienThoai", "0987654321");
        body.put("email", "b@example.com");

        String res = mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String maDon = objectMapper.readTree(res).get("maDon").asText();

        // Danh sách admin trả về id nội bộ (UUID) của DonHang, không phải maDon — tra
        // ngược qua danh sách để lấy đúng id cần cho PUT trạng-thai.
        String dsRes = mockMvc.perform(get("/api/admin/don-hang").header("Authorization", basicAuth()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode ds = objectMapper.readTree(dsRes);
        for (JsonNode don : ds) {
            if (maDon.equals(don.get("maDon").asText())) {
                return UUID.fromString(don.get("id").asText());
            }
        }
        throw new IllegalStateException("Không tìm thấy đơn vừa tạo trong danh sách admin: " + maDon);
    }

    @Test
    void chuaDangNhap_layDanhSach_traVe401() throws Exception {
        mockMvc.perform(get("/api/admin/don-hang"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void chuaDangNhap_doiTrangThai_traVe401() throws Exception {
        UUID id = taoDonHangMoi();
        mockMvc.perform(put("/api/admin/don-hang/" + id + "/trang-thai")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trangThai\":\"DA_THANH_TOAN\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void dangNhapDung_doiTrangThai_luuNgayVaDocLaiThayDungTrangThaiMoi() throws Exception {
        UUID id = taoDonHangMoi();

        mockMvc.perform(put("/api/admin/don-hang/" + id + "/trang-thai")
                        .header("Authorization", basicAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trangThai\":\"DA_THANH_TOAN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai", is("DA_THANH_TOAN")));

        String dsRes = mockMvc.perform(get("/api/admin/don-hang").header("Authorization", basicAuth()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode ds = objectMapper.readTree(dsRes);
        boolean thayDoi = false;
        for (JsonNode don : ds) {
            if (id.toString().equals(don.get("id").asText())) {
                org.assertj.core.api.Assertions.assertThat(don.get("trangThai").asText()).isEqualTo("DA_THANH_TOAN");
                thayDoi = true;
            }
        }
        org.assertj.core.api.Assertions.assertThat(thayDoi).isTrue();
    }

    @Test
    void doiSangTrangThaiKhongHopLe_tra400() throws Exception {
        UUID id = taoDonHangMoi();

        mockMvc.perform(put("/api/admin/don-hang/" + id + "/trang-thai")
                        .header("Authorization", basicAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trangThai\":\"KHONG_TON_TAI\"}"))
                .andExpect(status().isBadRequest());
    }
}
