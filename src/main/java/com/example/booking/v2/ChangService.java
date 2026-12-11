package com.example.booking.v2;

import com.example.booking.v2.V2Dto.ChangRequest;
import com.example.booking.v2.V2Dto.ChangRes;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.UUID;

// CMS v2 (vòng 15, AC-62/AC-63). Giá không lưu ở Chặng — đọc qua bảng giá.
@Service
@Transactional
class ChangService {

    private final ChangRepository repo;
    private final DiemRepository diemRepo;
    private final DichVuRepository dichVuRepo;
    private final LoaiXeRepository loaiXeRepo;
    private final BangGiaRepository bangGiaRepo;
    private final TuyenChangRepository tuyenChangRepo;

    ChangService(ChangRepository repo, DiemRepository diemRepo, DichVuRepository dichVuRepo,
                 LoaiXeRepository loaiXeRepo, BangGiaRepository bangGiaRepo, TuyenChangRepository tuyenChangRepo) {
        this.tuyenChangRepo = tuyenChangRepo;
        this.repo = repo;
        this.diemRepo = diemRepo;
        this.dichVuRepo = dichVuRepo;
        this.loaiXeRepo = loaiXeRepo;
        this.bangGiaRepo = bangGiaRepo;
    }

    @Transactional(readOnly = true)
    List<ChangRes> danhSach() {
        return repo.findAllByOrderByTaoLucAsc().stream().map(ChangService::res).toList();
    }

    @Transactional(readOnly = true)
    ChangRes chiTiet(UUID id) {
        return res(tim(id));
    }

    ChangRes themMoi(ChangRequest req) {
        var c = new Chang();
        gan(c, req);
        return luu(c);
    }

    ChangRes capNhat(UUID id, ChangRequest req) {
        var c = tim(id);
        V2Support.khoa(req.version(), c.version);
        gan(c, req);
        return luu(c);
    }

    ChangRes doiTrangThai(UUID id, String trangThai, Long version) {
        if (!Set.of("hoat_dong", "ngung").contains(trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Trạng thái không hợp lệ");
        }
        var c = tim(id);
        V2Support.khoa(version, c.version);
        c.trangThai = trangThai;
        return res(repo.saveAndFlush(c));
    }

    // Chặng còn Tuyến dùng → 409 nêu số + tên tuyến (AC-68a, trả nợ vòng 15). Một chặng dùng được ở nhiều tuyến.
    void xoa(UUID id) {
        var c = tim(id);
        var tuyen = tuyenChangRepo.findAllByChangIdOrderByTuyenTaoLucAsc(id).stream().map(tc -> tc.tuyen.ten).toList();
        V2Support.chanNeuDangDungKemTen(V2Support.liet((long) tuyen.size(), "tuyến"), "chặng này", tuyen);
        V2Support.xoaCoFk(repo, c);
    }

    private void gan(Chang c, ChangRequest req) {
        V2Support.sach("ten", req.ten());
        var di = diemRepo.findById(req.diemDiId())
                .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "diemDiId", "Điểm đi không tồn tại"));
        var den = diemRepo.findById(req.diemDenId())
                .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "diemDenId", "Điểm đến không tồn tại"));
        if (di.id.equals(den.id)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "diemDenId", "Điểm đến phải khác điểm đi");
        }
        var dv = dichVuRepo.findById(req.dichVuId())
                .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "dichVuId", "Dịch vụ không tồn tại"));
        var lx = loaiXeRepo.findById(req.loaiXeId())
                .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "loaiXeId", "Loại xe không tồn tại"));
        if (!lx.dichVu.id.equals(dv.id)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "loaiXeId", "Loại xe này không thuộc dịch vụ đã chọn");
        }
        var bg = bangGiaRepo.findById(req.bangGiaId())
                .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "bangGiaId", "Bảng giá không tồn tại"));
        if (!bg.dichVu.id.equals(dv.id) || !bg.loaiXe.id.equals(lx.id)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "bangGiaId", "Bảng giá này không khớp dịch vụ và loại xe đã chọn");
        }
        // Mục ngừng chỉ bị chặn khi CHỌN mới (bản ghi mới hoặc đổi sang mục khác) — chặng cũ đang trỏ vào
        // mục đã ngừng vẫn sửa được các field khác (cùng quy tắc vòng 14).
        chanNgung("diemDiId", "Điểm đi", c.diemDi == null || !c.diemDi.id.equals(di.id), di.trangThai);
        chanNgung("diemDenId", "Điểm đến", c.diemDen == null || !c.diemDen.id.equals(den.id), den.trangThai);
        chanNgung("dichVuId", "Dịch vụ", c.dichVu == null || !c.dichVu.id.equals(dv.id), dv.trangThai);
        chanNgung("loaiXeId", "Loại xe", c.loaiXe == null || !c.loaiXe.id.equals(lx.id), lx.trangThai);
        chanNgung("bangGiaId", "Bảng giá", c.bangGia == null || !c.bangGia.id.equals(bg.id), bg.trangThai);

        // Kiểm trùng TRƯỚC khi gán field: query exists tự flush entity đang dirty, nếu gán rồi mới kiểm thì
        // vi phạm UNIQUE nổ ngay trong câu query (ngoài try của luu) → 500 thay vì 409 (dogfood vòng 15, breaker).
        boolean trung = c.id == null
                ? repo.existsByDiemDiIdAndDiemDenIdAndDichVuIdAndLoaiXeIdAndBangGiaId(di.id, den.id, dv.id, lx.id, bg.id)
                : repo.existsByDiemDiIdAndDiemDenIdAndDichVuIdAndLoaiXeIdAndBangGiaIdAndIdNot(di.id, den.id, dv.id, lx.id, bg.id, c.id);
        if (trung) throw daCo();

        // Tên: bỏ trống hoặc trùng đúng tên tự sinh → tiếp tục tự sinh; khác → sửa tay, giữ nguyên.
        var tuSinh = di.ten + " → " + den.ten;
        var ten = V2Support.trimHoacNull(req.ten());
        if (ten == null || ten.equals(tuSinh)) {
            c.ten = tuSinh;
            c.tenSuaTay = false;
        } else {
            c.ten = ten;
            c.tenSuaTay = true;
        }
        c.diemDi = di;
        c.diemDen = den;
        c.dichVu = dv;
        c.loaiXe = lx;
        // Số ghế bỏ trống → copy từ loại xe tại lúc lưu (snapshot, không hồi tố — như Xe).
        c.soGhe = req.soGhe() != null ? req.soGhe() : lx.soCho;
        c.bangGia = bg;
        c.trangThai = req.trangThai();
    }

    private static void chanNgung(String truong, String nhan, boolean doi, String trangThai) {
        if (doi && "ngung".equals(trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, nhan + " này đang ngừng hoạt động, hãy chọn mục khác");
        }
    }

    // Hai người tạo cùng chặng đồng thời: UNIQUE 5 cột ở DB là chốt chặn cuối → 409, không 500.
    private ChangRes luu(Chang c) {
        try {
            return res(repo.saveAndFlush(c));
        } catch (DataIntegrityViolationException e) {
            throw daCo();
        }
    }

    private static ResponseStatusException daCo() {
        return V2Support.loi(HttpStatus.CONFLICT, "bangGiaId", "Chặng này đã có (cùng điểm đi, điểm đến, dịch vụ, loại xe và bảng giá)");
    }

    private Chang tim(UUID id) {
        return repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("chặng này"));
    }

    static ChangRes res(Chang c) {
        var b = c.bangGia;
        return new ChangRes(c.id, c.ten, c.tenSuaTay,
                c.diemDi.id, c.diemDi.ten, c.diemDi.ma, c.diemDi.trangThai,
                c.diemDen.id, c.diemDen.ten, c.diemDen.ma, c.diemDen.trangThai,
                c.dichVu.id, c.dichVu.ten, c.dichVu.trangThai,
                c.loaiXe.id, c.loaiXe.ten, c.loaiXe.trangThai, c.loaiXe.soCho,
                c.soGhe,
                b.id, b.ten, b.trangThai, b.giaNl, b.giaTe, b.giaEb, b.muaApDung, b.tuNgay, b.denNgay, c.trangThai, c.version);
    }
}
