package com.example.booking.v2;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

interface BangGiaRepository extends JpaRepository<BangGia, UUID> {
    List<BangGia> findAllByOrderByTaoLucAsc();
    long countByDichVuId(UUID dichVuId);
    long countByLoaiXeId(UUID loaiXeId);
    boolean existsByTenIgnoreCase(String ten);
    boolean existsByTenIgnoreCaseAndIdNot(String ten, UUID id);
}
