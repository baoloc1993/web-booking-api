package com.example.booking.dattourtuychinh;

import com.example.booking.common.KhachBreakdown;
import com.example.booking.dattourtuychinh.dto.DatTourTuyChinhRequest;
import com.example.booking.dattourtuychinh.dto.DatTourTuyChinhResponse;
import com.example.booking.tour.NgayLichTrinhRepository;
import com.example.booking.tour.TourRepository;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

@Service
@Transactional
public class YeuCauDatTourTuyChinhService {

    // Khách lẻ tự đặt, không phải đại lý — chặn số khách phi thực tế ở CẢ backend.
    // Vòng 11: ràng buộc 3 loại khách dồn vào KhachBreakdown (dùng chung với DonHangService).
    private static final int NGUONG_TRUNG_GIAY = 10;

    private final YeuCauDatTourTuyChinhRepository repository;
    private final TourRepository tourRepository;
    private final NgayLichTrinhRepository ngayLichTrinhRepository;
    private final EntityManager em;

    public YeuCauDatTourTuyChinhService(
            YeuCauDatTourTuyChinhRepository repository,
            TourRepository tourRepository,
            NgayLichTrinhRepository ngayLichTrinhRepository,
            EntityManager em) {
        this.repository = repository;
        this.tourRepository = tourRepository;
        this.ngayLichTrinhRepository = ngayLichTrinhRepository;
        this.em = em;
    }

    public DatTourTuyChinhResponse guiYeuCau(DatTourTuyChinhRequest req) {
        if (req.tourId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng chọn tour");
        }
        if (req.ngayLichTrinhId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng chọn điểm tham gia");
        }
        var khach = KhachBreakdown.tu(req.soNguoiLon(), req.soTreEm(), req.soTreDuoi2(), req.soKhach());
        if (req.ngayKhoiHanh() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng chọn ngày khởi hành");
        }
        if (req.ngayKhoiHanh().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày tham gia không được ở trong quá khứ");
        }

        var tour = tourRepository.findById(req.tourId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tour"));
        var ngayLichTrinh = ngayLichTrinhRepository.findById(req.ngayLichTrinhId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy điểm tham gia"));

        if (!ngayLichTrinh.getTour().getId().equals(tour.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Điểm tham gia không thuộc tour này");
        }

        // Vòng 13 (AC-53, "Tùy chỉnh tour") — điểm kết thúc tuỳ chọn, null = đi hết tour.
        var ngayKetThuc = req.ngayLichTrinhKetThucId() == null ? null
                : ngayLichTrinhRepository.findById(req.ngayLichTrinhKetThucId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy điểm kết thúc"));
        int soNgayThucTe = KhachBreakdown.soNgayThucTe(ngayLichTrinh, ngayKetThuc, tour.getSoNgay());

        // Chống gửi hai lần ở tầng server — dogfood (vai rushed + breaker) đã chứng minh khoá
        // nút riêng ở frontend không đủ khi nhiều sự kiện click dồn vào cùng một tick trước khi
        // UI kịp re-render. Coi hai yêu cầu giống hệt nhau (cùng tour/điểm tham gia/ngày/số khách)
        // trong vòng NGUONG_TRUNG_GIAY là một cú bấm trùng, trả lại đúng bản ghi đã tạo thay vì
        // tạo bản ghi mới — không cần đăng nhập/idempotency-key vì so khớp trực tiếp trên nội dung.
        //
        // Khoá advisory theo đúng khoá nội dung TRƯỚC khi đọc — bug-hunter pha P phát hiện
        // check-rồi-ghi không atomic (hai request thật sự đồng thời cùng đọc "chưa có" trước
        // khi bên nào commit). Khoá này giữ tới hết transaction, buộc request thứ hai đợi
        // request thứ nhất commit xong rồi mới đọc lại — đóng race, không chỉ đóng ca tuần tự.
        long khoaNoiDung = Objects.hash(tour.getId(), ngayLichTrinh.getId(), req.ngayLichTrinhKetThucId(),
                req.ngayKhoiHanh(), khach.soNguoiLon(), khach.soTreEm(), khach.soTreDuoi2());
        em.createNativeQuery("SELECT pg_advisory_xact_lock(:khoa)")
                .setParameter("khoa", khoaNoiDung)
                .getSingleResult();

        var existing = repository.findFirstByTourIdAndNgayLichTrinhIdAndNgayKhoiHanhAndSoKhachAndTaoLucAfter(
                tour.getId(), ngayLichTrinh.getId(), req.ngayKhoiHanh(), khach.tong(),
                LocalDateTime.now().minusSeconds(NGUONG_TRUNG_GIAY));
        if (existing.isPresent()) {
            var e = existing.get();
            var eKetThucId = e.getNgayKetThuc() != null ? e.getNgayKetThuc().getId() : null;
            var eSoNgay = KhachBreakdown.soNgayThucTe(e.getNgayLichTrinh(), e.getNgayKetThuc(), tour.getSoNgay());
            return new DatTourTuyChinhResponse(e.getId(), tour.getId(), ngayLichTrinh.getId(), eKetThucId, eSoNgay,
                    e.getNgayKhoiHanh(), e.getSoKhach(), e.getSoNguoiLon(), e.getSoTreEm(), e.getSoTreDuoi2(),
                    e.getTongGia());
        }

        BigDecimal tongGia = khach.tongGia(tour, soNgayThucTe);

        var entity = new YeuCauDatTourTuyChinhEntity();
        entity.setTour(tour);
        entity.setNgayLichTrinh(ngayLichTrinh);
        entity.setNgayKetThuc(ngayKetThuc);
        entity.setNgayKhoiHanh(req.ngayKhoiHanh());
        entity.setSoKhach(khach.tong());
        entity.setSoNguoiLon(khach.soNguoiLon());
        entity.setSoTreEm(khach.soTreEm());
        entity.setSoTreDuoi2(khach.soTreDuoi2());
        entity.setTongGia(tongGia);
        entity.setTaoLuc(LocalDateTime.now());

        repository.save(entity);

        return new DatTourTuyChinhResponse(
                entity.getId(), tour.getId(), ngayLichTrinh.getId(),
                req.ngayLichTrinhKetThucId(), soNgayThucTe,
                entity.getNgayKhoiHanh(), entity.getSoKhach(), entity.getSoNguoiLon(), entity.getSoTreEm(),
                entity.getSoTreDuoi2(), entity.getTongGia());
    }
}
