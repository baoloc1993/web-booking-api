package com.example.booking.dattourtuychinh.dto;

import java.time.LocalDate;
import java.util.UUID;

// Vòng 11 (AC-44): "soKhach" tách thành 3 loại. Giữ nhận "soKhach" cũ (coi = người lớn)
// cho client chưa cập nhật — BACKWARD-COMPATIBILITY-CHECKLIST.md §1a.
public record DatTourTuyChinhRequest(
        UUID tourId,
        UUID ngayLichTrinhId,
        // Vòng 13 (AC-53, "Tùy chỉnh tour"): điểm kết thúc — null = đi hết tour.
        UUID ngayLichTrinhKetThucId,
        LocalDate ngayKhoiHanh,
        Integer soKhach,
        Integer soNguoiLon,
        Integer soTreEm,
        Integer soTreDuoi2
) {}
