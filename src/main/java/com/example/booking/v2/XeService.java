package com.example.booking.v2;

import com.example.booking.v2.V2Dto.XeRequest;
import com.example.booking.v2.V2Dto.XeNotRes;
import com.example.booking.v2.V2Dto.XeRes;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

// CMS v2 (vòng 14, AC-57).
@Service
@Transactional
class XeService {

    private final XeRepository repo;
    private final LoaiXeRepository loaiXeRepo;

    private final NotRepository notRepo;
    private final BookingRepository bookingRepo;

    XeService(XeRepository repo, LoaiXeRepository loaiXeRepo, NotRepository notRepo, BookingRepository bookingRepo) {
        this.bookingRepo = bookingRepo;
        this.notRepo = notRepo;
        this.repo = repo;
        this.loaiXeRepo = loaiXeRepo;
    }

    @Transactional(readOnly = true)
    List<XeRes> danhSach() {
        return repo.findAllByOrderByTaoLucAsc().stream().map(XeService::res).toList();
    }

    @Transactional(readOnly = true)
    XeRes chiTiet(UUID id) {
        return res(tim(id));
    }

    // Vòng 30 (AC-134): khối "Nốt đang gán xe này" ở trang chi tiết Xe
    @Transactional(readOnly = true)
    List<XeNotRes> notDangGan(UUID id) {
        tim(id);
        return notRepo.findAllByXeIdOrderByTaoLucAsc(id).stream()
                .map(n -> new XeNotRes(n.id, n.tuyen.id, n.tuyen.ten, n.tuyen.mau, n.ten, n.gioXuatPhat.toString().substring(0, 5),
                        java.util.Arrays.asList(n.cacThu.split(",")), n.trangThai, n.xe.soGhe))
                .toList();
    }

    XeRes themMoi(XeRequest req) {
        var x = new Xe();
        gan(x, req);
        return luu(x);
    }

    XeRes capNhat(UUID id, XeRequest req) {
        var x = tim(id);
        V2Support.khoa(req.version(), x.version);
        // Giảm số ghế khi nốt dùng xe này còn booking chưa huỷ → bán vượt ghế (P1 vòng 24)
        int soGheMoi = req.soGhe();
        if (soGheMoi < x.soGhe) {
            V2Support.chanSuaNeuCoBooking(bookingRepo.dangDungXe(id), "xe này", "số ghế của xe");
        }
        gan(x, req);
        return luu(x);
    }

    XeRes doiTrangThai(UUID id, String trangThai, Long version) {
        if (!Set.of("dang_chay", "bao_tri", "ngung").contains(trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Trạng thái không hợp lệ");
        }
        var x = tim(id);
        V2Support.khoa(version, x.version);
        x.trangThai = trangThai;
        return res(repo.saveAndFlush(x));
    }

    // Xe còn Nốt dùng → 409 nêu số nốt + "Tuyến — Nốt" (AC-68a, vòng 16). Không còn nốt → xoá cứng.
    void xoa(UUID id) {
        var x = tim(id);
        var nots = notRepo.findAllByXeIdOrderByTaoLucAsc(id).stream().map(n -> n.tuyen.ten + " — " + n.ten).toList();
        V2Support.chanNeuDangDungKemTen(V2Support.liet((long) nots.size(), "nốt"), "xe này", nots);
        V2Support.xoaCoFk(repo, x);
    }

    private void gan(Xe x, XeRequest req) {
        V2Support.sach("bienKiemSoat", req.bienKiemSoat());
        V2Support.sach("hangXe", req.hangXe());
        V2Support.sach("soDangKiem", req.soDangKiem());
        // Chuẩn hoá biển số: trim + HOA + gộp khoảng trắng — "51b-12345" và "51B-12345" là một xe.
        var bks = req.bienKiemSoat().trim().toUpperCase().replaceAll("\\s+", " ");
        boolean trung = x.id == null ? repo.existsByBienKiemSoat(bks) : repo.existsByBienKiemSoatAndIdNot(bks, x.id);
        if (trung) {
            throw V2Support.loi(HttpStatus.CONFLICT, "bienKiemSoat", "Biển kiểm soát \"" + bks + "\" đã có trong danh sách xe");
        }
        var loai = loaiXeRepo.findById(req.loaiXeId())
                .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "loaiXeId", "Loại xe không tồn tại"));
        boolean doiLoai = x.loaiXe == null || !x.loaiXe.id.equals(loai.id);
        if (doiLoai && "ngung".equals(loai.trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "loaiXeId", "Loại xe này đang ngừng hoạt động, hãy chọn loại xe khác");
        }
        x.bienKiemSoat = bks;
        x.hangXe = V2Support.trimHoacNull(req.hangXe());
        x.loaiXe = loai;
        // Vòng 30: số ghế bắt buộc ở request (FE tự điền theo loại xe khi chọn loại) — server không còn tự copy.
        x.soGhe = req.soGhe();
        x.soDangKiem = V2Support.trimHoacNull(req.soDangKiem());
        x.hanDangKiem = req.hanDangKiem();
        x.giayDangKiemUrl = V2Support.urlAnhHopLe("giayDangKiemUrl", req.giayDangKiemUrl());   // chỉ /uploads/… của chính CMS và file phải tồn tại — trang chi tiết dùng làm href, không nhận javascript:/URL lạ
        x.trangThai = req.trangThai();
    }

    private XeRes luu(Xe x) {
        try {
            return res(repo.saveAndFlush(x));
        } catch (DataIntegrityViolationException e) {
            throw V2Support.loi(HttpStatus.CONFLICT, "bienKiemSoat", "Biển kiểm soát \"" + x.bienKiemSoat + "\" đã có trong danh sách xe");
        }
    }

    private Xe tim(UUID id) {
        return repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("xe này"));
    }

    static XeRes res(Xe x) {
        return new XeRes(x.id, x.bienKiemSoat, x.hangXe, x.loaiXe.id, x.loaiXe.ten, x.soGhe, x.soDangKiem, x.hanDangKiem, x.giayDangKiemUrl, x.trangThai, x.version);
    }
}
