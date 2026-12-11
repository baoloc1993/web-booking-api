package com.example.booking.v2;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

// CMS v2 (vòng 15, AC-61) — bảng v2_bang_gia. KHÔNG liên quan bang_gia của v1.
@Entity
@Table(name = "v2_bang_gia")
class BangGia {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable = false) String ten;
    @ManyToOne(optional = false) @JoinColumn(name = "dich_vu_id") DichVu dichVu;
    @ManyToOne(optional = false) @JoinColumn(name = "loai_xe_id") LoaiXe loaiXe;
    @Column(name = "gia_nl", nullable = false) Long giaNl;
    @Column(name = "gia_te", nullable = false) Long giaTe;
    @Column(name = "gia_eb", nullable = false) Long giaEb;
    @Column(name = "mua_ap_dung", nullable = false) String muaApDung;
    @Column(name = "tu_ngay", nullable = false) LocalDate tuNgay;
    @Column(name = "den_ngay", nullable = false) LocalDate denNgay;
    @Column(name = "trang_thai", nullable = false) String trangThai;
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;
}
