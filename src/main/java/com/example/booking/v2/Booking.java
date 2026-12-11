package com.example.booking.v2;

import com.example.booking.donhang.DonHangEntity;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 24, AC-111..AC-114) — booking, bảng v2_booking. Hai hình thức: theo lịch trình Tour (tour + ngày khởi hành)
// hoặc một đoạn trên Tuyến & Nốt (nốt + ngày đi + điểm lên/xuống + khoảng thứ tự chặng chụp lúc đặt).
// Đơn web v2 (vòng 23) sinh một booking nguồn "khach_tu_dat" trỏ don_hang_id — không đồng bộ ngược sang đơn v1.
@Entity
@Table(name = "v2_booking")
class Booking {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable = false, updatable = false) String ma;
    @Column(nullable = false) String nguon;
    @ManyToOne @JoinColumn(name = "dai_ly_id") DaiLy daiLy;
    @Column(nullable = false) String kenh;
    @Column(name = "hinh_thuc", nullable = false) String hinhThuc;
    @ManyToOne @JoinColumn(name = "tour_v2_id") TourV2 tour;
    @Column(name = "ngay_khoi_hanh") LocalDate ngayKhoiHanh;
    @ManyToOne @JoinColumn(name = "tuyen_id") Tuyen tuyen;
    @ManyToOne @JoinColumn(name = "not_id") Not not;
    @Column(name = "ngay_di") LocalDate ngayDi;
    @ManyToOne @JoinColumn(name = "diem_len_id") Diem diemLen;
    @ManyToOne @JoinColumn(name = "diem_xuong_id") Diem diemXuong;
    @Column(name = "chang_tu") Integer changTu;
    @Column(name = "chang_den") Integer changDen;
    @Column(name = "nguoi_dat_ten", nullable = false) String nguoiDatTen;
    @Column(name = "nguoi_dat_sdt", nullable = false) String nguoiDatSdt;
    @Column(name = "nguoi_dat_email") String nguoiDatEmail;
    @Column(name = "tong_goc", nullable = false) long tongGoc;
    @Column(name = "phu_thu", nullable = false) long phuThu;
    @Column(name = "chiet_khau_pt", nullable = false) BigDecimal chietKhauPt = BigDecimal.ZERO;
    @Column(name = "ma_khuyen_mai") String maKhuyenMai;
    @Column(name = "tong_thanh_toan", nullable = false) long tongThanhToan;
    @Column(name = "han_thanh_toan") LocalDate hanThanhToan;
    @Column(name = "phuong_thuc") String phuongThuc;
    @Column(name = "trang_thai_tt", nullable = false) String trangThaiTt = "chua";
    @Column(name = "trang_thai", nullable = false) String trangThai = "giu_cho";
    @Column(name = "phi_huy") Long phiHuy;
    @Column(name = "da_chot_ck_thanh_toan", nullable = false) boolean daChotCkThanhToan;
    @Column(name = "ghi_chu") String ghiChu;
    @Column(name = "nhat_ky") String nhatKy;
    @OneToOne @JoinColumn(name = "don_hang_id") DonHangEntity donHang;
    @Column(name = "khoa_chong_trung") UUID khoaChongTrung;
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("thuTu")
    List<BookingKhach> khach = new ArrayList<>();

    // "Ngày khởi hành" dùng cho mọi phép tính theo ngày: Tour → ngày khởi hành, Đoạn → ngày đi (challenge V vòng 24)
    LocalDate ngayChay() {
        return "doan".equals(hinhThuc) ? ngayDi : ngayKhoiHanh;
    }

    // Người lớn + trẻ em ghế riêng chiếm ghế; trẻ em không ghế và em bé thì không
    int soGheChiem() {
        return (int) khach.stream().filter(k -> "nguoi_lon".equals(k.loaiGia) || "tre_em_ghe".equals(k.loaiGia)).count();
    }
}

@Entity(name = "BookingKhach")
@Table(name = "v2_booking_khach")
class BookingKhach {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "booking_id") Booking booking;
    @Column(name = "thu_tu", nullable = false) int thuTu;
    @Column(name = "ho_ten", nullable = false) String hoTen;
    @Column(name = "ngay_sinh") LocalDate ngaySinh;
    @Column(name = "gioi_tinh") String gioiTinh;
    @Column(name = "loai_gia", nullable = false) String loaiGia;
    @Column(name = "so_dien_thoai") String soDienThoai;
    @Column(name = "ho_chieu") String hoChieu;
    @Column(name = "yeu_cau") String yeuCau;
}
