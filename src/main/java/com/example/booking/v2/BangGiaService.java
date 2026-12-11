package com.example.booking.v2;

import com.example.booking.v2.V2Dto.BangGiaRequest;
import com.example.booking.v2.V2Dto.BangGiaRes;
import com.example.booking.v2.V2Dto.ChangTomTat;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.UUID;

// CMS v2 (vòng 15, AC-61/AC-63).
@Service
@Transactional
class BangGiaService {

    private final BangGiaRepository repo;
    private final DichVuRepository dichVuRepo;
    private final LoaiXeRepository loaiXeRepo;
    private final ChangRepository changRepo;
    private final TourV2Repository tourRepo;

    BangGiaService(BangGiaRepository repo, DichVuRepository dichVuRepo, LoaiXeRepository loaiXeRepo, ChangRepository changRepo,
                   TourV2Repository tourRepo) {
        this.tourRepo = tourRepo;
        this.repo = repo;
        this.dichVuRepo = dichVuRepo;
        this.loaiXeRepo = loaiXeRepo;
        this.changRepo = changRepo;
    }

    @Transactional(readOnly = true)
    List<BangGiaRes> danhSach() {
        return repo.findAllByOrderByTaoLucAsc().stream().map(b -> res(b, List.of(), List.of())).toList();
    }

    @Transactional(readOnly = true)
    BangGiaRes chiTiet(UUID id) {
        var b = tim(id);
        var chang = changRepo.findAllByBangGiaIdOrderByTaoLucAsc(id).stream()
                .map(c -> new ChangTomTat(c.id, c.ten, c.trangThai)).toList();
        // Vòng 30 (AC-135, C6): khối "Chặng / Tour đang dùng bảng giá này" — tour dùng bảng giá làm giá bán hoặc làm add-on
        var tours = new java.util.LinkedHashMap<UUID, TourDto.TourTomTat>();
        tourRepo.findAllByBangGiaIdOrderByTen(id).forEach(t -> tours.put(t.id, new TourDto.TourTomTat(t.id, t.ten, t.trangThai)));
        tourRepo.dungBangGiaAddon(id).forEach(t -> tours.putIfAbsent(t.id, new TourDto.TourTomTat(t.id, t.ten, t.trangThai)));
        return res(b, chang, List.copyOf(tours.values()));
    }

    BangGiaRes themMoi(BangGiaRequest req) {
        var b = new BangGia();
        gan(b, req);
        return luu(b);
    }

    BangGiaRes capNhat(UUID id, BangGiaRequest req) {
        var b = tim(id);
        V2Support.khoa(req.version(), b.version);
        gan(b, req);
        return luu(b);
    }

    BangGiaRes doiTrangThai(UUID id, String trangThai, Long version) {
        if (!Set.of("hoat_dong", "ngung").contains(trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Trạng thái không hợp lệ");
        }
        var b = tim(id);
        V2Support.khoa(version, b.version);
        b.trangThai = trangThai;
        repo.saveAndFlush(b);
        return chiTiet(id);
    }

    void xoa(UUID id) {
        var b = tim(id);
        V2Support.chanNeuDangDungKemTen(V2Support.liet(changRepo.countByBangGiaId(id), "chặng",
                (long) tourRepo.findAllByBangGiaIdOrderByTen(id).size(), "tour làm giá bán",
                (long) tourRepo.dungBangGiaAddon(id).size(), "tour làm bảng giá add-on"), "bảng giá này",
                TourV2Service.tenGon(tourRepo.findAllByBangGiaIdOrderByTen(id), tourRepo.dungBangGiaAddon(id)));
        V2Support.xoaCoFk(repo, b);
    }

    private void gan(BangGia b, BangGiaRequest req) {
        V2Support.sach("ten", req.ten());
        var ten = req.ten().trim();
        if (ten.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "ten", "Tên bảng giá là bắt buộc");
        boolean trung = b.id == null ? repo.existsByTenIgnoreCase(ten) : repo.existsByTenIgnoreCaseAndIdNot(ten, b.id);
        if (trung) throw tenTrung(ten);

        var dv = dichVuRepo.findById(req.dichVuId())
                .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "dichVuId", "Dịch vụ không tồn tại"));
        var lx = loaiXeRepo.findById(req.loaiXeId())
                .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "loaiXeId", "Loại xe không tồn tại"));
        if (!lx.dichVu.id.equals(dv.id)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "loaiXeId", "Loại xe này không thuộc dịch vụ đã chọn");
        }
        boolean doiDv = b.dichVu == null || !b.dichVu.id.equals(dv.id);
        boolean doiLx = b.loaiXe == null || !b.loaiXe.id.equals(lx.id);
        if (doiDv && "ngung".equals(dv.trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "dichVuId", "Dịch vụ này đang ngừng hoạt động, hãy chọn dịch vụ khác");
        }
        if (doiLx && "ngung".equals(lx.trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "loaiXeId", "Loại xe này đang ngừng hoạt động, hãy chọn loại xe khác");
        }
        // Đổi dịch vụ/loại xe của bảng giá đang có chặng dùng làm chặng lệch khớp mà không ai hay (AC-63b).
        if (b.id != null && (doiDv || doiLx)) {
            long n = changRepo.countByBangGiaId(b.id);
            if (n > 0) {
                throw V2Support.loi(HttpStatus.CONFLICT, doiDv ? "dichVuId" : "loaiXeId",
                        "Đang có " + n + " chặng hoặc tour dùng bảng giá này, hãy gỡ trước khi đổi dịch vụ hoặc loại xe");
            }
        }
        long nl = V2Support.giaHopLe("giaNl", req.giaNl(), 1);
        long te = V2Support.giaHopLe("giaTe", req.giaTe(), 0);
        long eb = V2Support.giaHopLe("giaEb", req.giaEb(), 0);
        V2Support.ngayHopLe("tuNgay", req.tuNgay());
        V2Support.ngayHopLe("denNgay", req.denNgay());
        if (req.denNgay().isBefore(req.tuNgay())) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "denNgay", "Đến ngày phải sau hoặc bằng Từ ngày");
        }
        b.ten = ten;
        b.dichVu = dv;
        b.loaiXe = lx;
        b.giaNl = nl;
        b.giaTe = te;
        b.giaEb = eb;
        b.muaApDung = req.muaApDung();
        b.tuNgay = req.tuNgay();
        b.denNgay = req.denNgay();
        b.trangThai = req.trangThai();
    }

    // Hai người tạo cùng tên đồng thời: UNIQUE lower(ten) ở DB là chốt chặn cuối → 409 đúng ô Tên.
    private BangGiaRes luu(BangGia b) {
        try {
            var saved = repo.saveAndFlush(b);
            return chiTiet(saved.id);
        } catch (DataIntegrityViolationException e) {
            throw tenTrung(b.ten);
        }
    }

    private static ResponseStatusException tenTrung(String ten) {
        return V2Support.loi(HttpStatus.CONFLICT, "ten", "Tên \"" + ten + "\" đã có bảng giá khác dùng, hãy chọn tên khác");
    }

    private BangGia tim(UUID id) {
        return repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("bảng giá này"));
    }

    static BangGiaRes res(BangGia b, List<ChangTomTat> chang, List<TourDto.TourTomTat> tour) {
        return new BangGiaRes(b.id, b.ten, b.dichVu.id, b.dichVu.ten, b.dichVu.trangThai,
                b.loaiXe.id, b.loaiXe.ten, b.loaiXe.trangThai, b.loaiXe.soCho,
                b.giaNl, b.giaTe, b.giaEb, b.muaApDung, b.tuNgay, b.denNgay, b.trangThai, chang, tour, b.version);
    }
}
