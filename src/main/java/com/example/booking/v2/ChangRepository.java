package com.example.booking.v2;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

interface ChangRepository extends JpaRepository<Chang, UUID> {
    List<Chang> findAllByOrderByTaoLucAsc();
    List<Chang> findAllByBangGiaIdOrderByTaoLucAsc(UUID bangGiaId);
    long countByDiemDiIdOrDiemDenId(UUID diemDiId, UUID diemDenId);
    long countByDichVuId(UUID dichVuId);
    long countByLoaiXeId(UUID loaiXeId);
    long countByBangGiaId(UUID bangGiaId);
    boolean existsByDiemDiIdAndDiemDenIdAndDichVuIdAndLoaiXeIdAndBangGiaId(UUID di, UUID den, UUID dv, UUID lx, UUID bg);
    boolean existsByDiemDiIdAndDiemDenIdAndDichVuIdAndLoaiXeIdAndBangGiaIdAndIdNot(UUID di, UUID den, UUID dv, UUID lx, UUID bg, UUID id);
}
