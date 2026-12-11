package com.example.booking.v2;

import com.example.booking.v2.V2Dto.NotRequest;
import com.example.booking.v2.V2Dto.NotRes;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

// CMS v2 (vòng 16, AC-67/AC-68c). Nốt là tài nguyên CON của Tuyến — mọi hàm đều nhận tuyenId.
@Service
@Transactional
class NotService {

    // Thứ tự chuẩn của 7 khoá — cacThu lưu theo đúng thứ tự này để so sánh/hiển thị ổn định.
    static final List<String> THU = List.of("t2", "t3", "t4", "t5", "t6", "t7", "cn");
    private static final Map<String, String> NHAN = Map.of("t2", "T2", "t3", "T3", "t4", "T4", "t5", "T5", "t6", "T6", "t7", "T7", "cn", "CN");
    private static final Pattern GIO = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");

    private final NotRepository repo;
    private final TuyenRepository tuyenRepo;
    private final XeRepository xeRepo;
    private final BookingRepository bookingRepo;

    NotService(NotRepository repo, TuyenRepository tuyenRepo, XeRepository xeRepo, BookingRepository bookingRepo) {
        this.bookingRepo = bookingRepo;
        this.repo = repo;
        this.tuyenRepo = tuyenRepo;
        this.xeRepo = xeRepo;
    }

    @Transactional(readOnly = true)
    List<NotRes> danhSach(UUID tuyenId) {
        timTuyen(tuyenId);
        return repo.findAllByTuyenIdOrderByGioXuatPhatAscTaoLucAsc(tuyenId).stream().map(NotService::res).toList();
    }

    NotRes themMoi(UUID tuyenId, NotRequest req) {
        var n = new Not();
        gan(n, timTuyen(tuyenId), req);
        return luu(n);
    }

    NotRes capNhat(UUID tuyenId, UUID notId, NotRequest req) {
        var n = tim(tuyenId, notId);
        // Đổi xe hoặc ngày chạy khi còn booking chưa huỷ → bán vượt ghế / booking nằm ngoài lịch chạy (P1 vòng 24)
        var thuMoi = new java.util.TreeSet<>(req.cacThu() == null ? java.util.List.<String>of() : req.cacThu());
        var thuCu = new java.util.TreeSet<>(Arrays.asList(n.cacThu.split(",")));
        if (!n.xe.id.equals(req.xeId()) || !thuMoi.equals(thuCu)) {
            V2Support.chanSuaNeuCoBooking(bookingRepo.dangDungNot(notId), "nốt này", "xe hoặc ngày chạy của nốt");
        }
        gan(n, n.tuyen, req);
        return luu(n);
    }

    void xoa(UUID tuyenId, UUID notId) {
        var n = tim(tuyenId, notId);
        // Vòng 24: nốt đã có booking đón–trả → chỉ Ngừng, không xoá
        V2Support.chanNeuDangDung(V2Support.liet(bookingRepo.countByNotId(notId), "booking"), "nốt này");
        V2Support.xoaCoFk(repo, n);
    }

    private void gan(Not n, Tuyen tuyen, NotRequest req) {
        // Kiểm hết TRƯỚC khi gán field (exists/find tự flush entity dirty — bài học dogfood vòng 15).
        V2Support.sach("ten", req.ten());
        var ten = V2Support.trimHoacNull(req.ten());
        if (ten == null) ten = "Nốt " + (repo.countByTuyenId(tuyen.id) + 1);
        boolean trungTen = n.id == null
                ? repo.existsByTuyenIdAndTenIgnoreCase(tuyen.id, ten)
                : repo.existsByTuyenIdAndTenIgnoreCaseAndIdNot(tuyen.id, ten, n.id);
        if (trungTen) {
            throw V2Support.loi(HttpStatus.CONFLICT, "ten", "Tên nốt \"" + ten + "\" đã có trong tuyến này, hãy chọn tên khác");
        }

        V2Support.sach("gioXuatPhat", req.gioXuatPhat());
        var gioChuoi = req.gioXuatPhat().trim();
        if (!GIO.matcher(gioChuoi).matches()) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "gioXuatPhat", "Giờ phải theo dạng HH:MM (00:00 đến 23:59)");
        }
        var gio = LocalTime.parse(gioChuoi);

        var thu = new TreeSet<Integer>();
        for (var k : req.cacThu()) {
            int i = k == null ? -1 : THU.indexOf(k);
            if (i < 0) throw V2Support.loi(HttpStatus.BAD_REQUEST, "cacThu", "Ngày chạy không hợp lệ");
            thu.add(i);
        }
        if (thu.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "cacThu", "Chọn ít nhất một ngày chạy");
        var dsThu = thu.stream().map(THU::get).toList();

        var xe = xeRepo.findById(req.xeId())
                .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "xeId", "Xe không tồn tại, tải lại trang rồi thử lại"));
        // Xe chỉ bị chặn khi CHỌN mới; nốt đang dùng xe rồi chuyển bảo trì vẫn sửa được các field khác.
        boolean doiXe = n.xe == null || !n.xe.id.equals(xe.id);
        if (doiXe && !"dang_chay".equals(xe.trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "xeId",
                    "Xe " + xe.bienKiemSoat + " đang " + ("bao_tri".equals(xe.trangThai) ? "bảo trì" : "ngừng hoạt động") + ", hãy chọn xe khác");
        }

        // Chặn trùng xe (AC-68c): chỉ nốt HOẠT ĐỘNG giữ chỗ, nên chỉ kiểm khi nốt này sắp hoạt động; xét MỌI tuyến;
        // loại trừ chính nốt đang sửa. Khoá theo xe để hai lần kiểm đồng thời phải xếp hàng.
        if ("hoat_dong".equals(req.trangThai())) {
            repo.khoaXe(xe.id.toString());
            for (var khac : repo.findAllByXeIdAndGioXuatPhatAndTrangThai(xe.id, gio, "hoat_dong")) {
                if (n.id != null && khac.id.equals(n.id)) continue;
                var thuKhac = Arrays.asList(khac.cacThu.split(","));
                var chung = dsThu.stream().filter(thuKhac::contains).map(NHAN::get).toList();
                if (!chung.isEmpty()) {
                    throw V2Support.loi(HttpStatus.CONFLICT, "xeId", "Xe " + xe.bienKiemSoat + " đã chạy " + gio.format(HHMM) + " "
                            + String.join("/", chung) + " ở " + khac.tuyen.ten + " (" + khac.ten + ")");
                }
            }
        }

        n.tuyen = tuyen;
        n.ten = ten;
        n.gioXuatPhat = gio;
        n.xe = xe;
        n.cacThu = String.join(",", dsThu);
        n.trangThai = req.trangThai();
    }

    // Hai người tạo cùng tên nốt đồng thời: UNIQUE (tuyen_id, lower(ten)) ở DB là chốt chặn cuối → 409 đúng ô Tên.
    private NotRes luu(Not n) {
        try {
            return res(repo.saveAndFlush(n));
        } catch (DataIntegrityViolationException e) {
            var goc = String.valueOf(e.getMostSpecificCause().getMessage());
            if (goc.contains("v2_not_ten_uq")) {
                throw V2Support.loi(HttpStatus.CONFLICT, "ten", "Tên nốt \"" + n.ten + "\" đã có trong tuyến này, hãy chọn tên khác");
            }
            // FK: xe hoặc tuyến vừa bị xoá giữa lúc kiểm và lúc ghi
            throw V2Support.loi(HttpStatus.CONFLICT, "xeId", "Xe hoặc tuyến vừa bị xoá, tải lại trang rồi thử lại");
        }
    }

    private Tuyen timTuyen(UUID id) {
        return tuyenRepo.findById(id).orElseThrow(() -> V2Support.khongTimThay("tuyến này"));
    }

    private Not tim(UUID tuyenId, UUID notId) {
        // Nốt của tuyến khác cũng là "không tìm thấy" — không lộ nốt qua đường dẫn của tuyến không liên quan.
        return repo.findById(notId).filter(n -> n.tuyen.id.equals(tuyenId))
                .orElseThrow(() -> V2Support.khongTimThay("nốt này"));
    }

    static NotRes res(Not n) {
        return new NotRes(n.id, n.tuyen.id, n.ten, n.gioXuatPhat.format(HHMM), n.xe.id, n.xe.bienKiemSoat, n.xe.trangThai,
                n.xe.soGhe, Arrays.asList(n.cacThu.split(",")), n.trangThai);
    }
}
