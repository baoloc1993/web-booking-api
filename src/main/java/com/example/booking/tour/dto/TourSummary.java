package com.example.booking.tour.dto;

import java.util.UUID;

public record TourSummary(
        UUID id,
        String tenTuyen,
        String hanhTrinh,
        Integer soNgay,
        Integer soDem,
        String diemKhoiHanh,
        String tanSuatKhoiHanh,
        String ngonNguHdv,
        String anhUrl,
        String bannerUrl,
        String youtubeUrl
) {}
