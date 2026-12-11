package com.example.booking.donhang.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

// Payload cho POST /api/don-hang (context/PRD.md AC-27). MỘT lượt gọi duy nhất, tạo cả
// YeuCauDatTourTuyChinh (lựa chọn tour) lẫn DonHang trong cùng transaction — không có
// bước tạo yêu cầu riêng trước đó (DECISIONS.md 2026-08-27 "Thời điểm tạo bản ghi").
public record DonHangRequest(
        @NotNull UUID tourId,
        @NotNull UUID ngayLichTrinhId,
        // Vòng 13 (AC-53, "Tùy chỉnh tour"): điểm kết thúc — null = đi hết tour.
        UUID ngayLichTrinhKetThucId,
        @NotNull LocalDate ngayThamGia,
        // Vòng 11 (AC-45): breakdown 3 loại khách. Giữ nhận "soKhach" cũ (coi = người lớn)
        // cho client chưa cập nhật — BACKWARD-COMPATIBILITY-CHECKLIST.md §1a.
        Integer soKhach,
        Integer soNguoiLon,
        Integer soTreEm,
        Integer soTreDuoi2,
        @NotBlank @Pattern(regexp = "CHUYEN_KHOAN|VAN_PHONG|THE_QUOC_TE|QR_MB") String phuongThuc,
        @Pattern(regexp = "VISA_MC_JCB_UNIONPAY|AMEX") String loaiThe,
        @Pattern(regexp = "VIET_NAM|QUOC_TE") String noiPhatHanh,
        @NotBlank @Size(max = 200) String hoTen,
        @NotBlank @Pattern(regexp = "0\\d{9}") String soDienThoai,
        @NotBlank @Email String email
) {}
