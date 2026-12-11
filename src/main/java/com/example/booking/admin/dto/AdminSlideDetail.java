package com.example.booking.admin.dto;

import java.util.UUID;

// Vòng 28: giá là số đồng (Long, null = không có), thêm version (khoá lạc quan của màn v2).
public record AdminSlideDetail(
        UUID id,
        Integer thuTu,
        String anhUrl,
        String tenAnh,
        String ten,
        String moTa,
        String lichKhoiHanh,
        Long giaCapDoi,
        Long giaCaNhan,
        Long giaTreEm,
        Long giaTreDuoi2,
        String ghiChu,
        String trangThai,
        String nguoiDang,
        long version
) {}
