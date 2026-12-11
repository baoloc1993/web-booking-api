package com.example.booking.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

// Payload cho POST/PUT /api/admin/slides[/{id}] (v1) và /api/v2/admin/slides[/{id}] (v2) — CÙNG một service.
// Vòng 28 (AC-128/129, Authority chốt 2026-11-16): chỉ anhUrl, tenAnh, ten bắt buộc; 4 ô giá là SỐ ĐỒNG (null = không có giá);
// ghiChu là ghi chú nội bộ (không ra banner). version: v2 BẮT BUỘC khi PUT (409 khi lệch), v1 bỏ trống = ghi đè như cũ.
// thuTu/nguoiDang KHÔNG nằm trong request — server tự gán.
// Giá nhận BigDecimal (không phải Long) để "18990000.5" ra 400 đúng ô thay vì lỗi parse JSON chung.
public record AdminSlideRequest(
        @NotBlank(message = "Bắt buộc chọn ảnh nền") @Size(max = 1000, message = "Đường dẫn ảnh quá dài (tối đa 1000 ký tự)") String anhUrl,
        @NotBlank(message = "Bắt buộc nhập tên ảnh") @Size(max = 200, message = "Tối đa 200 ký tự") String tenAnh,
        @NotBlank(message = "Bắt buộc nhập tiêu đề") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
        @Size(max = 500, message = "Tối đa 500 ký tự") String moTa,
        @Size(max = 200, message = "Tối đa 200 ký tự") String lichKhoiHanh,
        BigDecimal giaCapDoi,
        BigDecimal giaCaNhan,
        BigDecimal giaTreEm,
        BigDecimal giaTreDuoi2,
        @Size(max = 500, message = "Tối đa 500 ký tự") String ghiChu,
        // Bỏ trống = "hoat_dong" (server mặc định) — thiết kế chỉ bắt buộc Ảnh nền, Tên ảnh, Tiêu đề
        @Pattern(regexp = "hoat_dong|an", message = "Trạng thái không hợp lệ") String trangThai,
        Long version
) {}
