package com.example.booking.v2;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 16, AC-66) — bảng v2_tuyen. Tổng giá KHÔNG lưu: tính khi đọc từ bảng giá từng chặng.
@Entity
@Table(name = "v2_tuyen")
class Tuyen {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable = false) String ten;
    @Column(nullable = false) String mau;
    @Column(name = "dieu_chinh_gia", nullable = false) long dieuChinhGia;
    @Column(name = "trang_thai", nullable = false) String trangThai;
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;
    @OneToMany(mappedBy = "tuyen", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("thuTu")
    List<TuyenChang> changs = new ArrayList<>();
}
