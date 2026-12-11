package com.example.booking.dattourtuychinh;

import com.example.booking.tour.NgayLichTrinhEntity;
import com.example.booking.tour.TourEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "yeu_cau_dat_tour_tuy_chinh")
public class YeuCauDatTourTuyChinhEntity {

    @Id
    @GeneratedValue
    private UUID id;

    // Vòng 23 (V25): null khi đơn đặt trên Tour v2 — đúng một trong tour_id / tour_v2_id (CHECK ở DB).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tour_id")
    private TourEntity tour;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ngay_lich_trinh_id")
    private NgayLichTrinhEntity ngayLichTrinh;

    // Vòng 23 (AC-105) — đơn trên Tour v2. Chỉ lưu UUID: entity v2 là package-private của module v2,
    // và hai cột chặng cố ý KHÔNG có FK (CMS thay toàn bộ dòng chặng mỗi lần lưu — V25).
    @Column(name = "tour_v2_id")
    private UUID tourV2Id;

    @Column(name = "tour_chang_dau_id")
    private UUID tourChangDauId;

    @Column(name = "tour_chang_cuoi_id")
    private UUID tourChangCuoiId;

    // Chụp lúc đặt (chỉ đơn v2): lịch trình Tour v2 có thể bị sửa sau đó.
    @Column(name = "so_ngay_thuc_te")
    private Integer soNgayThucTe;

    // Vòng 13 (AC-53, "Tùy chỉnh tour" demo tạm) — điểm kết thúc (ngày cuối cùng khách
    // tham gia), NULL = đi hết tour (hành vi cũ, giữ tương thích ngược).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ngay_ket_thuc_id")
    private NgayLichTrinhEntity ngayKetThuc;

    @Column(name = "ngay_khoi_hanh", nullable = false)
    private LocalDate ngayKhoiHanh;

    // Vòng 11 (AC-45): so_khach GIỮ = tổng 3 loại (mọi chỗ đọc so_khach vẫn chạy —
    // BACKWARD-COMPATIBILITY-CHECKLIST.md §1b). Breakdown thêm 3 cột, đơn cũ backfill
    // so_nguoi_lon = so_khach (V17).
    @Column(name = "so_khach", nullable = false)
    private Integer soKhach;

    @Column(name = "so_nguoi_lon", nullable = false)
    private Integer soNguoiLon;

    @Column(name = "so_tre_em", nullable = false)
    private Integer soTreEm;

    @Column(name = "so_tre_duoi_2", nullable = false)
    private Integer soTreDuoi2;

    @Column(name = "tong_gia", nullable = false)
    private BigDecimal tongGia;

    @Column(name = "tao_luc", nullable = false)
    private LocalDateTime taoLuc;

    public UUID getId() { return id; }
    public TourEntity getTour() { return tour; }
    public void setTour(TourEntity tour) { this.tour = tour; }
    public NgayLichTrinhEntity getNgayLichTrinh() { return ngayLichTrinh; }
    public void setNgayLichTrinh(NgayLichTrinhEntity ngayLichTrinh) { this.ngayLichTrinh = ngayLichTrinh; }
    public NgayLichTrinhEntity getNgayKetThuc() { return ngayKetThuc; }
    public void setNgayKetThuc(NgayLichTrinhEntity ngayKetThuc) { this.ngayKetThuc = ngayKetThuc; }
    public UUID getTourV2Id() { return tourV2Id; }
    public void setTourV2Id(UUID tourV2Id) { this.tourV2Id = tourV2Id; }
    public UUID getTourChangDauId() { return tourChangDauId; }
    public void setTourChangDauId(UUID tourChangDauId) { this.tourChangDauId = tourChangDauId; }
    public UUID getTourChangCuoiId() { return tourChangCuoiId; }
    public void setTourChangCuoiId(UUID tourChangCuoiId) { this.tourChangCuoiId = tourChangCuoiId; }
    public Integer getSoNgayThucTe() { return soNgayThucTe; }
    public void setSoNgayThucTe(Integer soNgayThucTe) { this.soNgayThucTe = soNgayThucTe; }
    public LocalDate getNgayKhoiHanh() { return ngayKhoiHanh; }
    public void setNgayKhoiHanh(LocalDate ngayKhoiHanh) { this.ngayKhoiHanh = ngayKhoiHanh; }
    public Integer getSoKhach() { return soKhach; }
    public void setSoKhach(Integer soKhach) { this.soKhach = soKhach; }
    public Integer getSoNguoiLon() { return soNguoiLon; }
    public void setSoNguoiLon(Integer soNguoiLon) { this.soNguoiLon = soNguoiLon; }
    public Integer getSoTreEm() { return soTreEm; }
    public void setSoTreEm(Integer soTreEm) { this.soTreEm = soTreEm; }
    public Integer getSoTreDuoi2() { return soTreDuoi2; }
    public void setSoTreDuoi2(Integer soTreDuoi2) { this.soTreDuoi2 = soTreDuoi2; }
    public BigDecimal getTongGia() { return tongGia; }
    public void setTongGia(BigDecimal tongGia) { this.tongGia = tongGia; }
    public LocalDateTime getTaoLuc() { return taoLuc; }
    public void setTaoLuc(LocalDateTime taoLuc) { this.taoLuc = taoLuc; }
}
