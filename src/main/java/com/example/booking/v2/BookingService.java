package com.example.booking.v2;

import com.example.booking.donhang.DonHangEntity;
import com.example.booking.v2.BookingDto.*;
import com.example.booking.v2.TourDto.ThamChieu;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

// CMS v2 (vòng 24, AC-111..AC-114) — booking. Server tự tính "Tổng phải thanh toán" (không tin số client) và áp phần
// tính được của Cấu hình Đại lý: chiết khấu (hạng / tỷ lệ riêng / phạm vi / thời điểm chốt), giữ chỗ, hạn + phương thức
// thanh toán, phí huỷ, cảnh báo chưa đủ khách, lý do đổi chiết khấu, nhật ký. KHÔNG job tự động, KHÔNG email.
// Ca biên: context/ARCHITECTURE.md §6 khối "vòng 24".
@Service
@Transactional
class BookingService {

    static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final long TRAN_GIA = 10_000_000_000L;   // 10 tỷ đồng/booking — trần hợp lý, thấp hơn trần chung 1.000 tỷ của giá v2
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Map<String, String> NHAN_THU = Map.of("t2", "T2", "t3", "T3", "t4", "T4", "t5", "T5", "t6", "T6", "t7", "T7", "cn", "CN");

    private final BookingRepository repo;
    private final DaiLyRepository daiLyRepo;
    private final TourV2Repository tourRepo;
    private final TuyenRepository tuyenRepo;
    private final NotRepository notRepo;
    private final DiemRepository diemRepo;
    private final KhuyenMaiRepository khuyenMaiRepo;
    private final CauHinhDaiLyService cauHinh;
    private final EntityManager em;

    BookingService(BookingRepository repo, DaiLyRepository daiLyRepo, TourV2Repository tourRepo, TuyenRepository tuyenRepo,
                   NotRepository notRepo, DiemRepository diemRepo, KhuyenMaiRepository khuyenMaiRepo,
                   CauHinhDaiLyService cauHinh, EntityManager em) {
        this.repo = repo;
        this.daiLyRepo = daiLyRepo;
        this.tourRepo = tourRepo;
        this.tuyenRepo = tuyenRepo;
        this.notRepo = notRepo;
        this.diemRepo = diemRepo;
        this.khuyenMaiRepo = khuyenMaiRepo;
        this.cauHinh = cauHinh;
        this.em = em;
    }

    // ---------------------------------------------------------------- đọc

    record Loc(String q, String nguon, String hinhThuc, UUID daiLyId, String kenh, String trangThai, String trangThaiTt,
               LocalDate tuNgay, LocalDate denNgay) {}

    @Transactional(readOnly = true)
    List<BookingRes> danhSach(Loc loc) {
        var ch = cauHinh.hienHanh();
        var tatCa = repo.findAllByOrderByTaoLucDesc();
        var khachTheoTourNgay = khachTheoTourNgay(tatCa);
        var q = loc.q() == null ? "" : V2Support.boDau(loc.q().trim()).toLowerCase();
        return tatCa.stream()
                .filter(b -> loc.nguon() == null || loc.nguon().equals(b.nguon))
                .filter(b -> loc.hinhThuc() == null || loc.hinhThuc().equals(b.hinhThuc))
                .filter(b -> loc.daiLyId() == null || (b.daiLy != null && loc.daiLyId().equals(b.daiLy.id)))
                .filter(b -> loc.kenh() == null || loc.kenh().equals(b.kenh))
                .filter(b -> loc.trangThai() == null || loc.trangThai().equals(b.trangThai))
                .filter(b -> loc.trangThaiTt() == null || loc.trangThaiTt().equals(b.trangThaiTt))
                .filter(b -> loc.tuNgay() == null || (b.ngayChay() != null && !b.ngayChay().isBefore(loc.tuNgay())))
                .filter(b -> loc.denNgay() == null || (b.ngayChay() != null && !b.ngayChay().isAfter(loc.denNgay())))
                .filter(b -> q.isEmpty() || khop(b, q))
                .map(b -> res(b, ch, khachTheoTourNgay))
                .toList();
    }

    private static boolean khop(Booking b, String q) {
        var chu = new StringBuilder(b.ma).append(' ').append(b.nguoiDatTen);
        if (b.tour != null) chu.append(' ').append(b.tour.ten);
        if (b.tuyen != null) chu.append(' ').append(b.tuyen.ten);
        b.khach.forEach(k -> chu.append(' ').append(k.hoTen));
        return V2Support.boDau(chu.toString()).toLowerCase().contains(q);
    }

    @Transactional(readOnly = true)
    BookingRes chiTiet(UUID id) {
        var b = repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("booking này"));
        return res(b, cauHinh.hienHanh(), khachTheoTourNgay(repo.theoTourConHieuLuc()));
    }

    // Bốn thẻ thống kê: tính trên MỌI booking (không theo bộ lọc); tổng giá trị bỏ booking đã huỷ
    @Transactional(readOnly = true)
    ThongKe thongKe() {
        var ds = repo.findAll();
        long khachTuDat = ds.stream().filter(b -> "khach_tu_dat".equals(b.nguon)).count();
        long choXuLy = ds.stream().filter(b -> "giu_cho".equals(b.trangThai) || "cho_thanh_toan".equals(b.trangThai)).count();
        long daTt = ds.stream().filter(b -> "du".equals(b.trangThaiTt) && !"da_huy".equals(b.trangThai)).count();
        var quaHan = ds.stream().filter(BookingService::quaHan).toList();
        long tongGiaTri = ds.stream().filter(b -> !"da_huy".equals(b.trangThai)).mapToLong(b -> b.tongThanhToan).sum();
        return new ThongKe(ds.size(), khachTuDat, choXuLy, daTt, quaHan.stream().mapToLong(b -> b.tongThanhToan).sum(), quaHan.size(), tongGiaTri);
    }

    // Tổng tiền gốc gợi ý: Tour → bảng giá tour; Đoạn → cộng bảng giá các chặng đi qua. TE ghế + TE không ghế dùng giá trẻ em.
    @Transactional(readOnly = true)
    GoiYGia goiYGia(String hinhThuc, UUID tourId, UUID tuyenId, UUID diemLenId, UUID diemXuongId, int nl, int te, int eb) {
        if (nl < 0 || te < 0 || eb < 0 || (long) nl + te + eb > 100) throw V2Support.loi(HttpStatus.BAD_REQUEST, "khach", "Số khách không hợp lệ");
        if ("doan".equals(hinhThuc)) {
            var tuyen = tuyenRepo.findById(batBuoc("tuyenId", tuyenId)).orElseThrow(() -> V2Support.khongTimThay("tuyến này"));
            var doan = doan(tuyen, batBuoc("diemLenId", diemLenId), batBuoc("diemXuongId", diemXuongId));
            long tong = 0;
            for (int i = doan[0]; i <= doan[1]; i++) {
                var bg = tuyen.changs.get(i - 1).chang.bangGia;
                tong += bg.giaNl * nl + bg.giaTe * te + bg.giaEb * eb;
            }
            return new GoiYGia(tong);
        }
        var tour = tourRepo.findById(batBuoc("tourId", tourId)).orElseThrow(() -> V2Support.khongTimThay("tour này"));
        var bg = tour.bangGia;
        if (bg == null) return new GoiYGia(0);
        return new GoiYGia(bg.giaNl * nl + bg.giaTe * te + bg.giaEb * eb);
    }

    @Transactional(readOnly = true)
    ChoTrong choTrong(UUID tuyenId, UUID notId, LocalDate ngayDi, UUID diemLenId, UUID diemXuongId, UUID boQuaBookingId) {
        var tuyen = tuyenRepo.findById(batBuoc("tuyenId", tuyenId)).orElseThrow(() -> V2Support.khongTimThay("tuyến này"));
        var not = timNot(tuyen, batBuoc("notId", notId));
        kiemThuChay(not, batBuoc("ngayDi", ngayDi));
        var doan = doan(tuyen, batBuoc("diemLenId", diemLenId), batBuoc("diemXuongId", diemXuongId));
        int daDat = gheDaDat(not.id, ngayDi, doan[0], doan[1], boQuaBookingId);
        var changDiQua = new ArrayList<String>();
        for (int i = doan[0]; i <= doan[1]; i++) {
            var c = tuyen.changs.get(i - 1).chang;
            changDiQua.add(c.diemDi.ten + " → " + c.diemDen.ten);
        }
        return new ChoTrong(not.xe.soGhe, Math.max(0, not.xe.soGhe - daDat), changDiQua);
    }

    // ---------------------------------------------------------------- ghi

    record KetQua(BookingRes booking, boolean taoMoi) {}

    KetQua themMoi(BookingRequest req) {
        if (req.khoaChongTrung() != null) {
            var cu = repo.findByKhoaChongTrung(req.khoaChongTrung());
            if (cu.isPresent()) return new KetQua(chiTiet(cu.get().id), false);
        }
        var b = new Booking();
        b.khoaChongTrung = req.khoaChongTrung();
        gan(b, req, cauHinh.hienHanh(), null);
        b.ma = maMoi();
        return new KetQua(luu(b), true);
    }

    BookingRes capNhat(UUID id, BookingRequest req) {
        var b = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("booking này"));
        V2Support.khoa(req.version(), b.version);
        V2Support.epTangPhienBan(em, b);   // chỉ đổi danh sách khách thì cha không "dơ"
        var cu = new Cu(b.tongGoc, b.phuThu, b.chietKhauPt, b.maKhuyenMai, b.trangThai, b.trangThaiTt);
        gan(b, req, cauHinh.hienHanh(), cu);
        return luu(b);
    }

    private record Cu(long tongGoc, long phuThu, BigDecimal ck, String maKm, String trangThai, String trangThaiTt) {}

    // Đơn web v2 (vòng 23, PublicDonHangV2Service) → một booking "Khách tự đặt", CÙNG transaction với đơn
    void taoTuDonWeb(DonHangEntity don, TourV2 tour, LocalDate ngay, int nl, int te, int eb) {
        var b = new Booking();
        b.ma = maMoi();
        b.nguon = "khach_tu_dat";
        b.kenh = "cong_khach_hang";
        b.hinhThuc = "tour";
        b.tour = tour;
        b.ngayKhoiHanh = ngay;
        b.nguoiDatTen = don.getHoTen();
        b.nguoiDatSdt = don.getSoDienThoai();
        b.nguoiDatEmail = don.getEmail();
        long tong = don.getTongTien().setScale(0, RoundingMode.HALF_UP).longValueExact();
        b.tongGoc = tong;
        b.tongThanhToan = tong;
        b.trangThai = "cho_thanh_toan";
        b.donHang = don;
        int tongKhach = Math.max(1, nl + te + eb);
        for (int i = 1; i <= tongKhach; i++) {
            var k = new BookingKhach();
            k.booking = b;
            k.thuTu = i;
            k.hoTen = i == 1 ? don.getHoTen() : "Khách " + i;
            k.loaiGia = i <= nl ? "nguoi_lon" : i <= nl + te ? "tre_em_ghe" : "em_be";
            k.soDienThoai = i == 1 ? don.getSoDienThoai() : null;
            b.khach.add(k);
        }
        repo.saveAndFlush(b);
    }

    private String maMoi() {
        long so = ((Number) em.createNativeQuery("select nextval('v2_booking_seq')").getSingleResult()).longValue();
        return "OT-" + LocalDate.now(VN).format(DateTimeFormatter.ofPattern("yyMM")) + "-" + String.format("%04d", so);
    }

    private BookingRes luu(Booking b) {
        try {
            var luu = repo.saveAndFlush(b);
            return res(luu, cauHinh.hienHanh(), khachTheoTourNgay(repo.theoTourConHieuLuc()));
        } catch (DataIntegrityViolationException e) {
            var goc = String.valueOf(e.getMostSpecificCause().getMessage());
            if (goc.contains("khoa_chong_trung")) throw V2Support.loi(HttpStatus.CONFLICT, "khoaChongTrung", "Booking này vừa được tạo, tải lại danh sách");
            var m = java.util.regex.Pattern.compile("constraint \"([^\"]+)\"").matcher(goc);
            org.slf4j.LoggerFactory.getLogger(BookingService.class).warn("Lưu booking vi phạm ràng buộc: {}", m.find() ? m.group(1) : "không rõ");
            throw V2Support.loi(HttpStatus.CONFLICT, "body", "Đại lý, tour hay tuyến vừa được người khác sửa hoặc xoá, tải lại trang rồi thử lại");
        } catch (ObjectOptimisticLockingFailureException e) {
            throw V2Support.lechPhienBan();
        }
    }

    // Toàn bộ kiểm tra chạy TRƯỚC khi gán field (query tự flush entity dirty — bài học dogfood vòng 15)
    private void gan(Booking b, BookingRequest req, CauHinh ch, Cu cu) {
        boolean taoMoi = cu == null;
        boolean tuDonWeb = b.donHang != null;
        var homNay = LocalDate.now(VN);

        for (var p : new String[][]{{"nguoiDatTen", req.nguoiDatTen()}, {"nguoiDatSdt", req.nguoiDatSdt()}, {"nguoiDatEmail", req.nguoiDatEmail()},
                {"lyDoDoiCk", req.lyDoDoiCk()}, {"maKhuyenMai", req.maKhuyenMai()}, {"ghiChu", req.ghiChu()}}) {
            V2Support.sach(p[0], p[1]);
        }
        if (!V2Support.coChuHienThi(req.nguoiDatTen())) throw V2Support.loi(HttpStatus.BAD_REQUEST, "nguoiDatTen", "Họ tên người đặt là bắt buộc");
        if (req.nguoiDatSdt().trim().isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "nguoiDatSdt", "Số điện thoại người đặt là bắt buộc");

        // ---- nguồn + đại lý (booking sinh từ đơn web giữ nguyên nguồn/kênh — không đổi được) ----
        if (tuDonWeb) {
            if (!b.nguon.equals(req.nguon())) throw V2Support.loi(HttpStatus.BAD_REQUEST, "nguon", "Booking sinh từ đơn web không đổi được nguồn");
            if (req.daiLyId() != null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "daiLyId", "Booking sinh từ đơn web không gắn đại lý được");
            if (req.kenh() != null && !b.kenh.equals(req.kenh())) throw V2Support.loi(HttpStatus.BAD_REQUEST, "kenh", "Booking sinh từ đơn web không đổi được kênh");
        }
        String nguon = tuDonWeb ? b.nguon : req.nguon();
        String kenh = tuDonWeb ? b.kenh : req.kenh();
        DaiLy daiLy = null;
        if ("dai_ly".equals(nguon)) {
            if (req.daiLyId() == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "daiLyId", "Chọn đại lý");
            daiLy = daiLyRepo.findById(req.daiLyId()).orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "daiLyId", "Đại lý không tồn tại, tải lại trang rồi thử lại"));
            boolean doiDaiLy = b.daiLy == null || !b.daiLy.id.equals(daiLy.id);
            if ("ngung".equals(daiLy.trangThai) && doiDaiLy) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "daiLyId", "Đại lý \"" + daiLy.ten + "\" đã ngừng hoạt động, hãy chọn đại lý khác");
            }
            if (kenh == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "kenh", "Chọn kênh đặt");
            if ("cong_khach_hang".equals(kenh)) throw V2Support.loi(HttpStatus.BAD_REQUEST, "kenh", "Kênh \"Cổng khách hàng\" chỉ dành cho khách tự đặt trên web");
        } else if (!tuDonWeb) {
            if (kenh == null) kenh = "tong_dai";
        }

        // ---- hình thức ----
        String hinhThuc = req.hinhThuc();
        if (tuDonWeb && !"tour".equals(hinhThuc)) throw V2Support.loi(HttpStatus.BAD_REQUEST, "hinhThuc", "Booking từ đơn web chỉ theo lịch trình Tour");
        TourV2 tour = null;
        LocalDate ngayKhoiHanh = null;
        Tuyen tuyen = null;
        Not not = null;
        LocalDate ngayDi = null;
        Diem diemLen = null, diemXuong = null;
        int[] doan = null;
        if ("tour".equals(hinhThuc)) {
            tour = tourRepo.findById(batBuoc("tourId", req.tourId())).orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "tourId", "Tour không tồn tại, tải lại trang rồi thử lại"));
            boolean doiTour = b.tour == null || !b.tour.id.equals(tour.id);
            if (!PublicTourV2Service.XUAT_BAN.equals(tour.trangThai) && doiTour) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "tourId", "Tour \"" + tour.ten + "\" chưa xuất bản hoặc đã ngừng bán");
            }
            ngayKhoiHanh = batBuoc("ngayKhoiHanh", req.ngayKhoiHanh());
            V2Support.ngayHopLe("ngayKhoiHanh", ngayKhoiHanh);
        } else {
            tuyen = tuyenRepo.findById(batBuoc("tuyenId", req.tuyenId())).orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "tuyenId", "Tuyến không tồn tại, tải lại trang rồi thử lại"));
            boolean doiTuyen = b.tuyen == null || !b.tuyen.id.equals(tuyen.id);
            if ("ngung".equals(tuyen.trangThai) && doiTuyen) throw V2Support.loi(HttpStatus.BAD_REQUEST, "tuyenId", "Tuyến \"" + tuyen.ten + "\" đang ngừng");
            not = timNot(tuyen, batBuoc("notId", req.notId()));
            boolean doiNot = b.not == null || !b.not.id.equals(not.id);
            if ("ngung".equals(not.trangThai) && doiNot) throw V2Support.loi(HttpStatus.BAD_REQUEST, "notId", "Nốt \"" + not.ten + "\" đang ngừng");
            ngayDi = batBuoc("ngayDi", req.ngayDi());
            V2Support.ngayHopLe("ngayDi", ngayDi);
            kiemThuChay(not, ngayDi);
            doan = doan(tuyen, batBuoc("diemLenId", req.diemLenId()), batBuoc("diemXuongId", req.diemXuongId()));
            diemLen = diemRepo.findById(req.diemLenId()).orElseThrow();
            diemXuong = diemRepo.findById(req.diemXuongId()).orElseThrow();
        }
        var ngayChay = "tour".equals(hinhThuc) ? ngayKhoiHanh : ngayDi;
        // Tạo mới không nhận chuyến đã qua (trừ khi ghi nhận booking đã Hoàn tất / Đã huỷ); sửa booking cũ thì không chặn
        if (taoMoi && ngayChay.isBefore(homNay) && !"hoan_tat".equals(req.trangThai()) && !"da_huy".equals(req.trangThai())) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "tour".equals(hinhThuc) ? "ngayKhoiHanh" : "ngayDi", "Ngày không được ở trong quá khứ");
        }
        long soNgayConLai = ChronoUnit.DAYS.between(homNay, ngayChay);

        // ---- khách ----
        V2Support.khongNull("khach", req.khach());
        var dsKhach = req.khach();
        for (int i = 0; i < dsKhach.size(); i++) {
            var k = dsKhach.get(i);
            var p = "khach[" + i + "]";
            V2Support.sach(p + ".hoTen", k.hoTen());
            V2Support.sach(p + ".soDienThoai", k.soDienThoai());
            V2Support.sach(p + ".hoChieu", k.hoChieu());
            V2Support.sach(p + ".yeuCau", k.yeuCau());
            if (!V2Support.coChuHienThi(k.hoTen())) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + ".hoTen", "Họ tên là bắt buộc");
            if (k.ngaySinh() != null && (k.ngaySinh().isAfter(homNay) || k.ngaySinh().getYear() < 1900)) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, p + ".ngaySinh", "Ngày sinh không hợp lệ");
            }
        }
        if (V2Support.trimHoacNull(dsKhach.get(0).soDienThoai()) == null) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "khach[0].soDienThoai", "Khách đại diện cần số điện thoại");
        }
        if (dsKhach.stream().noneMatch(k -> "nguoi_lon".equals(k.loaiGia()))) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "khach", "Cần ít nhất một người lớn đi kèm");
        }
        int soGhe = (int) dsKhach.stream().filter(k -> "nguoi_lon".equals(k.loaiGia()) || "tre_em_ghe".equals(k.loaiGia())).count();
        String trangThai = req.trangThai();
        boolean vaoGiuCho = "giu_cho".equals(trangThai) && (taoMoi || !"giu_cho".equals(cu.trangThai()));
        if (vaoGiuCho) {
            int toiDa = ch.giuCho().soKhachToiDa().intValue();
            if (dsKhach.size() > toiDa) throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Giữ chỗ tối đa " + toiDa + " khách mỗi lần (Cấu hình Đại lý)");
            int truoc = ch.giuCho().truocKhoiHanhToiThieu().intValue();
            if (soNgayConLai < truoc) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Chỉ cho giữ chỗ khi còn ít nhất " + truoc + " ngày trước khởi hành — hãy xác nhận booking");
            }
        }

        // ---- tiền ----
        long tongGoc = V2Support.giaHopLe("tongGoc", req.tongGoc(), 0);
        // Booking giá 0 gần như chắc chắn là quên điền/gợi ý giá (dogfood vòng 24); booking sinh từ đơn web giữ số của đơn
        if (tongGoc == 0 && !tuDonWeb) throw V2Support.loi(HttpStatus.BAD_REQUEST, "tongGoc", "Tổng tiền gốc phải lớn hơn 0 — dùng \"Tính lại từ bảng giá\" hoặc nhập tay");
        long phuThu = req.phuThu() == null ? 0 : V2Support.giaHopLe("phuThu", req.phuThu(), 0);
        if (tongGoc > TRAN_GIA || phuThu > TRAN_GIA) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, tongGoc > TRAN_GIA ? "tongGoc" : "phuThu", "Giá quá lớn cho một booking (tối đa 10 tỷ đồng)");
        }
        BigDecimal ck;
        if ("dai_ly".equals(nguon)) {
            var macDinh = ch.chietKhau().choPhepRieng() ? daiLy.tyLeChietKhau : CauHinhDaiLyService.tyLeTheoHang(ch, daiLy.hang);
            // Sửa booking mà không gửi chietKhau → giữ tỷ lệ đã chụp, không tự đổi theo mức hiện hành (P1 vòng 24)
            ck = req.chietKhau() != null ? CauHinhDaiLyService.phanTram("chietKhau", req.chietKhau())
                    : cu == null ? macDinh : cu.ck();
            var soVoi = taoMoi ? macDinh : cu.ck();
            if (ck.compareTo(soVoi) != 0 && ch.vanHanh().lyDoDoiCk() && V2Support.trimHoacNull(req.lyDoDoiCk()) == null) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "lyDoDoiCk", "Cần ghi lý do khi đổi chiết khấu (mặc định " + gon(soVoi).toPlainString() + "%)");
            }
        } else {
            if (req.chietKhau() != null && req.chietKhau().signum() != 0) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "chietKhau", "Khách tự đặt không được chiết khấu đại lý");
            }
            ck = BigDecimal.ZERO;
        }
        var maKm = V2Support.trimHoacNull(req.maKhuyenMai());
        if (maKm != null) {
            maKm = maKm.toUpperCase();
            boolean doiMa = cu == null || !maKm.equalsIgnoreCase(String.valueOf(cu.maKm()));
            if (doiMa) {
                var km = khuyenMaiRepo.findFirstByMaIgnoreCase(maKm)
                        .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "maKhuyenMai", "Không có mã khuyến mại này"));
                if (!"hoat_dong".equals(km.trangThai) || homNay.isBefore(km.tuNgay) || homNay.isAfter(km.denNgay)) {
                    throw V2Support.loi(HttpStatus.BAD_REQUEST, "maKhuyenMai", "Mã khuyến mại không trong thời gian áp dụng hoặc đã ngừng");
                }
            }
        }

        // ---- thanh toán ----
        var phuongThuc = req.phuongThuc();
        if ("the".equals(phuongThuc) && "chi_ck".equals(ch.thanhToan().phuongThuc())) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "phuongThuc", "Cấu hình chỉ cho phép chuyển khoản");
        }
        var han = req.hanThanhToan();
        if (han != null) {
            V2Support.ngayHopLe("hanThanhToan", han);
        } else {
            int canNgay = ch.thanhToan().canNgayDuoi().intValue();
            if (soNgayConLai < canNgay && !"da_huy".equals(trangThai) && !"hoan_tat".equals(trangThai)) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "hanThanhToan", "Booking cận ngày (dưới " + canNgay + " ngày) — nhập hạn thanh toán");
            }
            han = ngayChay.minusDays(ch.thanhToan().hanTruocKhoiHanh().intValue());
        }
        if (req.hanThanhToan() != null && han.isAfter(ngayChay)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "hanThanhToan", "Hạn thanh toán không được sau ngày khởi hành");
        }
        if ("giu_cho".equals(trangThai)) {
            // hai mốc phải nhất quán: giữ chỗ hết hạn sau N ngày thì hạn thanh toán không được xa hơn (tự điền thì kẹp lại)
            var hetHan = homNay.plusDays(ch.giuCho().soNgayToiDa().intValue());
            if (han.isAfter(hetHan)) {
                if (req.hanThanhToan() != null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "hanThanhToan", "Đang giữ chỗ tối đa " + ch.giuCho().soNgayToiDa().intValue() + " ngày — hạn thanh toán không được xa hơn " + hetHan);
                han = hetHan;
            }
        }

        // ---- ghế (Đoạn): khoá theo Nốt + ngày để hai người không cùng lấy ghế cuối ----
        if (doan != null && !"da_huy".equals(trangThai)) {
            em.createNativeQuery("SELECT pg_advisory_xact_lock(:khoa)")
                    .setParameter("khoa", (long) Objects.hash("v2-booking-ghe", not.id, ngayDi)).getSingleResult();
            int daDat = gheDaDat(not.id, ngayDi, doan[0], doan[1], b.id);
            int con = Math.max(0, not.xe.soGhe - daDat);
            if (soGhe > con) throw V2Support.loi(HttpStatus.BAD_REQUEST, "khach", "Chỉ còn " + con + " ghế trên đoạn này của " + not.ten);
        }

        // ---- gán ----
        var nhatKy = new ArrayList<String>();
        var ai = "admin";
        if (cu != null && ch.vanHanh().ghiNhatKy()) {
            if (cu.tongGoc() != tongGoc) nhatKy.add("Tổng tiền gốc: " + cu.tongGoc() + " → " + tongGoc);
            if (cu.phuThu() != phuThu) nhatKy.add("Phụ thu: " + cu.phuThu() + " → " + phuThu);
            if (cu.ck().compareTo(ck) != 0) nhatKy.add("Chiết khấu: " + gon(cu.ck()).toPlainString() + "% → " + gon(ck).toPlainString() + "%");
            if (!Objects.equals(cu.maKm(), maKm)) nhatKy.add("Mã khuyến mại: " + (cu.maKm() == null ? "—" : cu.maKm()) + " → " + (maKm == null ? "—" : maKm));
        }
        var lyDo = V2Support.trimHoacNull(req.lyDoDoiCk());
        if (lyDo != null && (taoMoi || cu.ck().compareTo(ck) != 0)) nhatKy.add("Lý do đổi chiết khấu: " + lyDo);

        // "Thời điểm chốt tỷ lệ = Khi thanh toán": lần đầu chuyển sang Đã thanh toán đủ → tính lại theo mức hiện hành
        boolean daChot = b.daChotCkThanhToan;
        if ("dai_ly".equals(nguon) && "thanh_toan".equals(ch.chietKhau().thoiDiemChot()) && "du".equals(req.trangThaiTt())
                && !daChot && (cu == null || !"du".equals(cu.trangThaiTt()))) {
            var moi = ch.chietKhau().choPhepRieng() ? daiLy.tyLeChietKhau : CauHinhDaiLyService.tyLeTheoHang(ch, daiLy.hang);
            if (moi.compareTo(ck) != 0) nhatKy.add("Chốt chiết khấu khi thanh toán: " + gon(ck).toPlainString() + "% → " + gon(moi).toPlainString() + "%");
            ck = moi;
            daChot = true;
        }

        b.nguon = nguon;
        b.daiLy = daiLy;
        b.kenh = kenh;
        b.hinhThuc = hinhThuc;
        b.tour = tour;
        b.ngayKhoiHanh = ngayKhoiHanh;
        b.tuyen = tuyen;
        b.not = not;
        b.ngayDi = ngayDi;
        b.diemLen = diemLen;
        b.diemXuong = diemXuong;
        b.changTu = doan == null ? null : doan[0];
        b.changDen = doan == null ? null : doan[1];
        b.nguoiDatTen = req.nguoiDatTen().trim();
        b.nguoiDatSdt = req.nguoiDatSdt().trim();
        b.nguoiDatEmail = V2Support.trimHoacNull(req.nguoiDatEmail());
        b.tongGoc = tongGoc;
        b.phuThu = phuThu;
        b.chietKhauPt = ck.setScale(2, RoundingMode.HALF_UP);
        b.maKhuyenMai = maKm;
        b.tongThanhToan = tongThanhToan(tongGoc, phuThu, ck, ch.chietKhau().phamVi());
        b.hanThanhToan = han;
        b.phuongThuc = phuongThuc;
        b.trangThaiTt = req.trangThaiTt();
        b.daChotCkThanhToan = daChot;
        // Chuyển sang Đã huỷ: chụp phí huỷ theo biểu phí (đã khởi hành → 100%); rời Đã huỷ thì bỏ phí
        if ("da_huy".equals(trangThai) && (cu == null || !"da_huy".equals(cu.trangThai()))) {
            b.phiHuy = phiHuy(ch, soNgayConLai, b.tongThanhToan);
            nhatKy.add("Huỷ booking — phí huỷ " + b.phiHuy);
        } else if (!"da_huy".equals(trangThai)) {
            b.phiHuy = null;
        }
        b.trangThai = trangThai;
        b.ghiChu = V2Support.trimHoacNull(req.ghiChu());

        b.khach.clear();
        for (int i = 0; i < dsKhach.size(); i++) {
            var r = dsKhach.get(i);
            var k = new BookingKhach();
            k.booking = b;
            k.thuTu = i + 1;
            k.hoTen = r.hoTen().trim();
            k.ngaySinh = r.ngaySinh();
            k.gioiTinh = r.gioiTinh();
            k.loaiGia = r.loaiGia();
            k.soDienThoai = V2Support.trimHoacNull(r.soDienThoai());
            k.hoChieu = V2Support.trimHoacNull(r.hoChieu());
            k.yeuCau = V2Support.trimHoacNull(r.yeuCau());
            b.khach.add(k);
        }
        if (!nhatKy.isEmpty()) {
            var dau = LocalDateTime.now(VN).format(GIO) + " · " + ai + " · ";
            var them = String.join("\n", nhatKy.stream().map(x -> dau + x).toList());
            b.nhatKy = b.nhatKy == null ? them : b.nhatKy + "\n" + them;
        }
    }

    // ---------------------------------------------------------------- quy tắc dùng chung

    // Phạm vi "Chỉ giá vé" / "Giá vé + dịch vụ đủ điều kiện": chiết khấu trên tiền gốc, phụ thu cộng nguyên.
    // "Toàn bộ đơn hàng": chiết khấu trên (gốc + phụ thu). Làm tròn đồng.
    static long tongThanhToan(long goc, long phuThu, BigDecimal ck, String phamVi) {
        var heSo = BigDecimal.ONE.subtract(ck.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
        if ("toan_bo".equals(phamVi)) {
            return BigDecimal.valueOf(goc + phuThu).multiply(heSo).setScale(0, RoundingMode.HALF_UP).longValueExact();
        }
        return BigDecimal.valueOf(goc).multiply(heSo).setScale(0, RoundingMode.HALF_UP).longValueExact() + phuThu;
    }

    static long phiHuy(CauHinh ch, long soNgayConLai, long tong) {
        var h = ch.huyTour();
        BigDecimal pt = soNgayConLai >= 30 ? h.truoc30() : soNgayConLai >= 15 ? h.tu15Den29() : soNgayConLai >= 7 ? h.tu7Den14() : h.duoi7();
        return BigDecimal.valueOf(tong).multiply(pt).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP).longValueExact();
    }

    // Còn nợ: chưa huỷ, chưa thanh toán đủ / chưa hoàn tiền
    static boolean conNo(Booking b) {
        return !"da_huy".equals(b.trangThai) && !"du".equals(b.trangThaiTt) && !"hoan_tien".equals(b.trangThaiTt);
    }

    static boolean quaHan(Booking b) {
        return conNo(b) && ("qua_han".equals(b.trangThaiTt) || (b.hanThanhToan != null && b.hanThanhToan.isBefore(LocalDate.now(VN))));
    }

    // 10.00 → 10 (không ra "1E+1" trong JSON)
    static BigDecimal gon(BigDecimal v) {
        var s = v.stripTrailingZeros();
        return s.scale() < 0 ? s.setScale(0) : s;
    }

    private static String maThu(LocalDate d) {
        return switch (d.getDayOfWeek()) {
            case MONDAY -> "t2";
            case TUESDAY -> "t3";
            case WEDNESDAY -> "t4";
            case THURSDAY -> "t5";
            case FRIDAY -> "t6";
            case SATURDAY -> "t7";
            case SUNDAY -> "cn";
        };
    }

    private static void kiemThuChay(Not not, LocalDate ngayDi) {
        var cacThu = Arrays.asList(not.cacThu.split(","));
        if (!cacThu.contains(maThu(ngayDi))) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "ngayDi", "Ngày đi không trùng lịch chạy của Nốt ("
                    + String.join(", ", cacThu.stream().map(t -> NHAN_THU.getOrDefault(t, t)).toList()) + ")");
        }
    }

    private static <T> T batBuoc(String truong, T v) {
        if (v == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, "Trường này là bắt buộc");
        return v;
    }

    private Not timNot(Tuyen tuyen, UUID notId) {
        var not = notRepo.findById(notId).orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "notId", "Nốt không tồn tại, tải lại trang rồi thử lại"));
        if (!not.tuyen.id.equals(tuyen.id)) throw V2Support.loi(HttpStatus.BAD_REQUEST, "notId", "Nốt không thuộc tuyến đã chọn");
        return not;
    }

    // Điểm của tuyến theo thứ tự: p0 = điểm đi chặng 1, p_i = điểm đến chặng i. Lên ở p_i (i < n), xuống ở p_j (j > i)
    // → đoạn đi qua chặng [i+1, j] (đánh số từ 1). Điểm lặp (tuyến vòng): lấy lần xuất hiện đầu tiên hợp lệ.
    static int[] doan(Tuyen tuyen, UUID lenId, UUID xuongId) {
        var cs = tuyen.changs;
        if (cs.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "tuyenId", "Tuyến chưa có chặng nào");
        var diem = new ArrayList<UUID>();
        diem.add(cs.get(0).chang.diemDi.id);
        cs.forEach(c -> diem.add(c.chang.diemDen.id));
        int i = -1;
        for (int k = 0; k < diem.size() - 1; k++) if (diem.get(k).equals(lenId)) { i = k; break; }
        if (i < 0) throw V2Support.loi(HttpStatus.BAD_REQUEST, "diemLenId", "Điểm lên không nằm trên tuyến này");
        int j = -1;
        for (int k = i + 1; k < diem.size(); k++) if (diem.get(k).equals(xuongId)) { j = k; break; }
        if (j < 0) throw V2Support.loi(HttpStatus.BAD_REQUEST, "diemXuongId", "Điểm xuống phải nằm sau điểm lên trên tuyến");
        return new int[]{i + 1, j};
    }

    private int gheDaDat(UUID notId, LocalDate ngay, int tu, int den, UUID boQua) {
        return repo.cungNot(notId, ngay).stream()
                .filter(x -> boQua == null || !x.id.equals(boQua))
                .filter(x -> x.changTu != null && x.changTu <= den && x.changDen >= tu)
                .mapToInt(Booking::soGheChiem).sum();
    }

    private static Map<String, Integer> khachTheoTourNgay(List<Booking> ds) {
        var m = new HashMap<String, Integer>();
        for (var b : ds) {
            if ("tour".equals(b.hinhThuc) && !"da_huy".equals(b.trangThai) && b.tour != null) {
                m.merge(b.tour.id + "|" + b.ngayKhoiHanh, b.khach.size(), Integer::sum);
            }
        }
        return m;
    }

    private static ThamChieu tc(UUID id, String ten, String tt) {
        return id == null ? null : new ThamChieu(id, ten, tt);
    }

    static BookingRes res(Booking b, CauHinh ch, Map<String, Integer> khachTheoTourNgay) {
        var homNay = LocalDate.now(VN);
        boolean canhBao = false;
        if ("tour".equals(b.hinhThuc) && !"da_huy".equals(b.trangThai) && b.tour != null && ch.khoiHanh().canhBaoChuaDu()) {
            long con = ChronoUnit.DAYS.between(homNay, b.ngayKhoiHanh);
            int tongKhach = khachTheoTourNgay.getOrDefault(b.tour.id + "|" + b.ngayKhoiHanh, 0);
            canhBao = con >= 0 && con <= ch.khoiHanh().chotTruoc().intValue() && tongKhach < ch.khoiHanh().soKhachToiThieu().intValue();
        }
        LocalDate hetHanGiuCho = "giu_cho".equals(b.trangThai) && b.taoLuc != null
                ? b.taoLuc.atZoneSameInstant(VN).toLocalDate().plusDays(ch.giuCho().soNgayToiDa().intValue()) : null;
        return new BookingRes(b.id, b.ma, b.nguon,
                b.daiLy == null ? null : tc(b.daiLy.id, b.daiLy.ten, b.daiLy.trangThai), b.kenh, b.hinhThuc,
                b.tour == null ? null : tc(b.tour.id, b.tour.ten, b.tour.trangThai), b.ngayKhoiHanh,
                b.tuyen == null ? null : tc(b.tuyen.id, b.tuyen.ten, b.tuyen.trangThai),
                b.not == null ? null : tc(b.not.id, b.not.ten + " · " + b.not.gioXuatPhat, b.not.trangThai), b.ngayDi,
                b.diemLen == null ? null : tc(b.diemLen.id, b.diemLen.ten, b.diemLen.trangThai),
                b.diemXuong == null ? null : tc(b.diemXuong.id, b.diemXuong.ten, b.diemXuong.trangThai), b.changTu, b.changDen,
                b.nguoiDatTen, b.nguoiDatSdt, b.nguoiDatEmail,
                b.khach.stream().map(k -> new KhachRes(k.thuTu, k.hoTen, k.ngaySinh, k.gioiTinh, k.loaiGia, k.soDienThoai, k.hoChieu, k.yeuCau)).toList(),
                b.khach.size(), b.tongGoc, b.phuThu, gon(b.chietKhauPt), b.maKhuyenMai, b.tongThanhToan, b.hanThanhToan, b.phuongThuc,
                b.trangThaiTt, b.trangThai, b.phiHuy, b.ghiChu, b.nhatKy, b.donHang == null ? null : b.donHang.getMaDon(),
                quaHan(b), canhBao, hetHanGiuCho, b.taoLuc, b.version);
    }
}
