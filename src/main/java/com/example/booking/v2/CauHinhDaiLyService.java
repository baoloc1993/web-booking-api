package com.example.booking.v2;

import com.example.booking.v2.BookingDto.*;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

// CMS v2 (vòng 24, AC-110) — Cấu hình Đại lý: một dòng JSON 7 nhóm. Chưa có dòng → trả mặc định của bản thiết kế
// (intake/loops/l24 §3.2). Lỗi trả theo đường dẫn "<nhóm>.<ô>" để màn hình đánh dấu đúng tab.
@Service
@Transactional
class CauHinhDaiLyService {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    static final CauHinh MAC_DINH = new CauHinh(
            new ChietKhauCH(bd(15), bd(12), bd(7), true, "ve", "tao"),
            new GiuChoCH(bd(7), bd(8), bd(22), "tu_huy", true),
            new HuyTourCH(bd(0), bd(30), bd(50), bd(100)),
            new KhoiHanhCH(bd(20), bd(7), true, false),
            new ThanhToanCH(bd(15), bd(14), bd(1), "ck_the"),
            new HoanTienCH(bd(7), bd(0), "goc", "admin"),
            new VanHanhCH(bd(7), "truoc_khoi_hanh", true, true, true));

    private final CauHinhDaiLyRepository repo;

    CauHinhDaiLyService(CauHinhDaiLyRepository repo) {
        this.repo = repo;
    }

    private static BigDecimal bd(long v) {
        return BigDecimal.valueOf(v);
    }

    @Transactional(readOnly = true)
    CauHinhRes doc() {
        return repo.findById(1).map(c -> new CauHinhRes(MAPPER.readValue(c.noiDung, CauHinh.class), false, c.version))
                .orElse(new CauHinhRes(MAC_DINH, true, -1));
    }

    // Booking dùng: cấu hình đang hiệu lực (mặc định khi chưa ai lưu)
    @Transactional(readOnly = true)
    CauHinh hienHanh() {
        return doc().cauHinh();
    }

    // Lần lưu đầu (chưa có dòng) gửi version -1 như GET trả về; từ đó khoá lạc quan như mọi thực thể v2
    CauHinhRes luu(CauHinhRequest req) {
        if (req.version() == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "version", "Thiếu số phiên bản, hãy tải lại trang");
        var c = req.cauHinh();
        kiem(c);
        var hienTai = repo.timVaKhoa();
        CauHinhDaiLy e;
        if (hienTai.isEmpty()) {
            if (req.version() != -1) throw V2Support.lechPhienBan();
            e = new CauHinhDaiLy();
            e.id = 1;
        } else {
            e = hienTai.get();
            if (req.version() < 0 && req.version() != -1) throw V2Support.loi(HttpStatus.BAD_REQUEST, "version", "Số phiên bản không hợp lệ, hãy tải lại trang");
            if (req.version() != e.version) throw V2Support.lechPhienBan();
        }
        e.noiDung = MAPPER.writeValueAsString(c);
        e.capNhatLuc = OffsetDateTime.now();
        try {
            var luu = repo.saveAndFlush(e);
            return new CauHinhRes(c, false, luu.version);
        } catch (ObjectOptimisticLockingFailureException | org.springframework.dao.DataIntegrityViolationException ex) {
            throw V2Support.lechPhienBan();   // hai người cùng lưu lần đầu: một bên thua ở PRIMARY KEY
        }
    }

    private static void kiem(CauHinh c) {
        var ck = c.chietKhau();
        phanTram("chietKhau.chienLuoc", ck.chienLuoc());
        phanTram("chietKhau.tieuChuan", ck.tieuChuan());
        phanTram("chietKhau.ctv", ck.ctv());
        var g = c.giuCho();
        V2Support.nguyenTrongMien("giuCho.soNgayToiDa", g.soNgayToiDa(), 0, 3650, "Số ngày", 0);
        V2Support.nguyenTrongMien("giuCho.soKhachToiDa", g.soKhachToiDa(), 1, 1000, "Số khách", 1);
        V2Support.nguyenTrongMien("giuCho.truocKhoiHanhToiThieu", g.truocKhoiHanhToiThieu(), 0, 3650, "Số ngày", 0);
        var h = c.huyTour();
        phanTram("huyTour.truoc30", h.truoc30());
        phanTram("huyTour.tu15Den29", h.tu15Den29());
        phanTram("huyTour.tu7Den14", h.tu7Den14());
        phanTram("huyTour.duoi7", h.duoi7());
        var k = c.khoiHanh();
        V2Support.nguyenTrongMien("khoiHanh.soKhachToiThieu", k.soKhachToiThieu(), 0, 10000, "Số khách", 0);
        V2Support.nguyenTrongMien("khoiHanh.chotTruoc", k.chotTruoc(), 0, 3650, "Số ngày", 0);
        var t = c.thanhToan();
        V2Support.nguyenTrongMien("thanhToan.hanTruocKhoiHanh", t.hanTruocKhoiHanh(), 0, 3650, "Số ngày", 0);
        V2Support.nguyenTrongMien("thanhToan.canNgayDuoi", t.canNgayDuoi(), 0, 3650, "Số ngày", 0);
        phanTram("thanhToan.laiCham", t.laiCham());
        var ht = c.hoanTien();
        V2Support.nguyenTrongMien("hoanTien.soNgayXuLy", ht.soNgayXuLy(), 0, 3650, "Số ngày", 0);
        V2Support.giaHopLe("hoanTien.phiXuLy", ht.phiXuLy(), 0);
        V2Support.nguyenTrongMien("vanHanh.hanBoSungNgaySinh", c.vanHanh().hanBoSungNgaySinh(), 0, 3650, "Số ngày", 0);
    }

    // Phần trăm 0–100, tối đa 2 chữ số thập phân
    static BigDecimal phanTram(String truong, BigDecimal v) {
        if (v == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, "Nhập phần trăm");
        if (v.stripTrailingZeros().scale() > 2) throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, "Tối đa 2 chữ số thập phân");
        if (v.signum() < 0 || v.compareTo(BigDecimal.valueOf(100)) > 0) throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, "Phải từ 0 đến 100");
        return v;
    }

    // Tỷ lệ mặc định theo phân hạng
    static BigDecimal tyLeTheoHang(CauHinh c, String hang) {
        return switch (hang) {
            case "chien_luoc" -> c.chietKhau().chienLuoc();
            case "ctv" -> c.chietKhau().ctv();
            default -> c.chietKhau().tieuChuan();
        };
    }
}
