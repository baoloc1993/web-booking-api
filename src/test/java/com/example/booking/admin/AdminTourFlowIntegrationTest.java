package com.example.booking.admin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.booking.dattourtuychinh.YeuCauDatTourTuyChinhEntity;
import com.example.booking.dattourtuychinh.YeuCauDatTourTuyChinhRepository;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Luồng CRUD tour ở trang admin (vòng 4, ARCHITECTURE.md §7 bước 9-14). Chạy end-to-end
 * qua HTTP thật với Basic Auth (AdminSecurityConfig), Postgres thật (Testcontainers) —
 * khớp cách YeuCauDatTourTuyChinhFlowIntegrationTest đã kiểm luồng vòng 2.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class AdminTourFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TourRepository tourRepository;

    @Autowired
    private YeuCauDatTourTuyChinhRepository yeuCauRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static String basicAuth() {
        // Khớp fallback dev trong application.yml (app.admin.username/password) — test
        // không set ADMIN_USERNAME/ADMIN_PASSWORD nên dùng đúng giá trị mặc định đó.
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:CHANGE_ME_IN_PROD".getBytes());
    }

    private String tourMoiBody() {
        return """
            {
              "tenTuyen": "Tuyến Test Admin",
              "hanhTrinh": "Osaka - Kobe - Osaka",
              "soNgay": 2, "soDem": 1,
              "diemKhoiHanh": "Osaka",
              "tanSuatKhoiHanh": "Thứ 2 hàng tuần",
              "ngonNguHdv": "Tiếng Việt",
              "giaCoBanPerKhach": 20000,
              "lichTrinh": [
                {"thuTuNgay": 1, "tieuDe": "Ngày 1 — OSAKA", "mocGio": [
                  {"thuTuMoc": 1, "gio": "08:00", "hoatDong": "Khởi hành"}
                ]},
                {"thuTuNgay": 2, "tieuDe": "Ngày 2 — KOBE", "mocGio": [
                  {"thuTuMoc": 1, "gio": "09:00", "hoatDong": "Tham quan Kobe"}
                ]}
              ],
              "diemThamQuan": [
                {"ten": "Lâu đài Osaka", "moTa": "Biểu tượng thành phố", "gia": null}
              ],
              "bangGia": [
                {"tieuDe": "Giá bao gồm", "noiDungTieuDe": "Giá bao gồm", "noiDungDoanVan": ["Xe + HDV"]},
                {"tieuDe": "Giá không bao gồm", "noiDungTieuDe": "Giá không bao gồm", "noiDungDoanVan": ["Ăn uống"]}
              ]
            }
            """;
    }

    @Test
    void chuaDangNhap_traVe401() throws Exception {
        mockMvc.perform(get("/api/admin/tours"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void saiMatKhau_traVe401() throws Exception {
        mockMvc.perform(get("/api/admin/tours").header("Authorization",
                        "Basic " + java.util.Base64.getEncoder().encodeToString("admin:saibet".getBytes())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void themMoi_luuDuLichTrinhVaDiemDuLichVaBangGia_roiXoaDuoc() throws Exception {
        var res = mockMvc.perform(post("/api/admin/tours")
                        .header("Authorization", basicAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tourMoiBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenTuyen", is("Tuyến Test Admin")))
                .andExpect(jsonPath("$.lichTrinh.length()", is(2)))
                .andExpect(jsonPath("$.diemThamQuan.length()", is(1)))
                .andExpect(jsonPath("$.bangGia[0].noiDungDoanVan[0]", is("Xe + HDV")))
                .andReturn();
        JsonNode created = objectMapper.readTree(res.getResponse().getContentAsString());
        UUID id = UUID.fromString(created.get("id").asText());

        // Xuất hiện ở danh sách công khai ngay (GET /api/tours không auth)
        mockMvc.perform(get("/api/tours/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenTuyen", is("Tuyến Test Admin")));

        mockMvc.perform(delete("/api/admin/tours/" + id).header("Authorization", basicAuth()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/tours/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void suaTour_giuNguyenIdNgayLichTrinh_khiThuTuNgayKhopLai() throws Exception {
        var res = mockMvc.perform(post("/api/admin/tours")
                        .header("Authorization", basicAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tourMoiBody()))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode created = objectMapper.readTree(res.getResponse().getContentAsString());
        UUID tourId = UUID.fromString(created.get("id").asText());
        UUID ngay1IdCu = tourRepository.findById(tourId).orElseThrow().getNgayLichTrinh().stream()
                .filter(n -> n.getThuTuNgay() == 1).findFirst().orElseThrow().getId();

        // Sửa: đổi tiêu đề ngày 1, GIỮ thuTuNgay=1 → id phải không đổi
        var suaBody = """
            {
              "tenTuyen": "Tuyến Test Admin", "hanhTrinh": "Osaka - Kobe - Osaka",
              "soNgay": 2, "soDem": 1, "diemKhoiHanh": "Osaka", "tanSuatKhoiHanh": "Thứ 2 hàng tuần",
              "ngonNguHdv": "Tiếng Việt", "giaCoBanPerKhach": 20000,
              "lichTrinh": [
                {"thuTuNgay": 1, "tieuDe": "Ngày 1 — OSAKA (đã sửa)", "mocGio": [{"thuTuMoc": 1, "gio": "08:00", "hoatDong": "Khởi hành"}]},
                {"thuTuNgay": 2, "tieuDe": "Ngày 2 — KOBE", "mocGio": [{"thuTuMoc": 1, "gio": "09:00", "hoatDong": "Tham quan Kobe"}]}
              ],
              "diemThamQuan": [],
              "bangGia": [
                {"tieuDe": "Giá bao gồm", "noiDungTieuDe": "Giá bao gồm", "noiDungDoanVan": ["Xe"]},
                {"tieuDe": "Giá không bao gồm", "noiDungTieuDe": "Giá không bao gồm", "noiDungDoanVan": ["Ăn"]}
              ]
            }
            """;
        mockMvc.perform(put("/api/admin/tours/" + tourId)
                        .header("Authorization", basicAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(suaBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lichTrinh[0].tieuDe", is("Ngày 1 — OSAKA (đã sửa)")));

        UUID ngay1IdMoi = tourRepository.findById(tourId).orElseThrow().getNgayLichTrinh().stream()
                .filter(n -> n.getThuTuNgay() == 1).findFirst().orElseThrow().getId();
        org.assertj.core.api.Assertions.assertThat(ngay1IdMoi).isEqualTo(ngay1IdCu);
    }

    @Test
    void xoaTour_bChanKhiDangCoYeuCauLienQuan() throws Exception {
        var res = mockMvc.perform(post("/api/admin/tours")
                        .header("Authorization", basicAuth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tourMoiBody()))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode created = objectMapper.readTree(res.getResponse().getContentAsString());
        UUID tourId = UUID.fromString(created.get("id").asText());
        TourEntity tour = tourRepository.findById(tourId).orElseThrow();
        NgayLichTrinhEntity ngay1 = tour.getNgayLichTrinh().get(0);

        var yeuCau = new YeuCauDatTourTuyChinhEntity();
        yeuCau.setTour(tour);
        yeuCau.setNgayLichTrinh(ngay1);
        yeuCau.setNgayKhoiHanh(LocalDate.now().plusDays(10));
        yeuCau.setSoKhach(2);
        yeuCau.setSoNguoiLon(2);
        yeuCau.setSoTreEm(0);
        yeuCau.setSoTreDuoi2(0);
        yeuCau.setTongGia(BigDecimal.valueOf(40000));
        yeuCau.setTaoLuc(LocalDateTime.now());
        yeuCauRepository.save(yeuCau);

        mockMvc.perform(delete("/api/admin/tours/" + tourId).header("Authorization", basicAuth()))
                .andExpect(status().isConflict());
    }
}
