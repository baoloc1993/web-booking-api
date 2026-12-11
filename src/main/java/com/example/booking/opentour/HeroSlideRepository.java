package com.example.booking.opentour;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HeroSlideRepository extends JpaRepository<HeroSlideEntity, UUID> {
    List<HeroSlideEntity> findAllByOrderByThuTuAsc();
    List<HeroSlideEntity> findAllByTrangThaiOrderByThuTuAsc(String trangThai);
    Optional<HeroSlideEntity> findTopByOrderByThuTuDesc();

    // Vòng 28: khoá dòng khi sửa/xoá để so version + ghi không đua với v1 (cùng bảng, cùng service)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from HeroSlideEntity s where s.id = :id")
    Optional<HeroSlideEntity> timVaKhoa(@Param("id") UUID id);

    // Đổi vị trí là sắp xếp, không phải sửa nội dung: bulk UPDATE không tăng @Version → form đang mở ở slide khác không bị 409 oan
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update HeroSlideEntity s set s.thuTu = :thuTu where s.id = :id")
    int datThuTu(@Param("id") UUID id, @Param("thuTu") int thuTu);
}
