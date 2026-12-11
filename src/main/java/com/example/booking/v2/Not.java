package com.example.booking.v2;

import jakarta.persistence.*;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.UUID;

// CMS v2 (vòng 16, AC-67) — Nốt xuất phát, bảng v2_not. Con của Tuyến. Tên entity JPA khác tên lớp vì
// "Not" là từ khoá của HQL. Ghế trống KHÔNG lưu: đọc thẳng xe.soGhe.
@Entity(name = "NotXuatPhat")
@Table(name = "v2_not")
class Not {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "tuyen_id") Tuyen tuyen;
    @Column(nullable = false) String ten;
    @Column(name = "gio_xuat_phat", nullable = false) LocalTime gioXuatPhat;
    @ManyToOne(optional = false) @JoinColumn(name = "xe_id") Xe xe;
    @Column(name = "cac_thu", nullable = false) String cacThu;
    @Column(name = "trang_thai", nullable = false) String trangThai;
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;
}
