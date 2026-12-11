package com.example.booking.opentour;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "diem_den")
public class DestinationEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "thu_tu", nullable = false)
    private Integer thuTu;

    @Column(name = "thanh_pho", nullable = false)
    private String thanhPho;

    @Column(name = "so_tour", nullable = false)
    private String soTour;

    @Column(name = "vung", nullable = false)
    private String vung;

    @Column(name = "anh_url", nullable = false)
    private String anhUrl;

    @Column(name = "slug", nullable = false)
    private String slug;

    // Bài viết chi tiết điểm đến — mỗi dòng một đoạn văn (cùng quy ước với
    // BangGiaMucEntity.noiDungDoanVan).
    @Column(name = "noi_dung")
    private String noiDung;

    public UUID getId() { return id; }
    public Integer getThuTu() { return thuTu; }
    public void setThuTu(Integer thuTu) { this.thuTu = thuTu; }
    public String getThanhPho() { return thanhPho; }
    public void setThanhPho(String thanhPho) { this.thanhPho = thanhPho; }
    public String getSoTour() { return soTour; }
    public void setSoTour(String soTour) { this.soTour = soTour; }
    public String getVung() { return vung; }
    public void setVung(String vung) { this.vung = vung; }
    public String getAnhUrl() { return anhUrl; }
    public void setAnhUrl(String anhUrl) { this.anhUrl = anhUrl; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getNoiDung() { return noiDung; }
    public void setNoiDung(String noiDung) { this.noiDung = noiDung; }
}
