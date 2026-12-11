package com.example.booking.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

// Payload cho POST/PUT /api/admin/destinations[/{id}]. slug dùng làm URL trang chi
// tiết (/diem-den/{slug}) — chỉ chữ thường/số/gạch ngang, admin tự đặt hoặc để trống
// (AdminDestinationService tự sinh từ thanhPho lúc tạo mới).
public record AdminDestinationRequest(
        @NotBlank @Size(max = 200) String thanhPho,
        @NotBlank @Size(max = 100) String soTour,
        @NotBlank @Size(max = 100) String vung,
        @NotBlank String anhUrl,
        @Pattern(regexp = "|[a-z0-9]+(-[a-z0-9]+)*") String slug,
        @NotNull List<@NotBlank @Size(max = 2000) String> noiDung
) {}
