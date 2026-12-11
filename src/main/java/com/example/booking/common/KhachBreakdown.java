package com.example.booking.common;

import com.example.booking.tour.NgayLichTrinhEntity;
import com.example.booking.tour.TourEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Vòng 11 (AC-44/AC-45, context/ARCHITECTURE.md §6) — "số khách" tách thành 3 loại
 * (Người lớn / Trẻ em / Trẻ ≤2t) + tính tổng tiền theo giá từng loại.
 *
 * Dùng CHUNG cho POST /api/dat-tour-tuy-chinh (vòng 2) và POST /api/don-hang (vòng 6) —
 * một nguồn sự thật cho ràng buộc, để hai luồng không lệch nhau (STATE.md §Challenge log
 * 2026-09-02).
 *
 * Chấp nhận cả payload CŨ chỉ có `soKhach` (coi hết là người lớn — backward-compat,
 * BACKWARD-COMPATIBILITY-CHECKLIST.md §1a: chưa xác nhận hết client cũ khi deploy).
 *
 * Ràng buộc (DECISIONS.md 2026-09-02): người lớn ≥ 1 (trẻ không đi một mình);
 * người lớn + trẻ em ≤ 20; trẻ ≤2t ≥ 0 và KHÔNG tính vào trần 20.
 */
public record KhachBreakdown(int soNguoiLon, int soTreEm, int soTreDuoi2) {

    public static final int TONG_TOI_DA = 20;

    public static KhachBreakdown tu(Integer soNguoiLon, Integer soTreEm, Integer soTreDuoi2, Integer soKhachCu) {
        int nl = soNguoiLon != null ? soNguoiLon : (soKhachCu != null ? soKhachCu : 0);
        int te = soTreEm != null ? soTreEm : 0;
        int td = soTreDuoi2 != null ? soTreDuoi2 : 0;
        if (te < 0 || td < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số khách không được âm");
        }
        if (nl < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần ít nhất 1 người lớn");
        }
        if (nl + te > TONG_TOI_DA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tổng người lớn + trẻ em tối đa " + TONG_TOI_DA
                            + " cho một yêu cầu — nhóm lớn hơn vui lòng liên hệ trực tiếp");
        }
        return new KhachBreakdown(nl, te, td);
    }

    public int tong() {
        return soNguoiLon + soTreEm + soTreDuoi2;
    }

    /** Tổng tiền = Σ(số lượng loại × giá loại của tour), giá trẻ em/≤2t dùng giá hiệu lực
     *  (tour cũ chưa nhập → mặc định ở TourEntity). Backend tính lại, không tin frontend. */
    public BigDecimal tongGia(TourEntity tour) {
        return tour.giaNguoiLon().multiply(BigDecimal.valueOf(soNguoiLon))
                .add(tour.giaTreEmHieuLuc().multiply(BigDecimal.valueOf(soTreEm)))
                .add(tour.giaTreDuoi2HieuLuc().multiply(BigDecimal.valueOf(soTreDuoi2)));
    }

    /** Vòng 13 (AC-53, "Tùy chỉnh tour" demo tạm) — khách chọn "điểm kết thúc" (đi ít ngày
     *  hơn lịch trình gốc) → tổng tiền tính theo TỶ LỆ số ngày thực đi trên số ngày gốc của
     *  tour, làm tròn VND (không xu lẻ). {@code soNgayThucTe == soNgayGoc} (đi hết tour) cho
     *  kết quả y hệt {@link #tongGia(TourEntity)}.
     *
     *  {@code Tour.soNgay} là field nhập tay ở form admin, độc lập với số dòng
     *  {@code NgayLichTrinh} thật — nếu hai bên lệch (dữ liệu nhập sai), khách đi hết mọi
     *  ngày lịch trình có thể ra {@code soNgayThucTe > soNgay}. Chặn ở {@code >=} thay vì
     *  {@code ==} để tỷ lệ không bao giờ vượt 1 (không tính phí cao hơn giá trọn gói). */
    public BigDecimal tongGia(TourEntity tour, int soNgayThucTe) {
        if (soNgayThucTe >= tour.getSoNgay()) {
            return tongGia(tour);
        }
        BigDecimal tyLe = BigDecimal.valueOf(soNgayThucTe)
                .divide(BigDecimal.valueOf(tour.getSoNgay()), 6, RoundingMode.HALF_UP);
        return tongGia(tour).multiply(tyLe).setScale(0, RoundingMode.HALF_UP);
    }

    /** Số ngày thực tế khách đi = khoảng cách (điểm tham gia → điểm kết thúc) trong lịch
     *  trình, theo {@code thuTuNgay}. {@code ketThuc == null} → đi hết tour (mặc định). */
    public static int soNgayThucTe(NgayLichTrinhEntity batDau, NgayLichTrinhEntity ketThuc, int soNgayGoc) {
        if (ketThuc == null) {
            return soNgayGoc;
        }
        if (!Objects.equals(ketThuc.getTour().getId(), batDau.getTour().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Điểm kết thúc không thuộc tour này");
        }
        if (ketThuc.getThuTuNgay() < batDau.getThuTuNgay()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Điểm kết thúc phải cùng ngày hoặc sau điểm tham gia");
        }
        return ketThuc.getThuTuNgay() - batDau.getThuTuNgay() + 1;
    }
}
