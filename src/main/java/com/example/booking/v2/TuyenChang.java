package com.example.booking.v2;

import jakarta.persistence.*;
import java.util.UUID;

// CMS v2 (vòng 16, AC-66) — bảng nối có thứ tự Tuyến ↔ Chặng, bảng v2_tuyen_chang.
@Entity
@Table(name = "v2_tuyen_chang")
class TuyenChang {
    @Id @GeneratedValue UUID id;
    @ManyToOne(optional = false) @JoinColumn(name = "tuyen_id") Tuyen tuyen;
    @ManyToOne(optional = false) @JoinColumn(name = "chang_id") Chang chang;
    @Column(name = "thu_tu", nullable = false) int thuTu;
}
