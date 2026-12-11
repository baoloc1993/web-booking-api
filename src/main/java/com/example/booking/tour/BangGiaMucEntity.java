package com.example.booking.tour;

import jakarta.persistence.*;
import java.util.UUID;

// Thay cho BangGiaEntity (3 cột cố định) — mỗi mục bảng giá giờ có tiêu đề + mô tả
// riêng, khớp MucBangGia[] mà FE mock ở mockBooking.ts (tab "Bảng giá" cần hiển thị
// mô tả cho từng mục, không chỉ 3 khối cố định). Xem migration V7.
@Entity
@Table(name = "bang_gia_muc")
public class BangGiaMucEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tour_id", nullable = false)
    private TourEntity tour;

    @Column(name = "thu_tu", nullable = false)
    private Integer thuTu;

    @Column(name = "tieu_de", nullable = false)
    private String tieuDe;

    @Column(name = "noi_dung_tieu_de", nullable = false)
    private String noiDungTieuDe;

    @Column(name = "noi_dung_doan_van", nullable = false, columnDefinition = "text")
    private String noiDungDoanVan;

    public UUID getId() { return id; }
    public void setTour(TourEntity tour) { this.tour = tour; }
    public Integer getThuTu() { return thuTu; }
    public void setThuTu(Integer thuTu) { this.thuTu = thuTu; }
    public String getTieuDe() { return tieuDe; }
    public void setTieuDe(String tieuDe) { this.tieuDe = tieuDe; }
    public String getNoiDungTieuDe() { return noiDungTieuDe; }
    public void setNoiDungTieuDe(String noiDungTieuDe) { this.noiDungTieuDe = noiDungTieuDe; }
    public String getNoiDungDoanVan() { return noiDungDoanVan; }
    public void setNoiDungDoanVan(String noiDungDoanVan) { this.noiDungDoanVan = noiDungDoanVan; }
}
