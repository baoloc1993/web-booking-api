package com.example.booking.v2;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface BookingRepository extends JpaRepository<Booking, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> timVaKhoa(@Param("id") UUID id);

    List<Booking> findAllByOrderByTaoLucDesc();
    Optional<Booking> findByKhoaChongTrung(UUID khoa);
    boolean existsByDonHangId(UUID donHangId);
    long countByDaiLyId(UUID daiLyId);
    long countByTourId(UUID tourId);
    long countByTuyenId(UUID tuyenId);
    long countByNotId(UUID notId);
    List<Booking> findByDaiLyIdIsNotNull();

    // Booking chưa huỷ đang dựa vào tuyến / nốt / xe — chặn sửa làm lệch chỉ số chặng hoặc ghế (P1 vòng 24)
    @Query("select count(b) from Booking b where b.tuyen.id = :id and b.trangThai <> 'da_huy'")
    long dangDungTuyen(@Param("id") UUID id);

    @Query("select count(b) from Booking b where b.not.id = :id and b.trangThai <> 'da_huy'")
    long dangDungNot(@Param("id") UUID id);

    @Query("select count(b) from Booking b where b.not.xe.id = :id and b.trangThai <> 'da_huy'")
    long dangDungXe(@Param("id") UUID id);

    // Booking còn chiếm ghế trên cùng Nốt + ngày (lọc đoạn chồng lấn ở service)
    @Query("select b from Booking b where b.not.id = :notId and b.ngayDi = :ngay and b.trangThai <> 'da_huy'")
    List<Booking> cungNot(@Param("notId") UUID notId, @Param("ngay") LocalDate ngay);

    @Query("select b from Booking b where b.hinhThuc = 'tour' and b.trangThai <> 'da_huy'")
    List<Booking> theoTourConHieuLuc();
}
