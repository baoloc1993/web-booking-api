package com.example.booking.v2;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

interface DiemAnhRepository extends JpaRepository<DiemAnh, UUID> {
    List<DiemAnh> findByDiemIdInOrderByThuTuAsc(Collection<UUID> diemIds);
    void deleteByDiemId(UUID diemId);
}
