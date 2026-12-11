package com.example.booking.donhang;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface DonHangRepository extends JpaRepository<DonHangEntity, UUID> {

    List<DonHangEntity> findAllByOrderByTaoLucDesc();

    // Sinh mã đơn từ don_hang_seq (Flyway V16) — tăng dần, không thể trùng, không cần
    // retry (khác token ngẫu nhiên). Native query vì Spring Data JPA không có cách gọi
    // NEXTVAL qua method name.
    @Query(value = "SELECT nextval('don_hang_seq')", nativeQuery = true)
    long maDonKeTiep();
}
