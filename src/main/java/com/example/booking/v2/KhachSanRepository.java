package com.example.booking.v2;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface KhachSanRepository extends JpaRepository<KhachSan, UUID> {
    // Khoá dòng khi sửa/xoá: hai PUT đồng thời xếp hàng (UNIQUE bảng con hoãn tới commit — bài học vòng 17)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select k from KhachSan k where k.id = :id")
    Optional<KhachSan> timVaKhoa(@Param("id") UUID id);

    List<KhachSan> findAllByOrderByTaoLucAsc();
    boolean existsByTenIgnoreCase(String ten);
    boolean existsByTenIgnoreCaseAndIdNot(String ten, UUID id);
}
