package com.example.booking.dattourtuychinh.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DatTourTuyChinhResponse(
        UUID id,
        UUID tourId,
        UUID ngayLichTrinhId,
        // Vòng 13 (AC-53): null = đi hết tour.
        UUID ngayLichTrinhKetThucId,
        Integer soNgayThucTe,
        LocalDate ngayKhoiHanh,
        Integer soKhach,
        Integer soNguoiLon,
        Integer soTreEm,
        Integer soTreDuoi2,
        BigDecimal tongGia
) {}
