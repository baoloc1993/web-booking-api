package com.example.booking.tygia.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/** capNhatLuc null = chưa từng gọi API tỷ giá ngoài thành công (đang dùng macDinh). */
public record TyGiaResponse(Map<String, BigDecimal> tyGia, Instant capNhatLuc, boolean macDinh) {}
