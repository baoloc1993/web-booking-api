package com.example.booking.admin.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

// Payload duy nhất cho POST/PUT /api/admin/tours[/{id}] — khớp một nút "Lưu" trong
// mockup, ghi trong một transaction (DECISIONS.md 2026-08-21).
// Giới hạn giá/độ dài chuỗi thêm sau dogfood đợt 2 (harness-user-breaker: giá âm/khổng lồ
// và chuỗi 10.000 ký tự đều lọt qua trước đó) — DECISIONS.md 2026-08-21.
public record AdminTourRequest(
        @NotBlank @Size(max = 200) String tenTuyen,
        @NotBlank @Size(max = 500) String hanhTrinh,
        @NotNull @Min(1) Integer soNgay,
        @NotNull @Min(0) Integer soDem,
        @NotBlank @Size(max = 200) String diemKhoiHanh,
        @Size(max = 500) String diemThamGia,
        @NotBlank @Size(max = 200) String tanSuatKhoiHanh,
        @NotBlank @Size(max = 200) String ngonNguHdv,
        @NotNull @DecimalMin("0") @DecimalMax("100000000") BigDecimal giaCoBanPerKhach,
        // Vòng 11 (AC-44) — 3 mức giá nhập tay/tour. giaCoBanPerKhach = "giá người lớn".
        // Hai giá dưới nullable (tour cũ chưa nhập → API trả default); cho phép 0đ (trẻ ≤2t).
        @DecimalMin("0") @DecimalMax("100000000") BigDecimal giaTreEm,
        @DecimalMin("0") @DecimalMax("100000000") BigDecimal giaTreDuoi2,
        String anhUrl,
        String bannerUrl,
        String anhHanhTrinhUrl,
        String youtubeUrl,
        @Valid List<NgayLichTrinh> lichTrinh,
        @Valid List<DiemThamQuan> diemThamQuan,
        @Valid List<DiemDung> diemDung,
        @Valid List<MucBangGia> bangGia
) {
    // Không có id — AdminTourService khớp lại chặng cũ theo thuTuNgay khi sửa, giữ
    // nguyên id thật (không vỡ FK của YeuCauDatTourTuyChinh, xem DECISIONS.md 2026-08-21).
    public record NgayLichTrinh(
            @NotNull @Min(1) Integer thuTuNgay,
            @NotBlank @Size(max = 300) String tieuDe,
            String anhUrl,
            @Valid List<MocGio> mocGio
    ) {}

    public record MocGio(
            @NotNull @Min(1) Integer thuTuMoc,
            // Vòng 11 (AC-46) — định dạng "HH:MM" (form dùng <input type="time">). Backend
            // regex-check độc lập, không tin frontend (ARCHITECTURE.md §6 ca biên
            // "Admin nhập giờ sai định dạng"). Chấp cả "H:MM" (1 chữ số giờ).
            @NotBlank @Pattern(regexp = "\\d{1,2}:\\d{2}", message = "Giờ phải dạng HH:MM") String gio,
            @NotBlank @Size(max = 2000) String hoatDong,
            @Size(max = 2000) String ghiChu
    ) {}

    public record DiemThamQuan(
            @NotBlank @Size(max = 200) String ten,
            @Size(max = 2000) String moTa,
            @Size(max = 100) String gia,
            String anhUrl
    ) {}

    public record DiemDung(
            @NotBlank @Size(max = 200) String ten,
            @NotBlank @Size(max = 2) String maQuocGia
    ) {}

    public record MucBangGia(
            @NotBlank @Size(max = 200) String tieuDe,
            @NotBlank @Size(max = 300) String noiDungTieuDe,
            @NotNull List<@NotBlank @Size(max = 2000) String> noiDungDoanVan
    ) {}
}
