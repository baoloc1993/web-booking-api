package com.example.booking.tour;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "diem_tham_quan")
public class DiemThamQuanEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tour_id", nullable = false)
    private TourEntity tour;

    @Column(name = "ten", nullable = false)
    private String ten;

    @Column(name = "mo_ta", columnDefinition = "text")
    private String moTa;

    @Column(name = "gia")
    private String gia;

    @Column(name = "anh_url")
    private String anhUrl;

    public UUID getId() { return id; }
    public void setTour(TourEntity tour) { this.tour = tour; }
    public String getTen() { return ten; }
    public void setTen(String ten) { this.ten = ten; }
    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }
    public String getGia() { return gia; }
    public void setGia(String gia) { this.gia = gia; }
    public String getAnhUrl() { return anhUrl; }
    public void setAnhUrl(String anhUrl) { this.anhUrl = anhUrl; }
}
