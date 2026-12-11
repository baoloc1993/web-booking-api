package com.example.booking.v2;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface NhaHangRepository extends JpaRepository<NhaHang, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from NhaHang n where n.id = :id")
    Optional<NhaHang> timVaKhoa(@Param("id") UUID id);

    List<NhaHang> findAllByOrderByTaoLucAsc();
    boolean existsByTenIgnoreCase(String ten);
    boolean existsByTenIgnoreCaseAndIdNot(String ten, UUID id);
}
