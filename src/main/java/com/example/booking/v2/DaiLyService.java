package com.example.booking.v2;

import com.example.booking.v2.BookingDto.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

// CMS v2 (vòng 24, AC-109) — hồ sơ đại lý. Tỷ lệ chiết khấu bỏ trống → lấy mức theo hạng ở Cấu hình; Cấu hình tắt
// "tỷ lệ riêng" → tỷ lệ luôn bằng mức theo hạng (ô bị khoá ở màn hình). Công nợ tính khi đọc từ booking.
@Service
@Transactional
class DaiLyService {

    private static final Set<String> TT = Set.of("hoat_dong", "ngung");

    private final DaiLyRepository repo;
    private final BookingRepository bookingRepo;
    private final CauHinhDaiLyService cauHinh;

    DaiLyService(DaiLyRepository repo, BookingRepository bookingRepo, CauHinhDaiLyService cauHinh) {
        this.repo = repo;
        this.bookingRepo = bookingRepo;
        this.cauHinh = cauHinh;
    }

    @Transactional(readOnly = true)
    List<DaiLyRes> danhSach() {
        var theoDaiLy = bookingRepo.findByDaiLyIdIsNotNull().stream().collect(Collectors.groupingBy(b -> b.daiLy.id));
        return repo.findAllByOrderByTaoLucDesc().stream().map(d -> res(d, theoDaiLy.getOrDefault(d.id, List.of()))).toList();
    }

    @Transactional(readOnly = true)
    DaiLyRes chiTiet(UUID id) {
        var d = tim(id);
        return res(d, bookingRepo.findByDaiLyIdIsNotNull().stream().filter(b -> b.daiLy.id.equals(id)).toList());
    }

    DaiLyRes themMoi(DaiLyRequest req) {
        var d = new DaiLy();
        gan(d, req);
        return luu(d);
    }

    DaiLyRes capNhat(UUID id, DaiLyRequest req) {
        var d = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("đại lý này"));
        V2Support.khoa(req.version(), d.version);
        gan(d, req);
        return luu(d);
    }

    DaiLyRes doiTrangThai(UUID id, String trangThai, Long version) {
        if (!TT.contains(trangThai)) throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Trạng thái không hợp lệ");
        var d = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("đại lý này"));
        V2Support.khoa(version, d.version);
        d.trangThai = trangThai;
        return luu(d);
    }

    // Đại lý đã có booking: giữ lịch sử công nợ → không xoá, chỉ Ngừng
    void xoa(UUID id) {
        var d = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("đại lý này"));
        V2Support.chanNeuDangDung(V2Support.liet(bookingRepo.countByDaiLyId(id), "booking"), "đại lý này");
        V2Support.xoaCoFk(repo, d);
    }

    private DaiLyRes luu(DaiLy d) {
        try {
            var luu = repo.saveAndFlush(d);
            return res(luu, luu.id == null ? List.of() : bookingRepo.findByDaiLyIdIsNotNull().stream().filter(b -> b.daiLy.id.equals(luu.id)).toList());
        } catch (DataIntegrityViolationException e) {
            if (String.valueOf(e.getMostSpecificCause().getMessage()).contains("v2_dai_ly_ma_uq")) throw maTrung(d.ma);
            throw e;
        } catch (ObjectOptimisticLockingFailureException e) {
            throw V2Support.lechPhienBan();
        }
    }

    private static org.springframework.web.server.ResponseStatusException maTrung(String ma) {
        return V2Support.loi(HttpStatus.CONFLICT, "ma", "Mã đại lý \"" + ma + "\" đã có, hãy chọn mã khác");
    }

    // Kiểm hết TRƯỚC khi gán field (exists tự flush entity dirty — bài học dogfood vòng 15)
    private void gan(DaiLy d, DaiLyRequest req) {
        for (var p : new String[][]{{"ma", req.ma()}, {"ten", req.ten()}, {"maSoThue", req.maSoThue()}, {"nguoiDaiDien", req.nguoiDaiDien()},
                {"thiTruong", req.thiTruong()}, {"soDienThoai", req.soDienThoai()}, {"email", req.email()}, {"diaChi", req.diaChi()},
                {"ghiChu", req.ghiChu()}}) {
            V2Support.sach(p[0], p[1]);
        }
        if (!V2Support.coChuHienThi(req.ten())) throw V2Support.loi(HttpStatus.BAD_REQUEST, "ten", "Tên đại lý là bắt buộc");
        if (!V2Support.coChuHienThi(req.nguoiDaiDien())) throw V2Support.loi(HttpStatus.BAD_REQUEST, "nguoiDaiDien", "Người đại diện là bắt buộc");
        var ma = req.ma().trim().toUpperCase();
        if (ma.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "ma", "Mã đại lý là bắt buộc");
        if (!ma.matches("^[A-Z0-9_-]{1,50}$")) throw V2Support.loi(HttpStatus.BAD_REQUEST, "ma", "Mã chỉ gồm chữ A–Z, số 0–9, dấu gạch dưới và gạch ngang");
        boolean trung = d.id == null ? repo.existsByMaIgnoreCase(ma) : repo.existsByMaIgnoreCaseAndIdNot(ma, d.id);
        if (trung) throw maTrung(ma);

        var ch = cauHinh.hienHanh();
        var theoHang = CauHinhDaiLyService.tyLeTheoHang(ch, req.hang());
        BigDecimal tyLe;
        if (!ch.chietKhau().choPhepRieng() || req.tyLeChietKhau() == null) {
            tyLe = theoHang;
        } else {
            tyLe = CauHinhDaiLyService.phanTram("tyLeChietKhau", req.tyLeChietKhau());
        }
        long hanMuc = req.hanMucCongNo() == null ? 0 : V2Support.giaHopLe("hanMucCongNo", req.hanMucCongNo(), 0);
        int thoiHan = V2Support.nguyenTrongMien("thoiHanThanhToan", req.thoiHanThanhToan(), 0, 3650, "Thời hạn thanh toán", 15);

        d.ma = ma;
        d.ten = req.ten().trim();
        d.hang = req.hang();
        d.maSoThue = V2Support.trimHoacNull(req.maSoThue());
        d.nguoiDaiDien = req.nguoiDaiDien().trim();
        d.thiTruong = req.thiTruong().trim();
        d.soDienThoai = req.soDienThoai().trim();
        d.email = req.email().trim();
        d.diaChi = req.diaChi().trim();
        d.tyLeChietKhau = tyLe.setScale(2, RoundingMode.HALF_UP);
        d.hanMucCongNo = hanMuc;
        d.thoiHanThanhToan = thoiHan;
        d.ghiChu = V2Support.trimHoacNull(req.ghiChu());
        d.trangThai = req.trangThai();
    }

    private DaiLy tim(UUID id) {
        return repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("đại lý này"));
    }

    // Công nợ = tổng còn phải thu của booking chưa huỷ, chưa thanh toán đủ/hoàn tiền; "quá hạn" dùng chung định nghĩa với Booking
    static DaiLyRes res(DaiLy d, List<Booking> bookings) {
        long congNo = 0;
        int quaHan = 0;
        for (var b : bookings) {
            if (!BookingService.conNo(b)) continue;
            congNo += b.tongThanhToan;
            if (BookingService.quaHan(b)) quaHan++;
        }
        return new DaiLyRes(d.id, d.ma, d.ten, d.hang, d.maSoThue, d.nguoiDaiDien, d.thiTruong, d.soDienThoai, d.email, d.diaChi,
                BookingService.gon(d.tyLeChietKhau), d.hanMucCongNo, d.thoiHanThanhToan, d.ghiChu, d.trangThai, congNo, quaHan,
                bookings.size(), d.version);
    }
}
