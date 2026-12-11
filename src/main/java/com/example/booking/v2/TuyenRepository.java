package com.example.booking.v2;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

interface TuyenRepository extends JpaRepository<Tuyen, UUID> {
    List<Tuyen> findAllByOrderByTaoLucAsc();
    boolean existsByTenIgnoreCase(String ten);
    boolean existsByTenIgnoreCaseAndIdNot(String ten, UUID id);
}
