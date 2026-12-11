package com.example.booking.v2;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

interface NotRepository extends JpaRepository<Not, UUID> {
    List<Not> findAllByTuyenIdOrderByGioXuatPhatAscTaoLucAsc(UUID tuyenId);
    List<Not> findAllByXeIdOrderByTaoLucAsc(UUID xeId);
    long countByTuyenId(UUID tuyenId);
    long countByXeId(UUID xeId);
    boolean existsByTuyenIdAndTenIgnoreCase(UUID tuyenId, String ten);
    boolean existsByTuyenIdAndTenIgnoreCaseAndIdNot(UUID tuyenId, String ten, UUID id);
    List<Not> findAllByXeIdAndGioXuatPhatAndTrangThai(UUID xeId, LocalTime gio, String trangThai);

    // Tuần tự hoá các lần kiểm trùng xe: hai người xếp lịch cho cùng một chiếc xe đồng thời phải xếp hàng,
    // để lần kiểm thứ hai thấy nốt của lần thứ nhất (không có ràng buộc DB tương đương). Khoá theo xe_id.
    @Query(value = "select 1 from (select pg_advisory_xact_lock(hashtext(:khoa))) t", nativeQuery = true)
    int khoaXe(@Param("khoa") String khoa);
}
