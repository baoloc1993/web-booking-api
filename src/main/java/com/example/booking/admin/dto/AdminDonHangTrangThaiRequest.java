package com.example.booking.admin.dto;

import jakarta.validation.constraints.Pattern;

public record AdminDonHangTrangThaiRequest(
        @Pattern(regexp = "CHO_XAC_NHAN|DA_THANH_TOAN|DA_HUY") String trangThai
) {}
