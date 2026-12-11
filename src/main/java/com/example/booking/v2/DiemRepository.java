package com.example.booking.v2;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

interface DiemRepository extends JpaRepository<Diem, UUID> {
    List<Diem> findAllByOrderByTaoLucAsc();

    // Khoá theo TIỀN TỐ mã (không theo thành phố): Osaka/Osaki cùng ra OSA nên phải cùng một khoá.
    // pg_advisory_xact_lock trả void → bọc trong subquery để Hibernate đọc được một cột.
    @Query(value = "select 1 from (select pg_advisory_xact_lock(hashtext(:tienTo))) t", nativeQuery = true)
    Integer khoaTienTo(@Param("tienTo") String tienTo);

    // Số lớn nhất đã dùng trong dải tiền tố — MAX chứ không COUNT: xoá điểm giữa chừng không
    // được làm lệch số kế tiếp sang mã đang sống.
    @Query(value = "select coalesce(max(cast(substring(ma from 5) as integer)), 0) from v2_diem "
            + "where ma like concat(:tienTo, '-%') and substring(ma from 5) ~ '^[0-9]+$'", nativeQuery = true)
    int soLonNhat(@Param("tienTo") String tienTo);
}
