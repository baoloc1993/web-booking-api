package com.example.booking.v2;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

interface XeRepository extends JpaRepository<Xe, UUID> {
    List<Xe> findAllByOrderByTaoLucAsc();
    long countByLoaiXeId(UUID loaiXeId);
    boolean existsByBienKiemSoat(String bks);
    boolean existsByBienKiemSoatAndIdNot(String bks, UUID id);
}
