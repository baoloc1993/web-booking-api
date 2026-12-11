package com.example.booking.admin.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record AdminSlideThuTuRequest(
        @NotNull(message = "Bắt buộc chọn hướng len hoặc xuong") @Pattern(regexp = "len|xuong", message = "Hướng phải là len hoặc xuong") String huong
) {}
