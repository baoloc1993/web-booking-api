package com.example.booking.v2;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

// CMS v2 (vòng 14, AC-58) — kho điểm dùng chung, bảng v2_diem. loai_diem = trung_chuyen chính
// là HUB của mô hình Open Tour, không có field riêng.
@Entity
@Table(name = "v2_diem")
class Diem {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable = false) String ma;
    @Column(nullable = false) String ten;
    @Column(name = "loai_diem", nullable = false) String loaiDiem;
    @Column(name = "quoc_gia", nullable = false) String quocGia;
    @Column(name = "thanh_pho", nullable = false) String thanhPho;
    @Column(name = "dia_chi") String diaChi;
    @Column(name = "vi_do") BigDecimal viDo;
    @Column(name = "kinh_do") BigDecimal kinhDo;
    @Column(name = "mo_ta") String moTa;
    @Column(name = "anh_bia_url") String anhBiaUrl;
    @Column(name = "gia_tu") BigDecimal giaTu;
    @Column(name = "gia_den") BigDecimal giaDen;
    @Column(name = "trang_thai", nullable = false) String trangThai;
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;
}
