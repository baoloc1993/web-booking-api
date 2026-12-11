package com.example.booking.admin;

import com.example.booking.admin.dto.AdminTourDetail;
import com.example.booking.admin.dto.AdminTourRequest;
import com.example.booking.dattourtuychinh.YeuCauDatTourTuyChinhRepository;
import com.example.booking.tour.*;
import com.example.booking.tour.dto.TourSummary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class AdminTourService {

    private final TourRepository tourRepository;
    private final YeuCauDatTourTuyChinhRepository yeuCauRepository;

    public AdminTourService(TourRepository tourRepository, YeuCauDatTourTuyChinhRepository yeuCauRepository) {
        this.tourRepository = tourRepository;
        this.yeuCauRepository = yeuCauRepository;
    }

    @Transactional(readOnly = true)
    public List<TourSummary> danhSach() {
        return tourRepository.findAll().stream()
                .map(t -> new TourSummary(t.getId(), t.getTenTuyen(), t.getHanhTrinh(), t.getSoNgay(), t.getSoDem(),
                        t.getDiemKhoiHanh(), t.getTanSuatKhoiHanh(), t.getNgonNguHdv(), t.getAnhUrl(),
                        t.getBannerUrl(), t.getYoutubeUrl()))
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminTourDetail chiTiet(UUID id) {
        return toDetail(timTour(id));
    }

    public AdminTourDetail themMoi(AdminTourRequest req) {
        var tour = new TourEntity();
        apply(tour, req, Map.of());
        return toDetail(tourRepository.save(tour));
    }

    public AdminTourDetail capNhat(UUID id, AdminTourRequest req) {
        var tour = timTour(id);
        // Match ngày lịch trình cũ theo thuTuNgay để giữ nguyên id — xoá/tạo lại toàn bộ
        // sẽ đổi id mọi NgayLichTrinh và làm vỡ FK của YeuCauDatTourTuyChinh đang trỏ vào
        // (DECISIONS.md 2026-08-21, STATE.md §Challenge log pha I).
        var ngayCuTheoThu = tour.getNgayLichTrinh().stream()
                .collect(Collectors.toMap(NgayLichTrinhEntity::getThuTuNgay, n -> n));
        apply(tour, req, ngayCuTheoThu);
        return toDetail(tourRepository.save(tour));
    }

    public void xoa(UUID id) {
        var tour = timTour(id);
        long soYeuCau = yeuCauRepository.countByTourId(id);
        if (soYeuCau > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xoá: tour đang có " + soYeuCau + " yêu cầu đặt tour tùy chỉnh đã gửi");
        }
        tourRepository.delete(tour);
    }

    // ---- helpers ----

    private TourEntity timTour(UUID id) {
        return tourRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tour"));
    }

    private void apply(TourEntity tour, AdminTourRequest req, Map<Integer, NgayLichTrinhEntity> ngayCuTheoThu) {
        tour.setTenTuyen(req.tenTuyen());
        tour.setHanhTrinh(req.hanhTrinh());
        tour.setSoNgay(req.soNgay());
        tour.setSoDem(req.soDem());
        tour.setDiemKhoiHanh(req.diemKhoiHanh());
        tour.setDiemThamGia(req.diemThamGia());
        tour.setTanSuatKhoiHanh(req.tanSuatKhoiHanh());
        tour.setNgonNguHdv(req.ngonNguHdv());
        tour.setGiaCoBanPerKhach(req.giaCoBanPerKhach());
        tour.setGiaTreEm(req.giaTreEm());
        tour.setGiaTreDuoi2(req.giaTreDuoi2());
        tour.setAnhUrl(req.anhUrl());
        tour.setBannerUrl(req.bannerUrl());
        tour.setAnhHanhTrinhUrl(req.anhHanhTrinhUrl());
        tour.setYoutubeUrl(req.youtubeUrl());

        // Ngày lịch trình bị bỏ khỏi payload mà đang có yêu cầu tham chiếu → chặn lưu,
        // không âm thầm xoá mất dữ liệu yêu cầu khách đã gửi.
        var thuMoi = (req.lichTrinh() == null ? List.<AdminTourRequest.NgayLichTrinh>of() : req.lichTrinh())
                .stream().map(AdminTourRequest.NgayLichTrinh::thuTuNgay).collect(Collectors.toSet());
        for (var cu : ngayCuTheoThu.values()) {
            if (!thuMoi.contains(cu.getThuTuNgay()) && yeuCauRepository.countByNgayLichTrinhId(cu.getId()) > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Không thể lưu: chặng \"" + cu.getTieuDe() + "\" đang có yêu cầu đặt tour tùy chỉnh tham chiếu, không thể xoá");
            }
        }

        tour.getNgayLichTrinh().clear();
        if (req.lichTrinh() != null) {
            for (var n : req.lichTrinh()) {
                var ngay = ngayCuTheoThu.get(n.thuTuNgay());
                if (ngay == null) {
                    ngay = new NgayLichTrinhEntity();
                    ngay.setTour(tour);
                }
                ngay.setThuTuNgay(n.thuTuNgay());
                ngay.setTieuDe(n.tieuDe());
                ngay.setAnhUrl(n.anhUrl());
                ngay.getMocGio().clear();
                if (n.mocGio() != null) {
                    int i = 0;
                    for (var m : n.mocGio()) {
                        var moc = new MocGioEntity();
                        moc.setNgayLichTrinh(ngay);
                        moc.setThuTuMoc(++i);
                        moc.setGio(m.gio());
                        moc.setHoatDong(m.hoatDong());
                        moc.setGhiChu(m.ghiChu());
                        ngay.getMocGio().add(moc);
                    }
                }
                tour.getNgayLichTrinh().add(ngay);
            }
        }

        tour.getDiemThamQuan().clear();
        if (req.diemThamQuan() != null) {
            for (var d : req.diemThamQuan()) {
                var diem = new DiemThamQuanEntity();
                diem.setTour(tour);
                diem.setTen(d.ten());
                diem.setMoTa(d.moTa());
                diem.setGia(d.gia());
                diem.setAnhUrl(d.anhUrl());
                tour.getDiemThamQuan().add(diem);
            }
        }

        tour.getDiemDung().clear();
        if (req.diemDung() != null) {
            int i = 0;
            for (var d : req.diemDung()) {
                var diem = new DiemDungEntity();
                diem.setTour(tour);
                diem.setThuTu(++i);
                diem.setTen(d.ten());
                diem.setMaQuocGia(d.maQuocGia());
                tour.getDiemDung().add(diem);
            }
        }

        tour.getBangGiaMuc().clear();
        if (req.bangGia() != null) {
            int i = 0;
            for (var m : req.bangGia()) {
                var muc = new BangGiaMucEntity();
                muc.setTour(tour);
                muc.setThuTu(++i);
                muc.setTieuDe(m.tieuDe());
                muc.setNoiDungTieuDe(m.noiDungTieuDe());
                muc.setNoiDungDoanVan(String.join("\n", m.noiDungDoanVan()));
                tour.getBangGiaMuc().add(muc);
            }
        }
    }

    private AdminTourDetail toDetail(TourEntity tour) {
        var lichTrinh = tour.getNgayLichTrinh().stream()
                .map(n -> new AdminTourDetail.NgayLichTrinh(n.getThuTuNgay(), n.getTieuDe(), n.getAnhUrl(),
                        n.getMocGio().stream()
                                .map(m -> new AdminTourDetail.MocGio(m.getThuTuMoc(), m.getGio(), m.getHoatDong(), m.getGhiChu()))
                                .toList()))
                .toList();
        var diemThamQuan = tour.getDiemThamQuan().stream()
                .map(d -> new AdminTourDetail.DiemThamQuan(d.getTen(), d.getMoTa(), d.getGia(), d.getAnhUrl()))
                .toList();
        var diemDung = tour.getDiemDung().stream()
                .map(d -> new AdminTourDetail.DiemDung(d.getTen(), d.getMaQuocGia()))
                .toList();
        var bangGia = tour.getBangGiaMuc().stream()
                .map(m -> new AdminTourDetail.MucBangGia(m.getTieuDe(), m.getNoiDungTieuDe(),
                        List.of(m.getNoiDungDoanVan().split("\n"))))
                .toList();
        return new AdminTourDetail(tour.getId(), tour.getTenTuyen(), tour.getHanhTrinh(), tour.getSoNgay(), tour.getSoDem(),
                tour.getDiemKhoiHanh(), tour.getDiemThamGia(), tour.getTanSuatKhoiHanh(), tour.getNgonNguHdv(),
                tour.getGiaCoBanPerKhach(), tour.getGiaTreEm(), tour.getGiaTreDuoi2(),
                tour.getAnhUrl(), tour.getBannerUrl(), tour.getAnhHanhTrinhUrl(), tour.getYoutubeUrl(),
                lichTrinh, diemThamQuan, diemDung, bangGia);
    }
}
