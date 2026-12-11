package com.example.booking.v2;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

// CMS v2 (vòng 14, AC-57) — xe vật lý, bảng v2_xe. so_ghe là cột RIÊNG (snapshot từ
// LoaiXe.so_cho lúc chọn loại xe, sửa tay được) — đổi loại xe sau này không hồi tố.
@Entity
@Table(name = "v2_xe")
class Xe {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(name = "bien_kiem_soat", nullable = false) String bienKiemSoat;
    @Column(name = "hang_xe") String hangXe;
    @ManyToOne(optional = false) @JoinColumn(name = "loai_xe_id") LoaiXe loaiXe;
    @Column(name = "so_ghe", nullable = false) Integer soGhe;
    @Column(name = "so_dang_kiem") String soDangKiem;
    @Column(name = "han_dang_kiem") LocalDate hanDangKiem;
    @Column(name = "giay_dang_kiem_url") String giayDangKiemUrl;   // vòng 30: ảnh/PDF giấy đăng kiểm (/uploads/…)
    @Column(name = "trang_thai", nullable = false) String trangThai;
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;
}
