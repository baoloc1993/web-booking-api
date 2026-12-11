package com.example.booking.tour;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "moc_gio")
public class MocGioEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ngay_lich_trinh_id", nullable = false)
    private NgayLichTrinhEntity ngayLichTrinh;

    @Column(name = "thu_tu_moc", nullable = false)
    private Integer thuTuMoc;

    @Column(name = "gio", nullable = false)
    private String gio;

    @Column(name = "hoat_dong", nullable = false, columnDefinition = "text")
    private String hoatDong;

    @Column(name = "ghi_chu", columnDefinition = "text")
    private String ghiChu;

    public UUID getId() { return id; }
    public void setNgayLichTrinh(NgayLichTrinhEntity ngayLichTrinh) { this.ngayLichTrinh = ngayLichTrinh; }
    public Integer getThuTuMoc() { return thuTuMoc; }
    public void setThuTuMoc(Integer thuTuMoc) { this.thuTuMoc = thuTuMoc; }
    public String getGio() { return gio; }
    public void setGio(String gio) { this.gio = gio; }
    public String getHoatDong() { return hoatDong; }
    public void setHoatDong(String hoatDong) { this.hoatDong = hoatDong; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
}
