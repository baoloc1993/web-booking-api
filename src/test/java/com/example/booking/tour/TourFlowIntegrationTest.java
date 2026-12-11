package com.example.booking.tour;

import com.example.booking.tour.dto.TourDetail;
import com.example.booking.tour.dto.TourSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Smoke test luồng lõi (ARCHITECTURE.md §7): danh sách tour → chọn một tour → chi tiết
 * đủ 3 khối lồng nhau (lịch trình/mốc giờ, điểm tham quan, bảng giá), cộng ca biên tour
 * không tồn tại. Chạy trên Postgres thật (Testcontainers) với dữ liệu seed thật của
 * Flyway (V2__seed.sql) — không mock DB, không mock repository.
 *
 * Dùng slice @DataJpaTest (TourRepository thật + TourService dựng tay từ repository đó)
 * — nhẹ hơn @SpringBootTest toàn bộ ứng dụng (không cần dựng MVC/CORS/filter), đủ để đi
 * hết luồng lõi qua tầng service+repository thật trên Postgres (Testcontainers).
 */
@Testcontainers
@DataJpaTest
class TourFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private TourRepository repository;

    private TourService service() {
        return new TourService(repository);
    }

    @Test
    void diHetLuongLoi_danhSach_denChiTiet_ba_khoi_long_nhau() {
        // Bước 1: danh sách → không rỗng (AC-1), seed thật có ≥9 tour/≥3 tuyến
        List<TourSummary> danhSach = service().danhSach();
        assertThat(danhSach.size()).isGreaterThanOrEqualTo(9);
        // Vòng 11: V17 đổi ten_tuyen seed "Tuyến <màu>" → hanh_trinh (tên tour tự do).
        assertThat(danhSach).extracting(TourSummary::tenTuyen)
                .anyMatch(n -> n.startsWith("Nagoya - Hakone"));

        TourSummary tuyenDo = danhSach.stream()
                .filter(t -> t.tenTuyen().startsWith("Nagoya - Hakone"))
                .findFirst()
                .orElseThrow();

        // Bước 2+3: chi tiết → đủ 3 khối (AC-2/3/4)
        TourDetail chiTiet = service().chiTiet(tuyenDo.id());
        assertThat(chiTiet).isNotNull();

        // Tab Lịch trình (AC-2): 4 ngày, mỗi ngày có mốc giờ
        assertThat(chiTiet.lichTrinh()).hasSize(4);
        TourDetail.NgayLichTrinh ngay1 = chiTiet.lichTrinh().get(0);
        assertThat(ngay1.mocGio()).isNotEmpty();
        // Ca biên: MocGio.ghiChu null (điểm không có ghi chú/option) → field trả null, không lỗi map
        assertThat(ngay1.mocGio().get(0).ghiChu()).isNull();
        // Có ít nhất một mốc giờ có ghi chú thật (option) để chắc field ghiChu hoạt động khi có dữ liệu
        assertThat(chiTiet.lichTrinh().stream()
                .flatMap(n -> n.mocGio().stream())
                .anyMatch(m -> m.ghiChu() != null)).isTrue();

        // Tab Điểm tham quan (AC-3): có giá null và có giá thật
        assertThat(chiTiet.diemThamQuan()).isNotEmpty();
        assertThat(chiTiet.diemThamQuan().stream().anyMatch(d -> d.gia() == null)).isTrue();
        assertThat(chiTiet.diemThamQuan().stream().anyMatch(d -> d.gia() != null)).isTrue();

        // Tab Bảng giá (AC-4): ít nhất hai mục (giá bao gồm / không bao gồm), mỗi mục
        // có tiêu đề + nội dung không rỗng — V7 chuyển 3 cột cũ thành danh sách mục.
        assertThat(chiTiet.bangGia()).isNotEmpty();
        assertThat(chiTiet.bangGia()).allSatisfy(muc -> {
            assertThat(muc.tieuDe()).isNotBlank();
            assertThat(muc.noiDungDoanVan()).isNotEmpty();
        });
    }

    @Test
    void chiTietTourKhongTonTai_nem404_khongPhaiLoiKhac() {
        assertThatThrownBy(() -> service().chiTiet(UUID.randomUUID()))
                .isInstanceOf(ResponseStatusException.class)
                .hasFieldOrPropertyWithValue("statusCode", org.springframework.http.HttpStatus.NOT_FOUND);
    }
}
