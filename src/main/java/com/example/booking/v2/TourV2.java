package com.example.booking.v2;

import jakarta.persistence.*;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 17, AC-70..74) — bảng v2_tour, KHÔNG liên quan tour của v1. Giá bán KHÔNG lưu: đọc qua bangGia.
// Con (giờ, tuyến, chặng, điểm, bảng giá nội dung, add-on) là tài nguyên con: mỗi lần lưu thay toàn bộ dòng con.
@Entity(name = "TourV2")
@Table(name = "v2_tour")
class TourV2 {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable = false) String ten;
    @ManyToOne @JoinColumn(name = "diem_xuat_phat_id") Diem diemXuatPhat;
    @Column(name = "diem_tham_gia") String diemThamGia;
    @Column(name = "mo_ta") String moTa;
    @Column(name = "anh_hanh_trinh_url") String anhHanhTrinhUrl;
    @Column(name = "anh_bia_url") String anhBiaUrl;
    @Column(name = "anh_banner_url") String anhBannerUrl;
    @Column(name = "link_youtube") String linkYoutube;
    @Column(name = "so_ngay") Integer soNgay;
    @Column(name = "so_dem") Integer soDem;
    @Column(name = "tan_suat") String tanSuat;
    @Column(name = "che_do_gio", nullable = false) String cheDoGio = "khung_gio";
    @Column(name = "moc_gio_bat_dau") LocalTime mocGioBatDau;
    @Column(name = "buoc_nhay_phut") Integer buocNhayPhut;
    @ManyToOne @JoinColumn(name = "bang_gia_id") BangGia bangGia;
    @ManyToOne @JoinColumn(name = "dich_vu_id") DichVu dichVu;
    @ManyToOne @JoinColumn(name = "loai_xe_id") LoaiXe loaiXe;
    @Column(name = "phu_thu_phong_don", nullable = false) long phuThuPhongDon;
    @Column(name = "trang_thai", nullable = false) String trangThai = "nhap";
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;

    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("thuTu")
    List<TourV2Gio> gios = new ArrayList<>();
    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("thuTu")
    List<TourV2Tuyen> tuyens = new ArrayList<>();
    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("thuTu")
    List<TourV2Chang> changs = new ArrayList<>();
    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("thuTu")
    List<TourV2Diem> diems = new ArrayList<>();
    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("thuTu")
    List<TourV2BangGiaND> bangGiaNds = new ArrayList<>();
    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true)
    List<TourV2Addon> addons = new ArrayList<>();
    // Vòng 18: add-on khách sạn/nhà hàng — bảng nối MỚI, không đụng v2_tour_addon của vòng 17
    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true)
    List<TourV2LuuTru> luuTrus = new ArrayList<>();
}

@Entity(name = "TourV2Gio")
@Table(name = "v2_tour_gio")
class TourV2Gio {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "tour_id") TourV2 tour;
    @Column(nullable = false) LocalTime gio;
    @Column(name = "thu_tu", nullable = false) int thuTu;
}

@Entity(name = "TourV2Tuyen")
@Table(name = "v2_tour_tuyen")
class TourV2Tuyen {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "tour_id") TourV2 tour;
    @ManyToOne(optional = false) @JoinColumn(name = "tuyen_id") Tuyen tuyen;
    @Column(name = "thu_tu", nullable = false) int thuTu;
}

@Entity(name = "TourV2Chang")
@Table(name = "v2_tour_chang")
class TourV2Chang {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "tour_id") TourV2 tour;
    @ManyToOne(optional = false) @JoinColumn(name = "tuyen_chang_id") TuyenChang tuyenChang;
    @Column(nullable = false) String thu;
    @Column(name = "ten_override") String tenOverride;
    @Column(name = "anh_bia_url") String anhBiaUrl;
    @Column(name = "thu_tu", nullable = false) int thuTu;
    @OneToMany(mappedBy = "tourChang", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("thuTu")
    List<TourV2MocGio> mocGios = new ArrayList<>();
}

@Entity(name = "TourV2MocGio")
@Table(name = "v2_tour_moc_gio")
class TourV2MocGio {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "tour_chang_id") TourV2Chang tourChang;
    @Column(nullable = false) LocalTime gio;
    @Column(name = "hoat_dong", nullable = false) String hoatDong;
    @Column(name = "ghi_chu") String ghiChu;
    @Column(name = "thu_tu", nullable = false) int thuTu;
}

@Entity(name = "TourV2Diem")
@Table(name = "v2_tour_diem")
class TourV2Diem {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "tour_id") TourV2 tour;
    @ManyToOne(optional = false) @JoinColumn(name = "diem_id") Diem diem;
    @Column(nullable = false) String nhom;
    @Column(name = "thu_tu", nullable = false) int thuTu;
}

@Entity(name = "TourV2BangGiaND")
@Table(name = "v2_tour_bang_gia_nd")
class TourV2BangGiaND {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "tour_id") TourV2 tour;
    @Column(name = "tieu_de", nullable = false) String tieuDe;
    @Column(name = "mo_ta") String moTa;
    @Column(name = "noi_dung", nullable = false) String noiDung;
    @Column(name = "thu_tu", nullable = false) int thuTu;
}

@Entity(name = "TourV2Addon")
@Table(name = "v2_tour_addon")
class TourV2Addon {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "tour_id") TourV2 tour;
    @ManyToOne(optional = false) @JoinColumn(name = "dich_vu_id") DichVu dichVu;
    @ManyToOne(optional = false) @JoinColumn(name = "bang_gia_id") BangGia bangGia;
}

// Vòng 18 (AC-78): đúng MỘT cặp (khachSan + khachSanPhong) hoặc (nhaHang + nhaHangMon). Giá KHÔNG lưu ở đây — đọc từ dòng phòng/món.
@Entity(name = "TourV2LuuTru")
@Table(name = "v2_tour_addon_luu_tru")
class TourV2LuuTru {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "tour_id") TourV2 tour;
    @ManyToOne @JoinColumn(name = "khach_san_id") KhachSan khachSan;
    @ManyToOne @JoinColumn(name = "khach_san_phong_id") KhachSanPhong khachSanPhong;
    @ManyToOne @JoinColumn(name = "nha_hang_id") NhaHang nhaHang;
    @ManyToOne @JoinColumn(name = "nha_hang_mon_id") NhaHangMon nhaHangMon;
}
