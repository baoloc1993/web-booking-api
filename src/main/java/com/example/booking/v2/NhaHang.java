package com.example.booking.v2;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 18, AC-76) — kho nhà hàng / quán cà phê, bảng v2_nha_hang. Một ảnh bìa, không có gallery.
@Entity
@Table(name = "v2_nha_hang")
class NhaHang {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable = false) String ten;
    @Column(name = "thanh_pho", nullable = false) String thanhPho;
    @Column(name = "loai_hinh", nullable = false) String loaiHinh = "nha_hang";
    @Column(name = "anh_bia_url") String anhBiaUrl;
    @Column(name = "mo_ta") String moTa;
    @Column(name = "trang_thai", nullable = false) String trangThai = "hoat_dong";
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;

    @OneToMany(mappedBy = "nhaHang", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("thuTu")
    List<NhaHangMon> mons = new ArrayList<>();
}

@Entity(name = "NhaHangMon")
@Table(name = "v2_nha_hang_mon")
class NhaHangMon {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "nha_hang_id") NhaHang nhaHang;
    @Column(nullable = false) String ten;
    @Column(nullable = false) long gia;
    @Column(name = "thu_tu", nullable = false) int thuTu;
}
