package com.example.booking.v2;

import jakarta.persistence.*;
import java.util.UUID;

// CMS v2 (vòng 14, AC-58) — gallery của Điểm, bảng v2_diem_anh. Xoá Diem thì DB cascade xoá ảnh.
@Entity
@Table(name = "v2_diem_anh")
class DiemAnh {
    @Id @GeneratedValue UUID id;
    @Column(name = "diem_id", nullable = false) UUID diemId;
    @Column(nullable = false) String url;
    @Column(name = "thu_tu", nullable = false) Integer thuTu;
}
