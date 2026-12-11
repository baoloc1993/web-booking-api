package com.example.booking.tour;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "diem_dung")
public class DiemDungEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tour_id", nullable = false)
    private TourEntity tour;

    @Column(name = "thu_tu", nullable = false)
    private Integer thuTu;

    @Column(name = "ten", nullable = false)
    private String ten;

    @Column(name = "ma_quoc_gia", nullable = false)
    private String maQuocGia;

    public UUID getId() { return id; }
    public void setTour(TourEntity tour) { this.tour = tour; }
    public Integer getThuTu() { return thuTu; }
    public void setThuTu(Integer thuTu) { this.thuTu = thuTu; }
    public String getTen() { return ten; }
    public void setTen(String ten) { this.ten = ten; }
    public String getMaQuocGia() { return maQuocGia; }
    public void setMaQuocGia(String maQuocGia) { this.maQuocGia = maQuocGia; }
}
