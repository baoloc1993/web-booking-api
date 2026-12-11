package com.example.booking.v2;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 18, AC-75) — kho khách sạn, bảng v2_khach_san. Giá phòng sống ở v2_khach_san_phong (giá add-on
// của Tour đọc từ đó). KHÔNG có cột trạng thái đồng bộ OTA: nhãn "Chưa đồng bộ" tính khi đọc.
@Entity
@Table(name = "v2_khach_san")
class KhachSan {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable = false) String ten;
    @Column(name = "thanh_pho", nullable = false) String thanhPho;
    @Column(name = "dia_chi") String diaChi;
    @Column(name = "hang_sao", nullable = false) int hangSao = 3;
    @Column(name = "phu_phi_tre_em", nullable = false) long phuPhiTreEm;
    @Column(name = "phu_thu_phong_don", nullable = false) long phuThuPhongDon;
    @Column(name = "nguon_ota", nullable = false) String nguonOta = "khong_ket_noi";
    @Column(name = "ma_ota") String maOta;
    @Column(name = "anh_bia_url") String anhBiaUrl;
    @Column(name = "mo_ta") String moTa;
    @Column(name = "trang_thai", nullable = false) String trangThai = "hoat_dong";
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;

    @OneToMany(mappedBy = "khachSan", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("thuTu")
    List<KhachSanPhong> phongs = new ArrayList<>();
    @OneToMany(mappedBy = "khachSan", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("thuTu")
    List<KhachSanAnh> anhs = new ArrayList<>();
}

@Entity(name = "KhachSanPhong")
@Table(name = "v2_khach_san_phong")
class KhachSanPhong {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "khach_san_id") KhachSan khachSan;
    @Column(nullable = false) String ten;
    @Column(name = "suc_chua", nullable = false) int sucChua = 2;
    @Column(name = "gia_dem", nullable = false) long giaDem;
    @Column(name = "thu_tu", nullable = false) int thuTu;
}

@Entity(name = "KhachSanAnh")
@Table(name = "v2_khach_san_anh")
class KhachSanAnh {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "khach_san_id") KhachSan khachSan;
    @Column(nullable = false) String url;
    @Column(name = "thu_tu", nullable = false) int thuTu;
}
