package com.example.booking.v2;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

// CMS v2 (vòng 15, AC-62) — bảng v2_chang. Giá KHÔNG lưu ở đây: đọc qua bangGia.
@Entity
@Table(name = "v2_chang")
class Chang {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable = false) String ten;
    @Column(name = "ten_sua_tay", nullable = false) boolean tenSuaTay;
    @ManyToOne(optional = false) @JoinColumn(name = "diem_di_id") Diem diemDi;
    @ManyToOne(optional = false) @JoinColumn(name = "diem_den_id") Diem diemDen;
    @ManyToOne(optional = false) @JoinColumn(name = "dich_vu_id") DichVu dichVu;
    @ManyToOne(optional = false) @JoinColumn(name = "loai_xe_id") LoaiXe loaiXe;
    @Column(name = "so_ghe", nullable = false) Integer soGhe;
    @ManyToOne(optional = false) @JoinColumn(name = "bang_gia_id") BangGia bangGia;
    @Column(name = "trang_thai", nullable = false) String trangThai;
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;
}
