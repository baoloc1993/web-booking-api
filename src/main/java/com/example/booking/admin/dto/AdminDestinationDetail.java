package com.example.booking.admin.dto;

import java.util.List;
import java.util.UUID;

public record AdminDestinationDetail(
        UUID id,
        Integer thuTu,
        String thanhPho,
        String soTour,
        String vung,
        String anhUrl,
        String slug,
        List<String> noiDung
) {}
