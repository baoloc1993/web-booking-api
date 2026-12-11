package com.example.booking.v2;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

// CMS v2 (vòng 24, AC-109) — hồ sơ đại lý, bảng v2_dai_ly. Đại lý KHÔNG đăng nhập (không cổng B2B) — chỉ admin nhập.
// Công nợ không lưu: tính khi đọc từ booking của đại lý (DaiLyService).
@Entity
@Table(name = "v2_dai_ly")
class DaiLy {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable = false) String ma;
    @Column(nullable = false) String ten;
    @Column(nullable = false) String hang;
    @Column(name = "ma_so_thue") String maSoThue;
    @Column(name = "nguoi_dai_dien", nullable = false) String nguoiDaiDien;
    @Column(name = "thi_truong", nullable = false) String thiTruong;
    @Column(name = "so_dien_thoai", nullable = false) String soDienThoai;
    @Column(nullable = false) String email;
    @Column(name = "dia_chi", nullable = false) String diaChi;
    @Column(name = "ty_le_chiet_khau", nullable = false) BigDecimal tyLeChietKhau;
    @Column(name = "han_muc_cong_no", nullable = false) long hanMucCongNo;
    @Column(name = "thoi_han_thanh_toan", nullable = false) int thoiHanThanhToan;
    @Column(name = "ghi_chu") String ghiChu;
    @Column(name = "trang_thai", nullable = false) String trangThai = "hoat_dong";
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;
}

// CMS v2 (vòng 24, AC-110) — cấu hình đại lý, đúng MỘT dòng id = 1. Nội dung là JSON 7 nhóm (BookingDto.CauHinh),
// đọc/ghi bằng chuỗi để không phụ thuộc bộ chuyển JSON của Hibernate.
@Entity
@Table(name = "v2_cau_hinh_dai_ly")
class CauHinhDaiLy {
    @Id Integer id;
    @Version long version;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "noi_dung", nullable = false) String noiDung;
    @Column(name = "cap_nhat_luc", nullable = false) OffsetDateTime capNhatLuc;
}
