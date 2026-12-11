package com.example.booking.v2;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

interface LoaiXeRepository extends JpaRepository<LoaiXe, UUID> {
    List<LoaiXe> findAllByOrderByTaoLucAsc();
    long countByDichVuId(UUID dichVuId);
}
