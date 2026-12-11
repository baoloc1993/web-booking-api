package com.example.booking.v2;

import com.example.booking.v2.TourDto.TuyChonRes;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Vòng 19 (AC-84c) — một transaction chỉ-đọc gom 7 danh mục cho wizard Tour, thay cho ~12 GET lẻ (429 khi mở liền nhiều lần).
// Dùng lại đúng hàm danhSach() của từng service nên mỗi mảng bằng hệt endpoint lẻ; một nguồn lỗi → cả response lỗi (không trả nửa vời).
@Service
@Transactional(readOnly = true)
class TuyChonService {

    private final DiemService diem;
    private final DichVuService dichVu;
    private final LoaiXeService loaiXe;
    private final BangGiaService bangGia;
    private final TuyenService tuyen;
    private final KhachSanService khachSan;
    private final NhaHangService nhaHang;

    TuyChonService(DiemService diem, DichVuService dichVu, LoaiXeService loaiXe, BangGiaService bangGia, TuyenService tuyen,
                   KhachSanService khachSan, NhaHangService nhaHang) {
        this.diem = diem;
        this.dichVu = dichVu;
        this.loaiXe = loaiXe;
        this.bangGia = bangGia;
        this.tuyen = tuyen;
        this.khachSan = khachSan;
        this.nhaHang = nhaHang;
    }

    TuyChonRes tatCa() {
        return new TuyChonRes(diem.danhSach(), dichVu.danhSach(), loaiXe.danhSach(), bangGia.danhSach(), tuyen.danhSach(),
                khachSan.danhSach(), nhaHang.danhSach());
    }
}
