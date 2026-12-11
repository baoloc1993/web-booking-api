package com.example.booking.v2;

import com.example.booking.v2.TourDto.TourTomTat;
import com.example.booking.v2.V2Dto.NotRes;
import com.example.booking.v2.V2Dto.TuyenChangRes;
import com.example.booking.v2.V2Dto.TuyenRequest;
import com.example.booking.v2.V2Dto.TuyenRes;
import org.springframework.dao.DataIntegrityViolationException;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

// CMS v2 (vòng 16, AC-66/AC-68). Tổng giá KHÔNG lưu — tính lại mỗi lần đọc từ bảng giá của từng chặng.
@Service
@Transactional
class TuyenService {

    private static final Set<String> TRANG_THAI = Set.of("hoat_dong", "ngung");
    private static final BigDecimal TRAN = BigDecimal.valueOf(1_000_000_000_000L);

    private final TuyenRepository repo;
    private final ChangRepository changRepo;
    private final NotRepository notRepo;
    private final TourV2Repository tourRepo;
    private final KhuyenMaiRepository khuyenMaiRepo;
    private final EntityManager em;
    private final BookingRepository bookingRepo;

    TuyenService(TuyenRepository repo, ChangRepository changRepo, NotRepository notRepo, TourV2Repository tourRepo,
                 KhuyenMaiRepository khuyenMaiRepo, EntityManager em, BookingRepository bookingRepo) {
        this.bookingRepo = bookingRepo;
        this.em = em;
        this.khuyenMaiRepo = khuyenMaiRepo;
        this.tourRepo = tourRepo;
        this.repo = repo;
        this.changRepo = changRepo;
        this.notRepo = notRepo;
    }

    @Transactional(readOnly = true)
    List<TuyenRes> danhSach() {
        return repo.findAllByOrderByTaoLucAsc().stream().map(this::res).toList();
    }

    @Transactional(readOnly = true)
    TuyenRes chiTiet(UUID id) {
        return res(tim(id));
    }

    @Transactional(readOnly = true)
    List<TuyenChangRes> changCua(UUID id) {
        var t = tim(id);
        var soTour = soTourTheoChang(t.id);
        return t.changs.stream().map(tc -> changRes(tc, soTour)).toList();
    }

    TuyenRes themMoi(TuyenRequest req) {
        var t = new Tuyen();
        gan(t, req);
        return luu(t);
    }

    TuyenRes capNhat(UUID id, TuyenRequest req) {
        var t = tim(id);
        V2Support.khoa(req.version(), t.version);
        // Booking đoạn lưu khoảng CHỈ SỐ chặng → đổi/bớt/đảo chặng khi còn booking chưa huỷ làm lệch ghế (P1 vòng 24)
        var hienTai = t.changs.stream().map(tc -> tc.chang.id).toList();
        if (req.changIds() != null && !hienTai.equals(req.changIds())) {
            V2Support.chanSuaNeuCoBooking(bookingRepo.dangDungTuyen(id), "tuyến này", "danh sách chặng của tuyến");
        }
        // Chặng trong tuyến là dòng con (v2_tuyen_chang) — cha có thể không "dơ" khi chỉ đổi thứ tự → ép tăng version
        V2Support.epTangPhienBan(em, t);
        gan(t, req);
        return luu(t);
    }

    TuyenRes doiTrangThai(UUID id, String trangThai, Long version) {
        if (!TRANG_THAI.contains(trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Trạng thái không hợp lệ");
        }
        var t = tim(id);
        V2Support.khoa(version, t.version);
        t.trangThai = trangThai;
        return res(repo.saveAndFlush(t));
    }

    // Còn Tour v2 trỏ tới (MỌI trạng thái — toàn vẹn tham chiếu, không phải giữ chỗ) thì 409 kèm số + tên + trạng thái (AC-73c).
    // Không tour nào dùng thì xoá ngay; dòng nối (JPA cascade) và Nốt (FK ON DELETE CASCADE) đi theo, Chặng và Xe vẫn nguyên.
    void xoa(UUID id) {
        var t = tim(id);
        var tours = tourRepo.dungTuyen(id);
        var khuyenMai = khuyenMaiRepo.dungTuyen(id);
        var tenDung = new ArrayList<>(TourV2Service.tenGon(tours));
        tenDung.addAll(KhuyenMaiService.tenGon(khuyenMai));
        V2Support.chanNeuDangDungKemTen(V2Support.liet((long) tours.size(), "tour", (long) khuyenMai.size(), "chương trình khuyến mại"),
                "tuyến này", tenDung);
        // Vòng 24: booking tự chọn đón–trả trên tuyến (Nốt của tuyến xoá theo tuyến nên phải chặn ở đây)
        var soBooking = ((Number) em.createNativeQuery("select count(*) from v2_booking where tuyen_id = :id")
                .setParameter("id", id).getSingleResult()).longValue();
        V2Support.chanNeuDangDung(V2Support.liet(soBooking, "booking"), "tuyến này");
        V2Support.xoaCoFk(repo, t);
    }

    private void gan(Tuyen t, TuyenRequest req) {
        // Toàn bộ kiểm tra chạy TRƯỚC khi gán field: query exists/findById tự flush entity đang dirty,
        // gán rồi mới kiểm thì vi phạm UNIQUE nổ trong câu query → 500 (bài học dogfood vòng 15).
        V2Support.sach("ten", req.ten());
        var ten = req.ten().trim();
        if (ten.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "ten", "Tên tuyến là bắt buộc");
        boolean trung = t.id == null ? repo.existsByTenIgnoreCase(ten) : repo.existsByTenIgnoreCaseAndIdNot(ten, t.id);
        if (trung) throw tenTrung(ten);

        long dieuChinh = dieuChinhHopLe(req.dieuChinhGia());

        var daCo = new HashSet<UUID>();
        var hienTai = t.changs.stream().collect(Collectors.toMap(tc -> tc.chang.id, tc -> tc));
        var dsChang = new ArrayList<Chang>();
        V2Support.khongNull("changIds", req.changIds());
        for (var cid : req.changIds()) {
            if (!daCo.add(cid)) throw V2Support.loi(HttpStatus.BAD_REQUEST, "changIds", "Một chặng không được xuất hiện hai lần trong cùng tuyến");
            var c = changRepo.findById(cid)
                    .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "changIds", "Có chặng không tồn tại, tải lại trang rồi thử lại"));
            // Chặng đã ngừng chỉ bị chặn khi THÊM mới; chặng đang nằm trong tuyến rồi ngừng thì giữ nguyên (AC-68b).
            if ("ngung".equals(c.trangThai) && !hienTai.containsKey(cid)) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "changIds", "Chặng \"" + c.ten + "\" đang ngừng hoạt động, hãy chọn chặng khác");
            }
            dsChang.add(c);
        }

        // Vòng 19: dieuChinhGia được âm nhưng tổng giá tuyến ở cả ba đối tượng không được âm (sau khi tính lại theo chặng hiện tại)
        long tongNl = dieuChinh, tongTe = dieuChinh, tongEb = dieuChinh;
        for (var c : dsChang) {
            tongNl += c.bangGia.giaNl;
            tongTe += c.bangGia.giaTe;
            tongEb += c.bangGia.giaEb;
        }
        if (tongNl < 0 || tongTe < 0 || tongEb < 0) {
            var doiTuong = tongNl < 0 ? "Người lớn" : tongTe < 0 ? "Trẻ em" : "Em bé";
            var tong = tongNl < 0 ? tongNl : tongTe < 0 ? tongTe : tongEb;
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "dieuChinhGia", "Tuyến \"" + ten + "\": tổng giá " + doiTuong + " sẽ âm (" + tong
                    + " đ), hãy giảm bớt điều chỉnh giá");
        }

        t.ten = ten;
        t.mau = req.mau();
        t.dieuChinhGia = dieuChinh;
        t.trangThai = req.trangThai();

        // Đồng bộ danh sách: giữ nguyên dòng cũ còn trong danh sách (chỉ đổi thu_tu), thêm dòng mới, dòng vắng mặt
        // bị orphanRemoval xoá. thu_tu đánh lại liên tục từ 1 trong CÙNG transaction; UNIQUE (tuyen_id, thu_tu)
        // hoãn tới commit nên đổi chỗ hai chặng không vướng ở bước giữa.
        var moi = new ArrayList<TuyenChang>();
        for (int i = 0; i < dsChang.size(); i++) {
            var c = dsChang.get(i);
            var tc = hienTai.get(c.id);
            if (tc == null) {
                tc = new TuyenChang();
                tc.tuyen = t;
                tc.chang = c;
            }
            tc.thuTu = i + 1;
            moi.add(tc);
        }
        t.changs.clear();
        t.changs.addAll(moi);
    }

    private static long dieuChinhHopLe(BigDecimal v) {
        if (v == null) return 0;
        if (v.stripTrailingZeros().scale() > 0) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "dieuChinhGia", "Điều chỉnh phải là số nguyên (đồng)");
        }
        if (v.abs().compareTo(TRAN) > 0) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "dieuChinhGia", "Điều chỉnh vượt quá ±1.000.000.000.000");
        }
        return v.longValueExact();
    }

    private TuyenRes luu(Tuyen t) {
        try {
            return res(repo.saveAndFlush(t));
        } catch (DataIntegrityViolationException e) {
            var goc = String.valueOf(e.getMostSpecificCause().getMessage());
            if (goc.contains("v2_tuyen_ten_uq")) throw tenTrung(t.ten);
            // FK chặng: người khác vừa xoá một chặng giữa lúc ta kiểm và lúc ghi
            throw V2Support.loi(HttpStatus.CONFLICT, "changIds", "Dữ liệu vừa được người khác sửa hoặc xoá (chặng trong tuyến), tải lại trang rồi thử lại");
        }
    }

    private static ResponseStatusException tenTrung(String ten) {
        return V2Support.loi(HttpStatus.CONFLICT, "ten", "Tên tuyến \"" + ten + "\" đã có, hãy chọn tên khác");
    }

    Tuyen tim(UUID id) {
        return repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("tuyến này"));
    }

    private Map<UUID, Integer> soTourTheoChang(UUID tuyenId) {
        var m = new HashMap<UUID, Integer>();
        for (var row : tourRepo.demTourTheoChang(tuyenId)) m.put((UUID) row[0], ((Long) row[1]).intValue());
        return m;
    }

    static TuyenChangRes changRes(TuyenChang tc, Map<UUID, Integer> soTour) {
        var c = tc.chang;
        var b = c.bangGia;
        return new TuyenChangRes(tc.thuTu, c.id, c.ten, c.trangThai, c.diemDi.id, c.diemDi.ten, c.diemDen.id, c.diemDen.ten,
                b.giaNl, b.giaTe, b.giaEb, soTour.getOrDefault(c.id, 0));
    }

    private TuyenRes res(Tuyen t) {
        var soTour = soTourTheoChang(t.id);
        var changs = t.changs.stream().map(tc -> changRes(tc, soTour)).toList();
        var tourDung = tourRepo.dungTuyen(t.id).stream().map(x -> new TourTomTat(x.id, x.ten, x.trangThai)).toList();
        long nl = t.dieuChinhGia, te = t.dieuChinhGia, eb = t.dieuChinhGia;
        for (var c : changs) {
            nl += c.giaNl();
            te += c.giaTe();
            eb += c.giaEb();
        }
        List<NotRes> nots = notRepo.findAllByTuyenIdOrderByGioXuatPhatAscTaoLucAsc(t.id).stream().map(NotService::res).toList();
        return new TuyenRes(t.id, t.ten, t.mau, t.dieuChinhGia, t.trangThai, changs.size(), nots.size(), nl, te, eb, changs, nots, tourDung, t.version);
    }
}
