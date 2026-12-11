package com.example.booking.donhang;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.booking.dattourtuychinh.YeuCauDatTourTuyChinhRepository;
import com.example.booking.tour.NgayLichTrinhEntity;
import com.example.booking.tour.TourEntity;
import com.example.booking.tour.TourRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Luồng lõi thanh toán khi đặt tour — vòng 6 (ARCHITECTURE.md §7 bước 21-24, PRD.md AC-27).
 * Chạy end-to-end qua HTTP thật (controller → service → repository → Postgres thật),
 * cùng phong cách với YeuCauDatTourTuyChinhFlowIntegrationTest.
 *
 * Dùng dữ liệu seed thật (V2__seed.sql): "Tuyến Đỏ" giá 45000/khách.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class DonHangFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TourRepository tourRepository;

    @Autowired
    private DonHangRepository donHangRepository;

    @Autowired
    private YeuCauDatTourTuyChinhRepository yeuCauRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private TourEntity tuyenDo() {
        UUID id = tourRepository.findAll().stream()
                .filter(t -> t.getTenTuyen().startsWith("Nagoya - Hakone"))
                .map(TourEntity::getId)
                .findFirst()
                .orElseThrow();
        return tourRepository.findById(id).orElseThrow();
    }

    private Map<String, Object> baseBody(TourEntity tour, NgayLichTrinhEntity ngay, int soKhach, String phuongThuc) {
        var m = new LinkedHashMap<String, Object>();
        m.put("tourId", tour.getId().toString());
        m.put("ngayLichTrinhId", ngay.getId().toString());
        m.put("ngayThamGia", LocalDate.now().plusDays(10).toString());
        m.put("soKhach", soKhach);
        m.put("phuongThuc", phuongThuc);
        m.put("hoTen", "Nguyễn Văn A");
        m.put("soDienThoai", "0912345678");
        m.put("email", "a@example.com");
        return m;
    }

    private String json(Map<String, Object> m) throws Exception {
        return objectMapper.writeValueAsString(m);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CHUYEN_KHOAN", "VAN_PHONG", "QR_MB"})
    void guiHopLe_4PhuongThucKhongPhaiTheQuocTe_tra201_tongTienServerTuTinh(String phuongThuc) throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        int soKhach = 3;

        var body = baseBody(tour, ngay, soKhach, phuongThuc);
        // Client cố tình gửi kèm field "tongTien" giả — DonHangRequest không có field này
        // nên Jackson bỏ qua, response phải phản ánh giá trị server tự tính.
        body.put("tongTien", 1);
        BigDecimal tongTienDung = tour.getGiaCoBanPerKhach().multiply(BigDecimal.valueOf(soKhach));

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maDon", matchesPattern("DH\\d+")))
                .andExpect(jsonPath("$.trangThai", is("CHO_XAC_NHAN")))
                .andExpect(jsonPath("$.tongTien").value(is(tongTienDung.intValueExact())));
    }

    // ── Vòng 11 (AC-45) — breakdown 3 loại khách ──────────────────────────────────
    @Test
    void breakdown3Loai_tongTien_tinhTheoGiaTungLoai_tourCuChuaNhapGiaTre() throws Exception {
        TourEntity tour = tuyenDo(); // seed: gia_co_ban_per_khach 45000, chưa nhập giá trẻ em/≤2t
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 0, "VAN_PHONG");
        body.remove("soKhach");
        body.put("soNguoiLon", 2);
        body.put("soTreEm", 1);
        body.put("soTreDuoi2", 1);
        // Tour cũ NULL giá trẻ: giá trẻ em = giá người lớn (45000), giá trẻ ≤2t = 0
        // → tổng = 2*45000 + 1*45000 + 1*0 = 135000
        BigDecimal tongDung = tour.getGiaCoBanPerKhach().multiply(BigDecimal.valueOf(3));

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tongTien").value(is(tongDung.intValueExact())))
                .andExpect(jsonPath("$.soNguoiLon", is(2)))
                .andExpect(jsonPath("$.soTreEm", is(1)))
                .andExpect(jsonPath("$.soTreDuoi2", is(1)));
    }

    @Test
    void breakdown_khong_nguoiLon_chi_treEm_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 0, "VAN_PHONG");
        body.remove("soKhach");
        body.put("soNguoiLon", 0);
        body.put("soTreEm", 2);

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void breakdown_nguoiLonCongTreEmVuot20_tra400_treDuoi2KhongTinh() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 0, "VAN_PHONG");
        body.remove("soKhach");
        body.put("soNguoiLon", 15);
        body.put("soTreEm", 6); // 21 > 20 → 400
        body.put("soTreDuoi2", 30); // không tính vào trần

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void breakdown_treDuoi2Lon_khongVuotTran20_tra201() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 0, "VAN_PHONG");
        body.remove("soKhach");
        body.put("soNguoiLon", 18);
        body.put("soTreEm", 2); // 20 = trần, OK
        body.put("soTreDuoi2", 25); // ngoài trần, chỉ cần ≥ 0

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated());
    }

    @Test
    void theQuocTe_hopLeDuLoaiTheVaNoiPhatHanh_tra201() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 2, "THE_QUOC_TE");
        body.put("loaiThe", "VISA_MC_JCB_UNIONPAY");
        body.put("noiPhatHanh", "VIET_NAM");

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maDon", notNullValue()));
    }

    @Test
    void theQuocTe_thieuLoaiThe_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 2, "THE_QUOC_TE");
        body.put("noiPhatHanh", "VIET_NAM");
        // Cố tình không gửi loaiThe

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void theQuocTe_thieuNoiPhatHanh_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 2, "THE_QUOC_TE");
        body.put("loaiThe", "VISA_MC_JCB_UNIONPAY");
        // Cố tình không gửi noiPhatHanh

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soKhachBangKhong_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 0, "VAN_PHONG");

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soKhachAm_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, -1, "VAN_PHONG");

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soKhachVuotQua20_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 21, "VAN_PHONG");

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ngayThamGiaTrongQuaKhu_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 2, "VAN_PHONG");
        body.put("ngayThamGia", LocalDate.now().minusDays(1).toString());

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tourIdKhongTonTai_tra404() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 2, "VAN_PHONG");
        body.put("tourId", UUID.randomUUID().toString());

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isNotFound());
    }

    @Test
    void ngayLichTrinhIdKhongTonTai_tra404() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 2, "VAN_PHONG");
        body.put("ngayLichTrinhId", UUID.randomUUID().toString());

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isNotFound());
    }

    @Test
    void soDienThoaiSaiDinhDang_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 2, "VAN_PHONG");
        body.put("soDienThoai", "abc123");

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emailSaiDinhDang_tra400() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 2, "VAN_PHONG");
        body.put("email", "khong-phai-email");

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());
    }

    // ── Vòng 13 (AC-53, "Tùy chỉnh tour" demo tạm) — điểm kết thúc + giá theo tỷ lệ ────
    @Test
    void diemKetThuc_ruTNganTour_tongTienTinhTheoTyLeSoNgay() throws Exception {
        TourEntity tour = tuyenDo();
        var lichTrinh = tour.getNgayLichTrinh();
        org.assertj.core.api.Assumptions.assumeThat(lichTrinh.size()).isGreaterThanOrEqualTo(2);
        NgayLichTrinhEntity batDau = lichTrinh.get(0);
        NgayLichTrinhEntity ketThuc = lichTrinh.get(1); // 2 ngày đầu, không phải hết tour

        var body = baseBody(tour, batDau, 2, "VAN_PHONG");
        body.put("ngayLichTrinhKetThucId", ketThuc.getId().toString());

        int soNgayThucTe = ketThuc.getThuTuNgay() - batDau.getThuTuNgay() + 1;
        BigDecimal tongDayDu = tour.getGiaCoBanPerKhach().multiply(BigDecimal.valueOf(2));
        BigDecimal tyLe = BigDecimal.valueOf(soNgayThucTe)
                .divide(BigDecimal.valueOf(tour.getSoNgay()), 6, java.math.RoundingMode.HALF_UP);
        BigDecimal tongDung = tongDayDu.multiply(tyLe).setScale(0, java.math.RoundingMode.HALF_UP);

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tongTien").value(is(tongDung.intValueExact())));

        org.assertj.core.api.Assertions.assertThat(tongDung.intValueExact())
                .isLessThan(tongDayDu.intValueExact());
    }

    @Test
    void diemKetThuc_diHetTour_tongTienBangGiaTronGoi() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity batDau = tour.getNgayLichTrinh().get(0);
        NgayLichTrinhEntity ketThucCuoi = tour.getNgayLichTrinh().get(tour.getNgayLichTrinh().size() - 1);

        var body = baseBody(tour, batDau, 2, "VAN_PHONG");
        body.put("ngayLichTrinhKetThucId", ketThucCuoi.getId().toString());
        BigDecimal tongDung = tour.getGiaCoBanPerKhach().multiply(BigDecimal.valueOf(2));

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tongTien").value(is(tongDung.intValueExact())));
    }

    @Test
    void diemKetThuc_khongGui_hanhViCu_diHetTour() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 2, "VAN_PHONG"); // KHÔNG có ngayLichTrinhKetThucId
        BigDecimal tongDung = tour.getGiaCoBanPerKhach().multiply(BigDecimal.valueOf(2));

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tongTien").value(is(tongDung.intValueExact())));
    }

    @Test
    void diemKetThuc_truocDiemThamGia_tra400_khongTaoBanGhi() throws Exception {
        TourEntity tour = tuyenDo();
        var lichTrinh = tour.getNgayLichTrinh();
        org.assertj.core.api.Assumptions.assumeThat(lichTrinh.size()).isGreaterThanOrEqualTo(2);
        NgayLichTrinhEntity batDau = lichTrinh.get(1); // ngày 2
        NgayLichTrinhEntity ketThucLui = lichTrinh.get(0); // ngày 1 — LÙI, không hợp lệ

        var body = baseBody(tour, batDau, 2, "VAN_PHONG");
        body.put("ngayLichTrinhKetThucId", ketThucLui.getId().toString());
        long soDonTruoc = donHangRepository.count();
        long soYeuCauTruoc = yeuCauRepository.count();

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());

        org.assertj.core.api.Assertions.assertThat(donHangRepository.count()).isEqualTo(soDonTruoc);
        org.assertj.core.api.Assertions.assertThat(yeuCauRepository.count()).isEqualTo(soYeuCauTruoc);
    }

    @Test
    void diemKetThuc_thuocTourKhac_tra400_khongTaoBanGhi() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity batDau = tour.getNgayLichTrinh().get(0);

        UUID tourKhacId = tourRepository.findAll().stream()
                .map(TourEntity::getId)
                .filter(id -> !id.equals(tour.getId()))
                .filter(id -> !tourRepository.findById(id).orElseThrow().getNgayLichTrinh().isEmpty())
                .findFirst()
                .orElseThrow();
        NgayLichTrinhEntity ketThucTourKhac = tourRepository.findById(tourKhacId)
                .orElseThrow()
                .getNgayLichTrinh().get(0);

        var body = baseBody(tour, batDau, 2, "VAN_PHONG");
        body.put("ngayLichTrinhKetThucId", ketThucTourKhac.getId().toString());
        long soDonTruoc = donHangRepository.count();
        long soYeuCauTruoc = yeuCauRepository.count();

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isBadRequest());

        org.assertj.core.api.Assertions.assertThat(donHangRepository.count()).isEqualTo(soDonTruoc);
        org.assertj.core.api.Assertions.assertThat(yeuCauRepository.count()).isEqualTo(soYeuCauTruoc);
    }

    @Test
    void diemKetThuc_khongTonTai_tra404_khongTaoBanGhi() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 2, "VAN_PHONG");
        body.put("ngayLichTrinhKetThucId", UUID.randomUUID().toString());
        long soDonTruoc = donHangRepository.count();
        long soYeuCauTruoc = yeuCauRepository.count();

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isNotFound());

        org.assertj.core.api.Assertions.assertThat(donHangRepository.count()).isEqualTo(soDonTruoc);
        org.assertj.core.api.Assertions.assertThat(yeuCauRepository.count()).isEqualTo(soYeuCauTruoc);
    }

    @Test
    void diemKetThuc_trungDiemThamGia_soNgayThucTeMotNgay_giaDungTyLe() throws Exception {
        TourEntity tour = tuyenDo();
        org.assertj.core.api.Assumptions.assumeThat(tour.getSoNgay()).isGreaterThan(1);
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);

        var body = baseBody(tour, ngay, 2, "VAN_PHONG");
        body.put("ngayLichTrinhKetThucId", ngay.getId().toString()); // trùng điểm tham gia → 1 ngày

        BigDecimal tongDayDu = tour.getGiaCoBanPerKhach().multiply(BigDecimal.valueOf(2));
        BigDecimal tyLe = BigDecimal.ONE
                .divide(BigDecimal.valueOf(tour.getSoNgay()), 6, java.math.RoundingMode.HALF_UP);
        BigDecimal tongDung = tongDayDu.multiply(tyLe).setScale(0, java.math.RoundingMode.HALF_UP);

        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tongTien").value(is(tongDung.intValueExact())));

        org.assertj.core.api.Assertions.assertThat(tongDung.intValueExact())
                .isLessThan(tongDayDu.intValueExact());
    }

    @Test
    void guiThanhCong_taoCaYeuCauDatTourTuyChinhLanDonHang_trongCungGiaoDich() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        long soYeuCauTruoc = yeuCauRepository.count();
        long soDonTruoc = donHangRepository.count();

        var body = baseBody(tour, ngay, 2, "VAN_PHONG");
        mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated());

        org.assertj.core.api.Assertions.assertThat(yeuCauRepository.count()).isEqualTo(soYeuCauTruoc + 1);
        org.assertj.core.api.Assertions.assertThat(donHangRepository.count()).isEqualTo(soDonTruoc + 1);
    }

    @Test
    void guiHaiDonLienTiep_maDonKhacNhauVaDuyNhat() throws Exception {
        TourEntity tour = tuyenDo();
        NgayLichTrinhEntity ngay = tour.getNgayLichTrinh().get(0);
        var body = baseBody(tour, ngay, 2, "VAN_PHONG");
        String jsonBody = json(body);

        String res1 = mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String maDon1 = objectMapper.readTree(res1).get("maDon").asText();

        String res2 = mockMvc.perform(post("/api/don-hang")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String maDon2 = objectMapper.readTree(res2).get("maDon").asText();

        org.assertj.core.api.Assertions.assertThat(maDon2).isNotEqualTo(maDon1);
    }
}
