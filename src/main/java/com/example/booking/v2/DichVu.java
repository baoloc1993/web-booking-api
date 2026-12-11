package com.example.booking.v2;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

// CMS v2 (vòng 14, AC-55) — danh mục dịch vụ dùng chung. Bảng v2_dich_vu, KHÔNG liên quan v1.
// Field package-private: cả gói v2 là một khối tách biệt, không ai ngoài gói này chạm vào.
@Entity
@Table(name = "v2_dich_vu")
class DichVu {
    @Id @GeneratedValue UUID id;
    @Version long version;
    @Column(nullable = false) String ma;
    @Column(nullable = false) String ten;
    @Column(name = "trang_thai", nullable = false) String trangThai;
    @Column(name = "tao_luc", nullable = false, insertable = false, updatable = false) OffsetDateTime taoLuc;
}
