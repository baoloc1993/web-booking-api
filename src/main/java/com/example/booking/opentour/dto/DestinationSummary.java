package com.example.booking.opentour.dto;

import java.util.UUID;

public record DestinationSummary(
        UUID id,
        String thanhPho,
        String soTour,
        String vung,
        String anhUrl,
        String slug
) {}
