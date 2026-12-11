package com.example.booking.opentour.dto;

import java.util.List;
import java.util.UUID;

// Trang chi tiết điểm đến (dạng bài viết) — public GET /api/open-tour/destinations/{slug}.
public record DestinationDetail(
        UUID id,
        String thanhPho,
        String soTour,
        String vung,
        String anhUrl,
        String slug,
        List<String> noiDung
) {}
