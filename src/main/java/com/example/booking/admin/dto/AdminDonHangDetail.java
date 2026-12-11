package com.example.booking.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

// Bảng /admin/don-hang (context/PRD.md AC-28) — join sẵn tên tour để admin không phải
// bấm vào từng dòng mới biết đơn thuộc tour nào.
public record AdminDonHangDetail(
        UUID id,
        String maDon,
        String tenTour,
        String hoTen,
        String soDienThoai,
        String email,
        String phuongThuc,
        BigDecimal tongTien,
        String trangThai,
        LocalDateTime taoLuc,
        // Vòng 11 (AC-45) — breakdown 3 loại khách, join từ yeu_cau_dat_tour_tuy_chinh.
        // Đơn cũ (trước vòng 11): so_nguoi_lon backfill = so_khach → "N người lớn".
        Integer soNguoiLon,
        Integer soTreEm,
        Integer soTreDuoi2,
        // Vòng 13 (AC-53) — đi ít ngày hơn lịch trình gốc thì giá thấp hơn; admin cần thấy
        // vì sao để khỏi tưởng nhầm là lỗi. null nếu đi hết tour (không rút ngắn).
        Integer soNgayThucTe
) {}
