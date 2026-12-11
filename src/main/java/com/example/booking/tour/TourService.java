package com.example.booking.tour;

import com.example.booking.tour.dto.TourDetail;
import com.example.booking.tour.dto.TourSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TourService {

    private final TourRepository repository;

    public TourService(TourRepository repository) {
        this.repository = repository;
    }

    public List<TourSummary> danhSach() {
        return repository.findAll().stream()
                .map(t -> new TourSummary(
                        t.getId(), t.getTenTuyen(), t.getHanhTrinh(), t.getSoNgay(), t.getSoDem(),
                        t.getDiemKhoiHanh(), t.getTanSuatKhoiHanh(), t.getNgonNguHdv(), t.getAnhUrl(),
                        t.getBannerUrl(), t.getYoutubeUrl()))
                .toList();
    }

    public TourDetail chiTiet(UUID id) {
        var tour = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tour"));

        var lichTrinh = tour.getNgayLichTrinh().stream()
                .map(ngay -> new TourDetail.NgayLichTrinh(
                        ngay.getId(),
                        ngay.getThuTuNgay(),
                        ngay.getTieuDe(),
                        ngay.getAnhUrl(),
                        ngay.getMocGio().stream()
                                .map(m -> new TourDetail.MocGio(m.getGio(), m.getHoatDong(), m.getGhiChu()))
                                .toList()))
                .toList();

        var diemThamQuan = tour.getDiemThamQuan().stream()
                .map(d -> new TourDetail.DiemThamQuan(d.getTen(), d.getMoTa(), d.getGia(), d.getAnhUrl()))
                .toList();

        var diemDung = tour.getDiemDung().stream()
                .map(d -> new TourDetail.DiemDung(d.getTen(), d.getMaQuocGia()))
                .toList();

        var bangGia = tour.getBangGiaMuc().stream()
                .map(m -> new TourDetail.MucBangGia(m.getTieuDe(), m.getNoiDungTieuDe(),
                        List.of(m.getNoiDungDoanVan().split("\n"))))
                .toList();

        return new TourDetail(
                tour.getId(), tour.getTenTuyen(), tour.getHanhTrinh(), tour.getSoNgay(), tour.getSoDem(),
                tour.getDiemKhoiHanh(), tour.getDiemThamGia(), tour.getTanSuatKhoiHanh(), tour.getNgonNguHdv(),
                tour.getGiaCoBanPerKhach(), tour.giaTreEmHieuLuc(), tour.giaTreDuoi2HieuLuc(),
                tour.getAnhUrl(), tour.getBannerUrl(), tour.getAnhHanhTrinhUrl(), tour.getYoutubeUrl(),
                lichTrinh, diemThamQuan, diemDung, bangGia);
    }
}
