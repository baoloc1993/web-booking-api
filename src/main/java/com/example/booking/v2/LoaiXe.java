package com.example.booking.v2;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

// CMS v2 (vòng 14, AC-56) — bảng v2_loai_xe. dich_vu_id là FK thật vào v2_dich_vu.
@Entity
@Table(name = "v2_loai_xe")
class LoaiXe {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable = false) String ten;
    @Column(name = "so_cho", nullable = false) Integer soCho;
    @ManyToOne(optional = false) @JoinColumn(name = "dich_vu_id") DichVu dichVu;
    @Column(name = "trang_thai", nullable = false) String trangThai;
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;
}
