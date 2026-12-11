package com.example.booking.donhang.dto;

import java.math.BigDecimal;

// Response cho POST /api/don-hang — S9 (màn xác nhận) chỉ cần đúng 3 trường này để
// hiện mã đơn + tổng tiền + hướng dẫn theo phương thức (đã biết ở phía client vì chính
// client đã gửi phuongThuc lên, không cần trả lại).
public record DonHangResponse(
        String maDon,
        BigDecimal tongTien,
        String trangThai,
        // Vòng 11 (AC-45) — S9 hiện lại breakdown 3 loại khách từ response.
        Integer soNguoiLon,
        Integer soTreEm,
        Integer soTreDuoi2
) {}
