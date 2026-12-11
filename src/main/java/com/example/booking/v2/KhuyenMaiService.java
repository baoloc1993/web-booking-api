package com.example.booking.v2;

import com.example.booking.v2.KhoDto.*;
import com.example.booking.v2.TourDto.ThamChieu;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.regex.Pattern;

// CMS v2 (vòng 18, AC-77) — danh mục khuyến mại. CHỈ khai báo: không engine giảm giá, không đếm lượt dùng.
// Đổi loại / đối tượng thì xoá sạch dòng con của nhánh cũ trong cùng transaction (không giữ tham chiếu mồ côi).
@Service
@Transactional
class KhuyenMaiService {

    private static final Set<String> TT = Set.of("hoat_dong", "ngung");
    private static final Pattern MA = Pattern.compile("^[A-Z0-9_-]{1,50}$");
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private final KhuyenMaiRepository repo;
    private final TourV2Repository tourRepo;
    private final TuyenRepository tuyenRepo;
    private final DichVuRepository dichVuRepo;
    private final EntityManager em;

    KhuyenMaiService(KhuyenMaiRepository repo, TourV2Repository tourRepo, TuyenRepository tuyenRepo, DichVuRepository dichVuRepo,
                     EntityManager em) {
        this.em = em;
        this.repo = repo;
        this.tourRepo = tourRepo;
        this.tuyenRepo = tuyenRepo;
        this.dichVuRepo = dichVuRepo;
    }

    @Transactional(readOnly = true)
    List<KhuyenMaiRes> danhSach() {
        return repo.findAllByOrderByTaoLucDesc().stream().map(KhuyenMaiService::res).toList();
    }

    @Transactional(readOnly = true)
    KhuyenMaiRes chiTiet(UUID id) {
        return res(tim(id));
    }

    KhuyenMaiRes themMoi(KhuyenMaiRequest req) {
        var k = new KhuyenMai();
        gan(k, req);
        return luu(k);
    }

    KhuyenMaiRes capNhat(UUID id, KhuyenMaiRequest req) {
        var k = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("chương trình khuyến mại này"));
        V2Support.khoa(req.version(), k.version);
        // Đối tượng/dịch vụ tặng là dòng con — chỉ đổi danh sách tour thì cha không "dơ" → ép tăng version
        V2Support.epTangPhienBan(em, k);
        gan(k, req);
        return luu(k);
    }

    KhuyenMaiRes doiTrangThai(UUID id, String trangThai, Long version) {
        if (!TT.contains(trangThai)) throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Trạng thái không hợp lệ");
        var k = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("chương trình khuyến mại này"));
        V2Support.khoa(version, k.version);
        k.trangThai = trangThai;
        return res(repo.saveAndFlush(k));
    }

    // Chưa có đơn hàng v2 dùng khuyến mại nên xoá được ngay; dòng con đi theo (cascade JPA + FK ON DELETE CASCADE).
    void xoa(UUID id) {
        V2Support.xoaCoFk(repo, repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("chương trình khuyến mại này")));
    }

    private KhuyenMaiRes luu(KhuyenMai k) {
        try {
            return res(repo.saveAndFlush(k));
        } catch (DataIntegrityViolationException e) {
            var goc = String.valueOf(e.getMostSpecificCause().getMessage());
            if (goc.contains("v2_khuyen_mai_ma_uq")) throw maTrung(k.ma);
            throw V2Support.loi(HttpStatus.CONFLICT, "doiTuong", "Tour, tuyến hay dịch vụ vừa được người khác sửa hoặc xoá, tải lại trang rồi thử lại");
        } catch (ObjectOptimisticLockingFailureException e) {
            throw V2Support.lechPhienBan();
        }
    }

    private static ResponseStatusException maTrung(String ma) {
        return V2Support.loi(HttpStatus.CONFLICT, "ma", "Mã \"" + ma + "\" đã có, hãy chọn mã khác");
    }

    // Toàn bộ kiểm tra chạy TRƯỚC khi gán field (query tự flush entity đang dirty — bài học dogfood vòng 15).
    private void gan(KhuyenMai k, KhuyenMaiRequest req) {
        V2Support.sach("ten", req.ten());
        var ten = req.ten().trim();
        if (ten.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "ten", "Tên chương trình là bắt buộc");
        V2Support.sach("ma", req.ma());
        V2Support.sach("dieuKien", req.dieuKien());

        // Mã tuỳ chọn: trống = "Tự động", không tính vào ràng buộc trùng. Có gõ → HOA, chỉ A–Z 0–9 _ -, UNIQUE không phân biệt hoa thường
        var ma = V2Support.trimHoacNull(req.ma());
        if (ma != null) {
            ma = ma.toUpperCase();
            if (!MA.matcher(ma).matches()) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "ma", "Mã chỉ gồm chữ A–Z, số 0–9, dấu gạch dưới và gạch ngang");
            }
            boolean trung = k.id == null ? repo.existsByMaIgnoreCase(ma) : repo.existsByMaIgnoreCaseAndIdNot(ma, k.id);
            if (trung) throw maTrung(ma);
        }

        Long giaTri = null;
        switch (req.loai()) {
            case "phan_tram" -> {
                if (req.giaTri() == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "giaTri", "Nhập phần trăm giảm");
                giaTri = (long) V2Support.nguyenTrongMien("giaTri", req.giaTri(), 1, 100, "Phần trăm giảm", 1);
            }
            case "so_tien_co_dinh" -> {
                if (req.giaTri() == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "giaTri", "Nhập số tiền giảm");
                giaTri = V2Support.giaHopLe("giaTri", req.giaTri(), 1);
            }
            default -> { /* tang_dich_vu: không có giá trị số */ }
        }

        Integer gioiHan = null;
        if (req.gioiHanLuot() != null) gioiHan = V2Support.nguyenTrongMien("gioiHanLuot", req.gioiHanLuot(), 1, 1_000_000_000, "Giới hạn lượt dùng", 1);

        V2Support.ngayHopLe("tuNgay", req.tuNgay());
        V2Support.ngayHopLe("denNgay", req.denNgay());
        if (req.denNgay().isBefore(req.tuNgay())) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "denNgay", "Đến ngày phải sau hoặc bằng Từ ngày");
        }

        V2Support.khongNull("tourIds", req.tourIds());
        V2Support.khongNull("tuyenIds", req.tuyenIds());
        V2Support.khongNull("dichVuIds", req.dichVuIds());

        // Đối tượng: chỉ nhánh khớp doiTuong được giữ; nhánh kia bị bỏ (frontend giữ trong bộ nhớ tới khi Lưu)
        var tours = new ArrayList<TourV2>();
        var tuyens = new ArrayList<Tuyen>();
        if ("tour_cu_the".equals(req.doiTuong())) {
            var ids = duyNhat("tourIds", req.tourIds(), "tour");
            if (ids.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "tourIds", "Chọn ít nhất một tour");
            var daChon = new HashSet<UUID>();
            k.doiTuongs.stream().filter(d -> d.tour != null).forEach(d -> daChon.add(d.tour.id));
            for (var id : ids) {
                var t = tourRepo.findById(id).orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "tourIds", "Có tour không tồn tại, tải lại trang rồi thử lại"));
                if ("ngung_ban".equals(t.trangThai) && !daChon.contains(id)) {
                    throw V2Support.loi(HttpStatus.BAD_REQUEST, "tourIds", "Tour \"" + t.ten + "\" đã ngừng bán, hãy chọn tour khác");
                }
                tours.add(t);
            }
        } else if ("tuyen_cu_the".equals(req.doiTuong())) {
            var ids = duyNhat("tuyenIds", req.tuyenIds(), "tuyến");
            if (ids.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "tuyenIds", "Chọn ít nhất một tuyến");
            var daChon = new HashSet<UUID>();
            k.doiTuongs.stream().filter(d -> d.tuyen != null).forEach(d -> daChon.add(d.tuyen.id));
            for (var id : ids) {
                var t = tuyenRepo.findById(id).orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "tuyenIds", "Có tuyến không tồn tại, tải lại trang rồi thử lại"));
                if ("ngung".equals(t.trangThai) && !daChon.contains(id)) {
                    throw V2Support.loi(HttpStatus.BAD_REQUEST, "tuyenIds", "Tuyến \"" + t.ten + "\" đang ngừng, hãy chọn tuyến khác");
                }
                tuyens.add(t);
            }
        }

        var dichVus = new ArrayList<DichVu>();
        if ("tang_dich_vu".equals(req.loai())) {
            var ids = duyNhat("dichVuIds", req.dichVuIds(), "dịch vụ");
            if (ids.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "dichVuIds", "Chọn ít nhất một dịch vụ được tặng");
            var daChon = new HashSet<UUID>();
            k.dichVus.forEach(d -> daChon.add(d.dichVu.id));
            for (var id : ids) {
                var dv = dichVuRepo.findById(id).orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "dichVuIds", "Có dịch vụ không tồn tại, tải lại trang rồi thử lại"));
                if ("ngung".equals(dv.trangThai) && !daChon.contains(id)) {
                    throw V2Support.loi(HttpStatus.BAD_REQUEST, "dichVuIds", "Dịch vụ \"" + dv.ten + "\" đang ngừng, hãy chọn dịch vụ khác");
                }
                dichVus.add(dv);
            }
        }

        k.ten = ten;
        k.ma = ma;
        k.loai = req.loai();
        k.giaTri = giaTri;
        k.doiTuong = req.doiTuong();
        k.gioiHanLuot = gioiHan;
        k.dieuKien = V2Support.trimHoacNull(req.dieuKien());
        k.tuNgay = req.tuNgay();
        k.denNgay = req.denNgay();
        k.trangThai = req.trangThai();

        k.doiTuongs.clear();
        for (var t : tours) {
            var d = new KhuyenMaiDoiTuong();
            d.khuyenMai = k; d.tour = t;
            k.doiTuongs.add(d);
        }
        for (var t : tuyens) {
            var d = new KhuyenMaiDoiTuong();
            d.khuyenMai = k; d.tuyen = t;
            k.doiTuongs.add(d);
        }
        k.dichVus.clear();
        for (var dv : dichVus) {
            var d = new KhuyenMaiDichVu();
            d.khuyenMai = k; d.dichVu = dv;
            k.dichVus.add(d);
        }
    }

    // Trùng id trong danh sách chọn = lỗi người gọi (frontend không sinh ra) → 400 đúng ô, không để UNIQUE nổ 500
    private static List<UUID> duyNhat(String truong, List<UUID> ids, String nhan) {
        var ds = ids == null ? List.<UUID>of() : ids;
        if (new HashSet<>(ds).size() != ds.size()) throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, "Một " + nhan + " không được chọn hai lần");
        return ds;
    }

    // Nêu tối đa 5 tên chương trình kèm trạng thái, phần còn lại rút thành "và N chương trình khác" (khuôn tenGon của Tour)
    static List<String> tenGon(List<KhuyenMai> ds) {
        var ten = ds.stream().map(x -> x.ten + " · " + ("hoat_dong".equals(x.trangThai) ? "Hoạt động" : "Ngừng")).toList();
        if (ten.size() <= 5) return ten;
        var kq = new ArrayList<>(ten.subList(0, 5));
        kq.add("và " + (ten.size() - 5) + " chương trình khác");
        return kq;
    }

    private KhuyenMai tim(UUID id) {
        return repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("chương trình khuyến mại này"));
    }

    static KhuyenMaiRes res(KhuyenMai k) {
        var homNay = LocalDate.now(VN);
        boolean hetHan = homNay.isAfter(k.denNgay);
        boolean dangChay = "hoat_dong".equals(k.trangThai) && !homNay.isBefore(k.tuNgay) && !hetHan;
        return new KhuyenMaiRes(k.id, k.ten, k.ma, k.loai, k.giaTri, k.doiTuong, k.gioiHanLuot, k.dieuKien, k.tuNgay, k.denNgay,
                k.trangThai, dangChay, hetHan,
                k.doiTuongs.stream().filter(d -> d.tour != null).map(d -> new ThamChieu(d.tour.id, d.tour.ten, d.tour.trangThai))
                        .sorted(Comparator.comparing(ThamChieu::ten)).toList(),
                k.doiTuongs.stream().filter(d -> d.tuyen != null).map(d -> new ThamChieu(d.tuyen.id, d.tuyen.ten, d.tuyen.trangThai))
                        .sorted(Comparator.comparing(ThamChieu::ten)).toList(),
                k.dichVus.stream().map(d -> new ThamChieu(d.dichVu.id, d.dichVu.ten, d.dichVu.trangThai))
                        .sorted(Comparator.comparing(ThamChieu::ten)).toList(), k.version);
    }
}
