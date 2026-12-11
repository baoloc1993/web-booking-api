package com.example.booking.tour;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "ngay_lich_trinh")
public class NgayLichTrinhEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tour_id", nullable = false)
    private TourEntity tour;

    @Column(name = "thu_tu_ngay", nullable = false)
    private Integer thuTuNgay;

    @Column(name = "tieu_de", nullable = false)
    private String tieuDe;

    @Column(name = "anh_url")
    private String anhUrl;

    @OneToMany(mappedBy = "ngayLichTrinh", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("thuTuMoc ASC")
    private List<MocGioEntity> mocGio = new ArrayList<>();

    public UUID getId() { return id; }
    public TourEntity getTour() { return tour; }
    public void setTour(TourEntity tour) { this.tour = tour; }
    public Integer getThuTuNgay() { return thuTuNgay; }
    public void setThuTuNgay(Integer thuTuNgay) { this.thuTuNgay = thuTuNgay; }
    public String getTieuDe() { return tieuDe; }
    public void setTieuDe(String tieuDe) { this.tieuDe = tieuDe; }
    public String getAnhUrl() { return anhUrl; }
    public void setAnhUrl(String anhUrl) { this.anhUrl = anhUrl; }
    public List<MocGioEntity> getMocGio() { return mocGio; }
}
