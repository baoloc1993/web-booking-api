package com.example.booking.v2;

import com.example.booking.common.KhachBreakdown;
import com.example.booking.dattourtuychinh.YeuCauDatTourTuyChinhEntity;
import com.example.booking.dattourtuychinh.YeuCauDatTourTuyChinhRepository;
import com.example.booking.donhang.DonHangEntity;
import com.example.booking.donhang.DonHangRepository;
import com.example.booking.donhang.dto.DonHangRequest;
import com.example.booking.donhang.dto.DonHangResponse;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

// Vòng 23 (AC-105) — đặt tour trên Tour v2. Đơn ghi vào CHÍNH bảng yeu_cau_dat_tour_tuy_chinh + don_hang (V25) để
// admin v1 "Đơn hàng" vẫn thấy. Công thức giá y hệt v1 (KhachBreakdown): Σ(giá loại × số) × soNgayThucTe / soNgay,
// giá = bảng giá của tour — không cộng add-on/phòng đơn/khuyến mại (DECISIONS.md vòng 23).
@Service
@Transactional
class PublicDonHangV2Service {

    // Cú bấm trùng (double-click, gửi lại khi mạng chập chờn): cùng tour + ngày + email trong cửa sổ này → trả lại đơn đã tạo
    private static final int NGUONG_TRUNG_GIAY = 5;
    private static final java.time.ZoneId VN = java.time.ZoneId.of("Asia/Ho_Chi_Minh");

    private final TourV2Repository tourRepo;
    private final YeuCauDatTourTuyChinhRepository yeuCauRepo;
    private final DonHangRepository donHangRepo;
    private final EntityManager em;
    private final BookingService bookingService;

    PublicDonHangV2Service(TourV2Repository tourRepo, YeuCauDatTourTuyChinhRepository yeuCauRepo,
                           DonHangRepository donHangRepo, EntityManager em, BookingService bookingService) {
        this.bookingService = bookingService;
        this.tourRepo = tourRepo;
        this.yeuCauRepo = yeuCauRepo;
        this.donHangRepo = donHangRepo;
        this.em = em;
    }

    DonHangResponse taoDon(DonHangRequest req) {
        var khach = KhachBreakdown.tu(req.soNguoiLon(), req.soTreEm(), req.soTreDuoi2(), req.soKhach());
        // "Hôm nay" theo giờ Việt Nam (server chạy UTC — 0h–7h sáng VN vẫn còn là hôm qua); không nhận ngày quá 2 năm tới
        var homNay = LocalDate.now(VN);
        if (req.ngayThamGia().isBefore(homNay)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày tham gia không được ở trong quá khứ");
        }
        if (req.ngayThamGia().isAfter(homNay.plusYears(2))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chỉ nhận đặt tour trong vòng 2 năm tới");
        }
        // Ký tự điều khiển (NUL làm Postgres nổ 500) và họ tên toàn ký tự vô hình — dogfood breaker vòng 23
        if (!chuHopLe(req.hoTen()) || !chuHopLe(req.email())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Họ tên hoặc email chứa ký tự không hợp lệ");
        }
        if ("THE_QUOC_TE".equals(req.phuongThuc()) && (req.loaiThe() == null || req.noiPhatHanh() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng chọn loại thẻ và nơi phát hành");
        }

        var tour = tourRepo.findById(req.tourId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tour"));
        if (!PublicTourV2Service.XUAT_BAN.equals(tour.trangThai)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tour không còn mở bán");
        }
        var b = tour.bangGia;
        var ngays = PublicTourV2Service.nhomNgay(tour);
        if (b == null || ngays.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tour chưa có lịch trình, chưa đặt được");
        }

        // id "ngày" = id chặng đầu nhóm; CMS lưu lại tour thì id chặng đổi → khách đang giữ trang cũ phải tải lại
        var dau = ngays.stream().filter(n -> n.id().equals(req.ngayLichTrinhId())).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Lịch trình tour vừa được cập nhật, vui lòng tải lại trang rồi chọn lại điểm tham gia"));
        PublicTourV2Service.Ngay cuoi = null;
        if (req.ngayLichTrinhKetThucId() != null) {
            cuoi = ngays.stream().filter(n -> n.id().equals(req.ngayLichTrinhKetThucId())).findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Lịch trình tour vừa được cập nhật, vui lòng tải lại trang rồi chọn lại điểm kết thúc"));
            if (cuoi.thuTu() < dau.thuTu()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Điểm kết thúc phải cùng ngày hoặc sau điểm tham gia");
            }
        }

        // Như v1: không chọn điểm kết thúc = đi hết tour (giá trọn gói); soNgay null → coi = số nhóm ngày
        int soNgay = tour.soNgay != null ? tour.soNgay : ngays.size();
        int soNgayThucTe = cuoi == null ? soNgay : cuoi.thuTu() - dau.thuTu() + 1;
        BigDecimal tongGia = tongGia(khach, b, soNgay, soNgayThucTe);
        var cuoiId = cuoi == null ? null : cuoi.id();

        em.createNativeQuery("SELECT pg_advisory_xact_lock(:khoa)")
                .setParameter("khoa", (long) Objects.hash("v2-don-hang", tour.id, req.ngayThamGia(), req.email().trim().toLowerCase()))
                .getSingleResult();
        // Chỉ coi là bấm trùng khi NỘI DUNG giống hệt (số khách, điểm tham gia/kết thúc, phương thức) — khác nội dung là
        // một yêu cầu khác, không được trả lặng lẽ đơn cũ (dogfood rushed vòng 23: tab 3 người lớn nhận đơn 1 người lớn)
        var trung = em.createQuery("select d from DonHangEntity d join d.yeuCauDatTourTuyChinh y where y.tourV2Id = :tour "
                        + "and y.ngayKhoiHanh = :ngay and lower(d.email) = :email and d.taoLuc > :sau order by d.taoLuc desc", DonHangEntity.class)
                .setParameter("tour", tour.id).setParameter("ngay", req.ngayThamGia())
                .setParameter("email", req.email().trim().toLowerCase())
                .setParameter("sau", LocalDateTime.now().minusSeconds(NGUONG_TRUNG_GIAY))
                .getResultList().stream()
                .filter(d -> {
                    var y = d.getYeuCauDatTourTuyChinh();
                    return y.getSoNguoiLon() == khach.soNguoiLon() && y.getSoTreEm() == khach.soTreEm()
                            && y.getSoTreDuoi2() == khach.soTreDuoi2() && Objects.equals(y.getTourChangDauId(), dau.id())
                            && Objects.equals(y.getTourChangCuoiId(), cuoiId) && Objects.equals(d.getPhuongThuc(), req.phuongThuc());
                }).findFirst();
        if (trung.isPresent()) return res(trung.get());

        var yeuCau = new YeuCauDatTourTuyChinhEntity();
        yeuCau.setTourV2Id(tour.id);
        yeuCau.setTourChangDauId(dau.id());
        yeuCau.setTourChangCuoiId(cuoi == null ? null : cuoi.id());
        yeuCau.setSoNgayThucTe(soNgayThucTe);
        yeuCau.setNgayKhoiHanh(req.ngayThamGia());
        yeuCau.setSoKhach(khach.tong());
        yeuCau.setSoNguoiLon(khach.soNguoiLon());
        yeuCau.setSoTreEm(khach.soTreEm());
        yeuCau.setSoTreDuoi2(khach.soTreDuoi2());
        yeuCau.setTongGia(tongGia);
        yeuCau.setTaoLuc(LocalDateTime.now());
        yeuCauRepo.save(yeuCau);

        var donHang = new DonHangEntity();
        donHang.setMaDon("DH" + donHangRepo.maDonKeTiep());
        donHang.setYeuCauDatTourTuyChinh(yeuCau);
        donHang.setPhuongThuc(req.phuongThuc());
        donHang.setLoaiThe(req.loaiThe());
        donHang.setNoiPhatHanh(req.noiPhatHanh());
        donHang.setPhi(BigDecimal.ZERO);   // như v1: chưa có công thức phí
        donHang.setTongTien(tongGia);
        donHang.setHoTen(req.hoTen());
        donHang.setSoDienThoai(req.soDienThoai());
        donHang.setEmail(req.email());
        donHang.setTrangThai("CHO_XAC_NHAN");
        donHang.setTaoLuc(LocalDateTime.now());
        donHangRepo.save(donHang);
        // Vòng 24 (AC-114): đơn web hiện chung ở Booking của CMS v2 — cùng transaction, lỗi thì cả đơn rollback
        bookingService.taoTuDonWeb(donHang, tour, req.ngayThamGia(), khach.soNguoiLon(), khach.soTreEm(), khach.soTreDuoi2());
        return res(donHang);
    }

    private static boolean chuHopLe(String s) {
        if (s == null || s.chars().anyMatch(c -> Character.isISOControl(c))) return false;
        return !s.replaceAll("[\\s\\p{Cf}\\u00A0\\u2800\\u3164]", "").isEmpty();
    }

    static BigDecimal tongGia(KhachBreakdown k, BangGia b, int soNgay, int soNgayThucTe) {
        var tron = BigDecimal.valueOf(b.giaNl).multiply(BigDecimal.valueOf(k.soNguoiLon()))
                .add(BigDecimal.valueOf(b.giaTe).multiply(BigDecimal.valueOf(k.soTreEm())))
                .add(BigDecimal.valueOf(b.giaEb).multiply(BigDecimal.valueOf(k.soTreDuoi2())));
        if (soNgayThucTe >= soNgay) return tron;
        var tyLe = BigDecimal.valueOf(soNgayThucTe).divide(BigDecimal.valueOf(soNgay), 6, RoundingMode.HALF_UP);
        return tron.multiply(tyLe).setScale(0, RoundingMode.HALF_UP);
    }

    private static DonHangResponse res(DonHangEntity d) {
        var y = d.getYeuCauDatTourTuyChinh();
        return new DonHangResponse(d.getMaDon(), d.getTongTien(), d.getTrangThai(), y.getSoNguoiLon(), y.getSoTreEm(), y.getSoTreDuoi2());
    }
}
