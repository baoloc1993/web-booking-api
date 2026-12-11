package com.example.booking.opentour;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "hero_slide")
public class HeroSlideEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "thu_tu", nullable = false)
    private Integer thuTu;

    @Column(name = "anh_url", nullable = false)
    private String anhUrl;

    @Column(name = "ten_anh", nullable = false)
    private String tenAnh;

    @Column(name = "trang_thai", nullable = false)
    private String trangThai;

    @Column(name = "nguoi_dang", nullable = false)
    private String nguoiDang;

    @Column(name = "ten", nullable = false)
    private String ten;

    @Column(name = "mo_ta", columnDefinition = "text")
    private String moTa;

    @Column(name = "lich_khoi_hanh")
    private String lichKhoiHanh;

    @Column(name = "gia_cap_doi")
    private Long giaCapDoi;

    @Column(name = "gia_ca_nhan")
    private Long giaCaNhan;

    @Column(name = "gia_tre_em")
    private Long giaTreEm;

    // Vòng 11 (AC-45) — dòng giá thứ 4 "Trẻ ≤2t" trên banner hero. Nullable (slide cũ
    // chưa nhập → frontend ẩn dòng đó).
    @Column(name = "gia_tre_duoi_2")
    private Long giaTreDuoi2;

    @Column(name = "ghi_chu", columnDefinition = "text")
    private String ghiChu;

    // Vòng 28 (AC-128/129): khoá lạc quan cho màn v2. Đổi vị trí KHÔNG đi qua entity (bulk UPDATE) nên không tăng số này.
    @Version
    private long version;

    public UUID getId() { return id; }
    public long getVersion() { return version; }
    public Integer getThuTu() { return thuTu; }
    public void setThuTu(Integer thuTu) { this.thuTu = thuTu; }
    public String getAnhUrl() { return anhUrl; }
    public void setAnhUrl(String anhUrl) { this.anhUrl = anhUrl; }
    public String getTenAnh() { return tenAnh; }
    public void setTenAnh(String tenAnh) { this.tenAnh = tenAnh; }
    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }
    public String getNguoiDang() { return nguoiDang; }
    public void setNguoiDang(String nguoiDang) { this.nguoiDang = nguoiDang; }
    public String getTen() { return ten; }
    public void setTen(String ten) { this.ten = ten; }
    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }
    public String getLichKhoiHanh() { return lichKhoiHanh; }
    public void setLichKhoiHanh(String lichKhoiHanh) { this.lichKhoiHanh = lichKhoiHanh; }
    public Long getGiaCapDoi() { return giaCapDoi; }
    public void setGiaCapDoi(Long giaCapDoi) { this.giaCapDoi = giaCapDoi; }
    public Long getGiaCaNhan() { return giaCaNhan; }
    public void setGiaCaNhan(Long giaCaNhan) { this.giaCaNhan = giaCaNhan; }
    public Long getGiaTreEm() { return giaTreEm; }
    public void setGiaTreEm(Long giaTreEm) { this.giaTreEm = giaTreEm; }
    public Long getGiaTreDuoi2() { return giaTreDuoi2; }
    public void setGiaTreDuoi2(Long giaTreDuoi2) { this.giaTreDuoi2 = giaTreDuoi2; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
}
