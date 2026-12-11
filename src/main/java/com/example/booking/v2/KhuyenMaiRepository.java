package com.example.booking.v2;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface KhuyenMaiRepository extends JpaRepository<KhuyenMai, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select k from KhuyenMai k where k.id = :id")
    Optional<KhuyenMai> timVaKhoa(@Param("id") UUID id);

    List<KhuyenMai> findAllByOrderByTaoLucDesc();
    Optional<KhuyenMai> findFirstByMaIgnoreCase(String ma);   // vòng 24: ô "Mã khuyến mại" của Booking
    boolean existsByMaIgnoreCase(String ma);
    boolean existsByMaIgnoreCaseAndIdNot(String ma, UUID id);

    // Chiều phụ thuộc NGƯỢC (vòng 18): khuyến mại là kẻ đi trỏ tới Tour/Tuyến/Dịch vụ. Đếm MỌI khuyến mại bất kể trạng thái.
    @Query("select distinct k from KhuyenMai k join k.doiTuongs d where d.tour.id = :tourId order by k.ten")
    List<KhuyenMai> dungTour(@Param("tourId") UUID tourId);

    @Query("select distinct k from KhuyenMai k join k.doiTuongs d where d.tuyen.id = :tuyenId order by k.ten")
    List<KhuyenMai> dungTuyen(@Param("tuyenId") UUID tuyenId);

    @Query("select distinct k from KhuyenMai k join k.dichVus d where d.dichVu.id = :dvId order by k.ten")
    List<KhuyenMai> dungDichVu(@Param("dvId") UUID dvId);
}
