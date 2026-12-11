package com.example.booking.opentour.dto;

import java.util.UUID;

// Public — chỉ slide trang_thai=hoat_dong được trả về (OpenTourService.banner()).
// KHÔNG lộ nguoi_dang/ten_anh (nội bộ quản lý, không phải nội dung hiển thị).
public record HeroSlideSummary(
        UUID id,
        String ten,
        String moTa,
        String lichKhoiHanh,
        String giaCapDoi,
        String giaCaNhan,
        String giaTreEm,
        String giaTreDuoi2,
        String ghiChu,
        String anhUrl
) {}
