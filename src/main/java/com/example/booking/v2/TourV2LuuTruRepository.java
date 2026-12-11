package com.example.booking.v2;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

// Vòng 18: đọc add-on lưu trú theo chiều khách sạn / nhà hàng ("Tour đang dùng"). Join fetch tour để dựng danh sách không N+1.
interface TourV2LuuTruRepository extends JpaRepository<TourV2LuuTru, UUID> {
    @Query("select l from TourV2LuuTru l join fetch l.tour left join fetch l.khachSanPhong where l.khachSan.id = :id")
    List<TourV2LuuTru> theoKhachSan(@Param("id") UUID id);

    @Query("select l from TourV2LuuTru l join fetch l.tour left join fetch l.nhaHangMon where l.nhaHang.id = :id")
    List<TourV2LuuTru> theoNhaHang(@Param("id") UUID id);

    @Query("select l from TourV2LuuTru l join fetch l.tour left join fetch l.khachSanPhong where l.khachSan is not null")
    List<TourV2LuuTru> tatCaKhachSan();

    @Query("select l from TourV2LuuTru l join fetch l.tour left join fetch l.nhaHangMon where l.nhaHang is not null")
    List<TourV2LuuTru> tatCaNhaHang();
}
