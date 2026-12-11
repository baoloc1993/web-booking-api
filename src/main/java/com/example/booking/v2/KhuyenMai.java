package com.example.booking.v2;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 18, AC-77) — danh mục khuyến mại, bảng v2_khuyen_mai. CHỈ khai báo: không engine tính giảm giá,
// không đếm lượt dùng (chưa có đơn hàng v2). Mã tuỳ chọn, tự viết HOA.
@Entity
@Table(name = "v2_khuyen_mai")
class KhuyenMai {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable = false) String ten;
    String ma;
    @Column(nullable = false) String loai;
    @Column(name = "gia_tri") Long giaTri;
    @Column(name = "doi_tuong", nullable = false) String doiTuong = "toan_he_thong";
    @Column(name = "gioi_han_luot") Integer gioiHanLuot;
    @Column(name = "dieu_kien") String dieuKien;
    @Column(name = "tu_ngay", nullable = false) LocalDate tuNgay;
    @Column(name = "den_ngay", nullable = false) LocalDate denNgay;
    @Column(name = "trang_thai", nullable = false) String trangThai = "hoat_dong";
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;

    @OneToMany(mappedBy = "khuyenMai", cascade = CascadeType.ALL, orphanRemoval = true)
    List<KhuyenMaiDoiTuong> doiTuongs = new ArrayList<>();
    @OneToMany(mappedBy = "khuyenMai", cascade = CascadeType.ALL, orphanRemoval = true)
    List<KhuyenMaiDichVu> dichVus = new ArrayList<>();
}

@Entity(name = "KhuyenMaiDoiTuong")
@Table(name = "v2_khuyen_mai_doi_tuong")
class KhuyenMaiDoiTuong {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "khuyen_mai_id") KhuyenMai khuyenMai;
    @ManyToOne @JoinColumn(name = "tour_id") TourV2 tour;
    @ManyToOne @JoinColumn(name = "tuyen_id") Tuyen tuyen;
}

@Entity(name = "KhuyenMaiDichVu")
@Table(name = "v2_khuyen_mai_dich_vu")
class KhuyenMaiDichVu {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "khuyen_mai_id") KhuyenMai khuyenMai;
    @ManyToOne(optional = false) @JoinColumn(name = "dich_vu_id") DichVu dichVu;
}
