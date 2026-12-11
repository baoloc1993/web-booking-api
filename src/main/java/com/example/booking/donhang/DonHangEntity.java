package com.example.booking.donhang;

import com.example.booking.dattourtuychinh.YeuCauDatTourTuyChinhEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

// Vòng 6 — đơn hàng thanh toán (context/PRD.md AC-27, ARCHITECTURE.md §6). 1-1 với
// YeuCauDatTourTuyChinh — đơn hàng luôn gắn đúng một yêu cầu đặt tour, cả hai tạo
// cùng lúc trong một transaction (DonHangService.taoDon), không tái sử dụng yêu cầu
// cũ cho đơn mới.
@Entity
@Table(name = "don_hang")
public class DonHangEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "ma_don", nullable = false, unique = true)
    private String maDon;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "yeu_cau_dat_tour_tuy_chinh_id", nullable = false, unique = true)
    private YeuCauDatTourTuyChinhEntity yeuCauDatTourTuyChinh;

    @Column(name = "phuong_thuc", nullable = false)
    private String phuongThuc;

    @Column(name = "loai_the")
    private String loaiThe;

    @Column(name = "noi_phat_hanh")
    private String noiPhatHanh;

    @Column(name = "phi", nullable = false)
    private BigDecimal phi;

    @Column(name = "tong_tien", nullable = false)
    private BigDecimal tongTien;

    @Column(name = "ho_ten", nullable = false)
    private String hoTen;

    @Column(name = "so_dien_thoai", nullable = false)
    private String soDienThoai;

    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "trang_thai", nullable = false)
    private String trangThai;

    @Column(name = "tao_luc", nullable = false)
    private LocalDateTime taoLuc;

    public UUID getId() { return id; }
    public String getMaDon() { return maDon; }
    public void setMaDon(String maDon) { this.maDon = maDon; }
    public YeuCauDatTourTuyChinhEntity getYeuCauDatTourTuyChinh() { return yeuCauDatTourTuyChinh; }
    public void setYeuCauDatTourTuyChinh(YeuCauDatTourTuyChinhEntity yeuCauDatTourTuyChinh) { this.yeuCauDatTourTuyChinh = yeuCauDatTourTuyChinh; }
    public String getPhuongThuc() { return phuongThuc; }
    public void setPhuongThuc(String phuongThuc) { this.phuongThuc = phuongThuc; }
    public String getLoaiThe() { return loaiThe; }
    public void setLoaiThe(String loaiThe) { this.loaiThe = loaiThe; }
    public String getNoiPhatHanh() { return noiPhatHanh; }
    public void setNoiPhatHanh(String noiPhatHanh) { this.noiPhatHanh = noiPhatHanh; }
    public BigDecimal getPhi() { return phi; }
    public void setPhi(BigDecimal phi) { this.phi = phi; }
    public BigDecimal getTongTien() { return tongTien; }
    public void setTongTien(BigDecimal tongTien) { this.tongTien = tongTien; }
    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = hoTen; }
    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String soDienThoai) { this.soDienThoai = soDienThoai; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }
    public LocalDateTime getTaoLuc() { return taoLuc; }
    public void setTaoLuc(LocalDateTime taoLuc) { this.taoLuc = taoLuc; }
}
