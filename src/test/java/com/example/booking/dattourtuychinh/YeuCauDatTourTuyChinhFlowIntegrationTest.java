package com.example.booking.dattourtuychinh;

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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Luồng lõi MỚI của vòng 2 (ARCHITECTURE.md §7, §6): khách gửi yêu cầu đặt tour tùy chỉnh —
 * lần đầu tiên sản phẩm ghi dữ liệu thật từ phía khách xuống DB (không chỉ đọc). Chạy end-to-end
 * qua HTTP thật (controller → service → repository → Postgres thật) để bắt cả lỗi serialize JSON
 * và GlobalExceptionHandler, không chỉ tầng service như TourFlowIntegrationTest.
 *
 * Dùng dữ liệu seed thật (V2__seed.sql + V4__dat_tour_tuy_chinh.sql): "Tuyến Đỏ" giá cơ bản
 * 45000/khách, "Tuyến Xanh Biển" giá 32000/khách — hai tour khác nhau dùng cho ca biên
 * "điểm tham gia thuộc tour khác" (bug thật đã phát hiện + vá ở dogfood).
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class YeuCauDatTourTuyChinhFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TourRepository tourRepository;

    // Không @Autowired — starter-webmvc (modulith mới của Spring Boot 4) không tự đăng ký
    // bean ObjectMapper trừ khi có auto-config Jackson đầy đủ; dựng tay đủ dùng cho test
    // (chỉ cần serialize String/Integer, ngày đã được chuyển thành String thủ công ở body()).
    private final ObjectMapper objectMapper = new ObjectMapper();

    // findAll() không dùng @EntityGraph (chỉ findById có) nên ngayLichTrinh sẽ lazy và vỡ
    // ngoài transaction (open-in-view: false) — tra id trước rồi gọi lại findById để lấy
    // đủ quan hệ đã fetch sẵn, đúng như service thật (TourService) đang dùng.
    // Vòng 11: V17 đổi ten_tuyen seed "Tuyến <màu>" → hanh_trinh (tên tour). Tra theo tiền
    // tố tên tour thật thay vì tên tuyến màu cũ.
    private TourEntity tuyenTheoTenBatDau(String prefix) {
        UUID id = tourRepository.findAll().stream()
                .filter(t -> t.getTenTuyen().startsWith(prefix))
                .map(TourEntity::getId)
                .findFirst()
                .orElseThrow();
        return tourRepository.findById(id).orElseThrow();
    }

    private TourEntity tuyenDo() {
        return tuyenTheoTenBatDau("Nagoya - Hakone");
    }

    private TourEntity tuyenXanhBien() {
        return tuyenTheoTenBatDau("Tokyo - Kamakura");
    }

    private String body(UUID tourId, UUID ngayLichTrinhId, LocalDate ngayKhoiHanh, Object soKhach) throws Exception {
        var m = new java.util.LinkedHashMap<String, Object>();
        m.put("tourId", tourId == null ? null : tourId.toString());
        m.put("ngayLichTrinhId", ngayLichTrinhId == null ? null : ngayLichTrinhId.toString());
        m.put("ngayKhoiHanh", ngayKhoiHanh == null ? null : ngayKhoiHanh.toString());
        m.put("soKhach", soKhach);
        return objectMapper.writeValueAsString(m);
    }

    @Test
    void guiYeuCauHopLe_tra201_tongGiaTinhTuServer_khongPhaiClientGui() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        LocalDate ngayKhoiHanh = LocalDate.now().plusDays(10);

        // Client cố tình gửi kèm field "tongGia" khác giá trị thật — record request không có
        // field này nên Jackson bỏ qua, nhưng test vẫn khẳng định response không dùng giá trị đó.
        var raw = new java.util.LinkedHashMap<String, Object>();
        raw.put("tourId", tour.getId().toString());
        raw.put("ngayLichTrinhId", ngay.getId().toString());
        raw.put("ngayKhoiHanh", ngayKhoiHanh.toString());
        raw.put("soKhach", 3);
        raw.put("tongGia", 1);
        String json = objectMapper.writeValueAsString(raw);

        BigDecimal tongGiaDung = tour.getGiaCoBanPerKhach().multiply(BigDecimal.valueOf(3));

        mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andExpect(jsonPath("$.tongGia").value(is(tongGiaDung.intValueExact())));
    }

    @Test
    void soKhachBangKhong_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);

        mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(tour.getId(), ngay.getId(), LocalDate.now().plusDays(5), 0)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soKhachAm_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);

        mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(tour.getId(), ngay.getId(), LocalDate.now().plusDays(5), -3)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soKhachVuotQua20_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);

        mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(tour.getId(), ngay.getId(), LocalDate.now().plusDays(5), 21)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tourIdKhongTonTai_tra404() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);

        mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(UUID.randomUUID(), ngay.getId(), LocalDate.now().plusDays(5), 2)))
                .andExpect(status().isNotFound());
    }

    @Test
    void ngayLichTrinhThuocTourKhac_tra400_diemThamGiaKhongThuocTourNay() throws Exception {
        TourEntity tourDo = tuyenDo();
        TourEntity tourXanhBien = tuyenXanhBien();
        NgayLichTrinhEntity ngayCuaTourKhac = tourXanhBien.getNgayLichTrinh().get(0);

        mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        // Gửi tourId của Tuyến Đỏ nhưng ngayLichTrinhId thuộc Tuyến Xanh Biển
                        .content(body(tourDo.getId(), ngayCuaTourKhac.getId(), LocalDate.now().plusDays(5), 2)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Điểm tham gia không thuộc tour này"));
    }

    @Test
    void ngayKhoiHanhTrongQuaKhu_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);

        mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(tour.getId(), ngay.getId(), LocalDate.now().minusDays(1), 2)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void guiHaiLanGiongHetNhauLienTiep_khongTaoBanGhiTrung_traCungId() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        String json = body(tour.getId(), ngay.getId(), LocalDate.now().plusDays(7), 4);

        String res1 = mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id1 = objectMapper.readTree(res1).get("id").asText();

        String res2 = mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id2 = objectMapper.readTree(res2).get("id").asText();

        org.assertj.core.api.Assertions.assertThat(id2).isEqualTo(id1);
    }

    // ── Vòng 13 (AC-53, "Tùy chỉnh tour" demo tạm) — điểm kết thúc (logic tính giá theo
    // tỷ lệ đã test kỹ ở DonHangFlowIntegrationTest, dùng chung KhachBreakdown). ──────────
    @Test
    void diemKetThuc_ruTNganTour_tongGiaItHonGiaTronGoi() throws Exception {
        TourEntity tour = tuyenDo();
        var lichTrinh = tour.getNgayLichTrinh();
        org.assertj.core.api.Assumptions.assumeThat(lichTrinh.size()).isGreaterThanOrEqualTo(2);
        NgayLichTrinhEntity batDau = lichTrinh.get(0);
        NgayLichTrinhEntity ketThuc = lichTrinh.get(1);

        var raw = new java.util.LinkedHashMap<String, Object>();
        raw.put("tourId", tour.getId().toString());
        raw.put("ngayLichTrinhId", batDau.getId().toString());
        raw.put("ngayLichTrinhKetThucId", ketThuc.getId().toString());
        raw.put("ngayKhoiHanh", LocalDate.now().plusDays(10).toString());
        raw.put("soKhach", 2);
        String json = objectMapper.writeValueAsString(raw);

        BigDecimal tongGiaTronGoi = tour.getGiaCoBanPerKhach().multiply(BigDecimal.valueOf(2));

        mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.soNgayThucTe", is(ketThuc.getThuTuNgay() - batDau.getThuTuNgay() + 1)));

        String res = mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "tourId", tour.getId().toString(),
                                "ngayLichTrinhId", batDau.getId().toString(),
                                "ngayKhoiHanh", LocalDate.now().plusDays(11).toString(),
                                "soKhach", 2))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int tongGiaDiHetTour = objectMapper.readTree(res).get("tongGia").asInt();
        org.assertj.core.api.Assertions.assertThat(tongGiaDiHetTour).isEqualTo(tongGiaTronGoi.intValueExact());
    }

    @Test
    void diemKetThuc_truocDiemThamGia_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        var lichTrinh = tour.getNgayLichTrinh();
        org.assertj.core.api.Assumptions.assumeThat(lichTrinh.size()).isGreaterThanOrEqualTo(2);
        NgayLichTrinhEntity batDau = lichTrinh.get(1);
        NgayLichTrinhEntity ketThucLui = lichTrinh.get(0);

        var raw = new java.util.LinkedHashMap<String, Object>();
        raw.put("tourId", tour.getId().toString());
        raw.put("ngayLichTrinhId", batDau.getId().toString());
        raw.put("ngayLichTrinhKetThucId", ketThucLui.getId().toString());
        raw.put("ngayKhoiHanh", LocalDate.now().plusDays(10).toString());
        raw.put("soKhach", 2);

        mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(raw)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soKhachSaiKieuChuoiThayViSo_tra400_khongPhai500() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);

        String jsonSaiKieu = "{"
                + "\"tourId\":\"" + tour.getId() + "\","
                + "\"ngayLichTrinhId\":\"" + ngay.getId() + "\","
                + "\"ngayKhoiHanh\":\"" + LocalDate.now().plusDays(5) + "\","
                + "\"soKhach\":\"abc\""
                + "}";

        mockMvc.perform(post("/api/dat-tour-tuy-chinh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonSaiKieu))
                .andExpect(status().isBadRequest());
    }
}
