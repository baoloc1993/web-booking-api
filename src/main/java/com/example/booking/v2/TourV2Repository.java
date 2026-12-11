package com.example.booking.v2;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface TourV2Repository extends JpaRepository<TourV2, UUID> {
    // Khoá dòng tour khi sửa/xoá: hai PUT đồng thời phải xếp hàng (UNIQUE bảng con hoãn tới commit, không khoá thì người thua nổ 500 lúc commit)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TourV2 t where t.id = :id")
    Optional<TourV2> timVaKhoa(@Param("id") UUID id);

    List<TourV2> findAllByOrderByTaoLucDesc();
    boolean existsByTenIgnoreCase(String ten);
    boolean existsByTenIgnoreCaseAndIdNot(String ten, UUID id);

    // Đếm/nêu tên MỌI tour dùng — trạng thái không tham gia (toàn vẹn tham chiếu, không phải giữ chỗ nghiệp vụ).
    List<TourV2> findAllByDiemXuatPhatIdOrderByTen(UUID diemId);
    List<TourV2> findAllByBangGiaIdOrderByTen(UUID bangGiaId);
    List<TourV2> findAllByDichVuIdOrderByTen(UUID dichVuId);
    List<TourV2> findAllByLoaiXeIdOrderByTen(UUID loaiXeId);

    @Query("select distinct t from TourV2 t join t.tuyens tt where tt.tuyen.id = :tuyenId order by t.ten")
    List<TourV2> dungTuyen(@Param("tuyenId") UUID tuyenId);

    @Query("select distinct t from TourV2 t join t.diems d where d.diem.id = :diemId order by t.ten")
    List<TourV2> dungDiemChon(@Param("diemId") UUID diemId);

    @Query("select distinct t from TourV2 t join t.addons a where a.bangGia.id = :bgId order by t.ten")
    List<TourV2> dungBangGiaAddon(@Param("bgId") UUID bgId);

    @Query("select distinct t from TourV2 t join t.addons a where a.dichVu.id = :dvId order by t.ten")
    List<TourV2> dungDichVuAddon(@Param("dvId") UUID dvId);

    // Vòng 18: add-on lưu trú — đếm MỌI tour dùng, bất kể trạng thái tour
    @Query("select distinct t from TourV2 t join t.luuTrus l where l.khachSan.id = :id order by t.ten")
    List<TourV2> dungKhachSan(@Param("id") UUID id);

    @Query("select distinct t from TourV2 t join t.luuTrus l where l.khachSanPhong.id in :ids order by t.ten")
    List<TourV2> dungPhong(@Param("ids") java.util.Collection<UUID> ids);

    @Query("select distinct t from TourV2 t join t.luuTrus l where l.nhaHang.id = :id order by t.ten")
    List<TourV2> dungNhaHang(@Param("id") UUID id);

    @Query("select distinct t from TourV2 t join t.luuTrus l where l.nhaHangMon.id in :ids order by t.ten")
    List<TourV2> dungMon(@Param("ids") java.util.Collection<UUID> ids);

    // (chang_id, số tour) của một tuyến — một query cho cả tuyến, dùng để cảnh báo trước khi gỡ chặng
    @Query("select c.tuyenChang.chang.id, count(c) from TourV2Chang c where c.tuyenChang.tuyen.id = :tuyenId group by c.tuyenChang.chang.id")
    List<Object[]> demTourTheoChang(@Param("tuyenId") UUID tuyenId);
}
