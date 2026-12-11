package com.example.booking.admin;

import com.example.booking.admin.dto.AdminDonHangDetail;
import com.example.booking.common.KhachBreakdown;
import com.example.booking.donhang.DonHangEntity;
import com.example.booking.donhang.DonHangRepository;
import com.example.booking.v2.TourV2TraCuu;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

// Vòng 6 — admin xem/đổi trạng thái đơn hàng (context/PRD.md AC-28/AC-29). Đọc/ghi qua
// DonHangRepository của package donhang/, không tạo repository trùng lặp cho cùng entity
// (ARCHITECTURE.md §8, cùng nguyên tắc SlideBannerService dùng HeroSlideRepository).
@Service
@Transactional
public class AdminDonHangService {

    private final DonHangRepository repository;
    private final TourV2TraCuu tourV2;

    public AdminDonHangService(DonHangRepository repository, TourV2TraCuu tourV2) {
        this.repository = repository;
        this.tourV2 = tourV2;
    }

    @Transactional(readOnly = true)
    public List<AdminDonHangDetail> danhSach() {
        return repository.findAllByOrderByTaoLucDesc().stream().map(this::toDetail).toList();
    }

    // Không ràng buộc thứ tự chuyển trạng thái — cho phép đổi tự do giữa 3 giá trị (kể cả
    // lùi lại), quy mô nội bộ không cần state machine chặt (ARCHITECTURE.md §6 ca biên
    // "Nhân viên đổi trạng thái đơn hàng"). Không đụng YeuCauDatTourTuyChinh liên quan.
    public AdminDonHangDetail doiTrangThai(UUID id, String trangThaiMoi) {
        var donHang = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));
        donHang.setTrangThai(trangThaiMoi);
        return toDetail(repository.save(donHang));
    }

    private AdminDonHangDetail toDetail(DonHangEntity d) {
        var yeuCau = d.getYeuCauDatTourTuyChinh();
        // Vòng 23 (AC-105, V25): đơn đặt trên Tour v2 — tour_id null, tên đọc từ v2_tour, số ngày đã chụp lúc đặt
        if (yeuCau.getTourV2Id() != null) {
            return new AdminDonHangDetail(d.getId(), d.getMaDon(), tourV2.tenTour(yeuCau.getTourV2Id()), d.getHoTen(),
                    d.getSoDienThoai(), d.getEmail(), d.getPhuongThuc(), d.getTongTien(), d.getTrangThai(), d.getTaoLuc(),
                    yeuCau.getSoNguoiLon(), yeuCau.getSoTreEm(), yeuCau.getSoTreDuoi2(),
                    yeuCau.getTourChangCuoiId() == null ? null : yeuCau.getSoNgayThucTe());
        }
        var tour = yeuCau.getTour();
        // Vòng 11 (AC-42): ten_tuyen đổi nghĩa = "tên tour" — hiện thẳng, bỏ nối
        // " — hanh_trinh.split()" (tenTuyen == hanhTrinh sau vòng 11, nối ra chuỗi thừa).
        int soNgayThucTe = KhachBreakdown.soNgayThucTe(yeuCau.getNgayLichTrinh(), yeuCau.getNgayKetThuc(), tour.getSoNgay());
        Integer soNgayHienThi = soNgayThucTe == tour.getSoNgay() ? null : soNgayThucTe;
        return new AdminDonHangDetail(d.getId(), d.getMaDon(), tour.getTenTuyen(), d.getHoTen(), d.getSoDienThoai(),
                d.getEmail(), d.getPhuongThuc(), d.getTongTien(), d.getTrangThai(), d.getTaoLuc(),
                yeuCau.getSoNguoiLon(), yeuCau.getSoTreEm(), yeuCau.getSoTreDuoi2(), soNgayHienThi);
    }
}
