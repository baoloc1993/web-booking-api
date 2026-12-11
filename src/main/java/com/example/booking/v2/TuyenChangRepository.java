package com.example.booking.v2;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

interface TuyenChangRepository extends JpaRepository<TuyenChang, UUID> {
    List<TuyenChang> findAllByChangIdOrderByTuyenTaoLucAsc(UUID changId);
    long countByChangId(UUID changId);
}
