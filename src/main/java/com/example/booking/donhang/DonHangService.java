package com.example.booking.donhang;

import com.example.booking.common.KhachBreakdown;
import com.example.booking.dattourtuychinh.YeuCauDatTourTuyChinhEntity;
import com.example.booking.dattourtuychinh.YeuCauDatTourTuyChinhRepository;
import com.example.booking.donhang.dto.DonHangRequest;
import com.example.booking.donhang.dto.DonHangResponse;
import com.example.booking.tour.NgayLichTrinhRepository;
import com.example.booking.tour.TourRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// Vòng 6 — thanh toán khi đặt tour (context/PRD.md AC-27, ARCHITECTURE.md §7 bước 21-24).
// MỘT lượt gọi duy nhất tạo cả YeuCauDatTourTuyChinh lẫn DonHang trong cùng transaction —
// không tạo yêu cầu sớm hơn lúc khách mới bấm "Thanh toán" (tránh bản ghi mồ côi nếu
// khách rời trang giữa chừng, DECISIONS.md 2026-08-27).
//
// KHÔNG dùng advisory lock chống double-submit như YeuCauDatTourTuyChinhService — hai lần
// "Xác nhận thanh toán" liên tiếp tạo hai đơn hợp lệ riêng (mã đơn khác nhau), không phải
// lỗi dữ liệu như double-submit yêu cầu đặt tour cũ. Chỉ khoá nút ở frontend là đủ cho
// vòng này (STATE.md §Challenge log 2026-08-27, có thể sửa lại nếu dogfood bắt lỗi thật).
@Service
@Transactional
public class DonHangService {

    private final DonHangRepository donHangRepository;
    private final YeuCauDatTourTuyChinhRepository yeuCauRepository;
    private final TourRepository tourRepository;
    private final NgayLichTrinhRepository ngayLichTrinhRepository;

    public DonHangService(
            DonHangRepository donHangRepository,
            YeuCauDatTourTuyChinhRepository yeuCauRepository,
            TourRepository tourRepository,
            NgayLichTrinhRepository ngayLichTrinhRepository) {
        this.donHangRepository = donHangRepository;
        this.yeuCauRepository = yeuCauRepository;
        this.tourRepository = tourRepository;
        this.ngayLichTrinhRepository = ngayLichTrinhRepository;
    }

    public DonHangResponse taoDon(DonHangRequest req) {
        var khach = KhachBreakdown.tu(req.soNguoiLon(), req.soTreEm(), req.soTreDuoi2(), req.soKhach());
        if (req.ngayThamGia().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày tham gia không được ở trong quá khứ");
        }
        if ("THE_QUOC_TE".equals(req.phuongThuc()) && (req.loaiThe() == null || req.noiPhatHanh() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng chọn loại thẻ và nơi phát hành");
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
        BigDecimal tongGia = khach.tongGia(tour, soNgayThucTe);

        var yeuCau = new YeuCauDatTourTuyChinhEntity();
        yeuCau.setTour(tour);
        yeuCau.setNgayLichTrinh(ngayLichTrinh);
        yeuCau.setNgayKetThuc(ngayKetThuc);
        yeuCau.setNgayKhoiHanh(req.ngayThamGia());
        yeuCau.setSoKhach(khach.tong());
        yeuCau.setSoNguoiLon(khach.soNguoiLon());
        yeuCau.setSoTreEm(khach.soTreEm());
        yeuCau.setSoTreDuoi2(khach.soTreDuoi2());
        yeuCau.setTongGia(tongGia);
        yeuCau.setTaoLuc(LocalDateTime.now());
        yeuCauRepository.save(yeuCau);

        // phi = 0 cho mọi đơn ở vòng này — mockup có số minh hoạ nhưng không có công thức
        // thật (PRD.md §7 "Vòng 6 — chốt thêm"). Cột phi vẫn tồn tại để vòng sau điền công
        // thức thật mà không phải đổi schema.
        BigDecimal phi = BigDecimal.ZERO;
        BigDecimal tongTien = tongGia.add(phi);

        var donHang = new DonHangEntity();
        donHang.setMaDon("DH" + donHangRepository.maDonKeTiep());
        donHang.setYeuCauDatTourTuyChinh(yeuCau);
        donHang.setPhuongThuc(req.phuongThuc());
        donHang.setLoaiThe(req.loaiThe());
        donHang.setNoiPhatHanh(req.noiPhatHanh());
        donHang.setPhi(phi);
        donHang.setTongTien(tongTien);
        donHang.setHoTen(req.hoTen());
        donHang.setSoDienThoai(req.soDienThoai());
        donHang.setEmail(req.email());
        donHang.setTrangThai("CHO_XAC_NHAN");
        donHang.setTaoLuc(LocalDateTime.now());
        donHangRepository.save(donHang);

        return new DonHangResponse(donHang.getMaDon(), donHang.getTongTien(), donHang.getTrangThai(),
                khach.soNguoiLon(), khach.soTreEm(), khach.soTreDuoi2());
    }
}
