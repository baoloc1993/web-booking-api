package com.example.booking.tour;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "tour")
public class TourEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "ten_tuyen", nullable = false)
    private String tenTuyen;

    @Column(name = "hanh_trinh", nullable = false)
    private String hanhTrinh;

    @Column(name = "so_ngay", nullable = false)
    private Integer soNgay;

    @Column(name = "so_dem", nullable = false)
    private Integer soDem;

    @Column(name = "diem_khoi_hanh", nullable = false)
    private String diemKhoiHanh;

    @Column(name = "diem_tham_gia")
    private String diemThamGia;

    @Column(name = "tan_suat_khoi_hanh", nullable = false)
    private String tanSuatKhoiHanh;

    @Column(name = "ngon_ngu_hdv", nullable = false)
    private String ngonNguHdv;

    @Column(name = "gia_co_ban_per_khach", nullable = false)
    private BigDecimal giaCoBanPerKhach;

    // Vòng 11 (AC-44) — giá theo loại khách. gia_co_ban_per_khach GIỮ vai "giá người lớn"
    // (DECISIONS.md 2026-09-02). Hai cột dưới nullable: tour cũ chưa nhập → getter hiệu lực
    // trả default (giá trẻ em = giá người lớn, giá trẻ ≤2t = 0). Default sống Ở ĐÂY để
    // TourService (hiển thị) và DonHangService/YeuCauDatTourTuyChinhService (tính tổng
    // authoritative) đọc CHUNG một nguồn — STATE.md §Challenge log 2026-09-02.
    @Column(name = "gia_tre_em")
    private BigDecimal giaTreEm;

    @Column(name = "gia_tre_duoi_2")
    private BigDecimal giaTreDuoi2;

    @Column(name = "anh_url")
    private String anhUrl;

    @Column(name = "banner_url")
    private String bannerUrl;

    @Column(name = "anh_hanh_trinh_url")
    private String anhHanhTrinhUrl;

    @Column(name = "youtube_url")
    private String youtubeUrl;

    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("thuTuNgay ASC")
    private List<NgayLichTrinhEntity> ngayLichTrinh = new ArrayList<>();

    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DiemThamQuanEntity> diemThamQuan = new ArrayList<>();

    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("thuTu ASC")
    private List<DiemDungEntity> diemDung = new ArrayList<>();

    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("thuTu ASC")
    private List<BangGiaMucEntity> bangGiaMuc = new ArrayList<>();

    public UUID getId() { return id; }
    public String getTenTuyen() { return tenTuyen; }
    public void setTenTuyen(String tenTuyen) { this.tenTuyen = tenTuyen; }
    public String getHanhTrinh() { return hanhTrinh; }
    public void setHanhTrinh(String hanhTrinh) { this.hanhTrinh = hanhTrinh; }
    public Integer getSoNgay() { return soNgay; }
    public void setSoNgay(Integer soNgay) { this.soNgay = soNgay; }
    public Integer getSoDem() { return soDem; }
    public void setSoDem(Integer soDem) { this.soDem = soDem; }
    public String getDiemKhoiHanh() { return diemKhoiHanh; }
    public void setDiemKhoiHanh(String diemKhoiHanh) { this.diemKhoiHanh = diemKhoiHanh; }
    public String getDiemThamGia() { return diemThamGia; }
    public void setDiemThamGia(String diemThamGia) { this.diemThamGia = diemThamGia; }
    public String getTanSuatKhoiHanh() { return tanSuatKhoiHanh; }
    public void setTanSuatKhoiHanh(String tanSuatKhoiHanh) { this.tanSuatKhoiHanh = tanSuatKhoiHanh; }
    public String getNgonNguHdv() { return ngonNguHdv; }
    public void setNgonNguHdv(String ngonNguHdv) { this.ngonNguHdv = ngonNguHdv; }
    public BigDecimal getGiaCoBanPerKhach() { return giaCoBanPerKhach; }
    public void setGiaCoBanPerKhach(BigDecimal giaCoBanPerKhach) { this.giaCoBanPerKhach = giaCoBanPerKhach; }
    public BigDecimal getGiaTreEm() { return giaTreEm; }
    public void setGiaTreEm(BigDecimal giaTreEm) { this.giaTreEm = giaTreEm; }
    public BigDecimal getGiaTreDuoi2() { return giaTreDuoi2; }
    public void setGiaTreDuoi2(BigDecimal giaTreDuoi2) { this.giaTreDuoi2 = giaTreDuoi2; }

    /** Giá người lớn = gia_co_ban_per_khach (vòng 11 chỉ đổi tên gọi, không đổi cột). */
    public BigDecimal giaNguoiLon() { return giaCoBanPerKhach; }

    /** Giá trẻ em hiệu lực — tour cũ chưa nhập (NULL) coi bằng giá người lớn (AC-44). */
    public BigDecimal giaTreEmHieuLuc() { return giaTreEm != null ? giaTreEm : giaCoBanPerKhach; }

    /** Giá trẻ ≤2t hiệu lực — tour cũ chưa nhập (NULL) coi bằng 0đ (AC-44). */
    public BigDecimal giaTreDuoi2HieuLuc() { return giaTreDuoi2 != null ? giaTreDuoi2 : BigDecimal.ZERO; }
    public String getAnhUrl() { return anhUrl; }
    public void setAnhUrl(String anhUrl) { this.anhUrl = anhUrl; }
    public String getBannerUrl() { return bannerUrl; }
    public void setBannerUrl(String bannerUrl) { this.bannerUrl = bannerUrl; }
    public String getAnhHanhTrinhUrl() { return anhHanhTrinhUrl; }
    public void setAnhHanhTrinhUrl(String anhHanhTrinhUrl) { this.anhHanhTrinhUrl = anhHanhTrinhUrl; }
    public String getYoutubeUrl() { return youtubeUrl; }
    public void setYoutubeUrl(String youtubeUrl) { this.youtubeUrl = youtubeUrl; }
    public List<NgayLichTrinhEntity> getNgayLichTrinh() { return ngayLichTrinh; }
    public List<DiemThamQuanEntity> getDiemThamQuan() { return diemThamQuan; }
    public List<DiemDungEntity> getDiemDung() { return diemDung; }
    public List<BangGiaMucEntity> getBangGiaMuc() { return bangGiaMuc; }
}
