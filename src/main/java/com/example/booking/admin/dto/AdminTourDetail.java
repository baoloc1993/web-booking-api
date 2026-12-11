package com.example.booking.admin.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

// Chi tiết đủ để đổ ngược vào form admin (khác TourDetail công khai: có thêm
// anhHanhTrinhUrl/youtubeUrl, không lược field nào).
public record AdminTourDetail(
        UUID id,
        String tenTuyen,
        String hanhTrinh,
        Integer soNgay,
        Integer soDem,
        String diemKhoiHanh,
        String diemThamGia,
        String tanSuatKhoiHanh,
        String ngonNguHdv,
        BigDecimal giaCoBanPerKhach,
        BigDecimal giaTreEm,
        BigDecimal giaTreDuoi2,
        String anhUrl,
        String bannerUrl,
        String anhHanhTrinhUrl,
        String youtubeUrl,
        List<NgayLichTrinh> lichTrinh,
        List<DiemThamQuan> diemThamQuan,
        List<DiemDung> diemDung,
        List<MucBangGia> bangGia
) {
    public record NgayLichTrinh(Integer thuTuNgay, String tieuDe, String anhUrl, List<MocGio> mocGio) {}

    public record MocGio(Integer thuTuMoc, String gio, String hoatDong, String ghiChu) {}

    public record DiemThamQuan(String ten, String moTa, String gia, String anhUrl) {}

    public record DiemDung(String ten, String maQuocGia) {}

    public record MucBangGia(String tieuDe, String noiDungTieuDe, List<String> noiDungDoanVan) {}
}
