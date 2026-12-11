package com.example.booking.dattourtuychinh;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface YeuCauDatTourTuyChinhRepository extends JpaRepository<YeuCauDatTourTuyChinhEntity, UUID> {

    Optional<YeuCauDatTourTuyChinhEntity> findFirstByTourIdAndNgayLichTrinhIdAndNgayKhoiHanhAndSoKhachAndTaoLucAfter(
            UUID tourId, UUID ngayLichTrinhId, LocalDate ngayKhoiHanh, Integer soKhach, LocalDateTime taoLucSau);

    // Vòng 4 — chặn xoá/sửa mất dữ liệu tour hoặc chặng đang có yêu cầu tham chiếu.
    long countByTourId(UUID tourId);

    long countByNgayLichTrinhId(UUID ngayLichTrinhId);
}
