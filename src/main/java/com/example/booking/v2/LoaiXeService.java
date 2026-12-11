package com.example.booking.v2;

import com.example.booking.v2.V2Dto.LoaiXeRequest;
import com.example.booking.v2.V2Dto.LoaiXeRes;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

// CMS v2 (vòng 14, AC-56).
@Service
@Transactional
class LoaiXeService {

    private final LoaiXeRepository repo;
    private final DichVuRepository dichVuRepo;
    private final XeRepository xeRepo;
    private final BangGiaRepository bangGiaRepo;
    private final ChangRepository changRepo;
    private final TourV2Repository tourRepo;

    LoaiXeService(LoaiXeRepository repo, DichVuRepository dichVuRepo, XeRepository xeRepo,
                  BangGiaRepository bangGiaRepo, ChangRepository changRepo, TourV2Repository tourRepo) {
        this.tourRepo = tourRepo;
        this.repo = repo;
        this.dichVuRepo = dichVuRepo;
        this.xeRepo = xeRepo;
        this.bangGiaRepo = bangGiaRepo;
        this.changRepo = changRepo;
    }

    @Transactional(readOnly = true)
    List<LoaiXeRes> danhSach() {
        return repo.findAllByOrderByTaoLucAsc().stream().map(LoaiXeService::res).toList();
    }

    @Transactional(readOnly = true)
    LoaiXeRes chiTiet(UUID id) {
        return res(tim(id));
    }

    LoaiXeRes themMoi(LoaiXeRequest req) {
        var l = new LoaiXe();
        gan(l, req);
        return res(repo.save(l));
    }

    LoaiXeRes capNhat(UUID id, LoaiXeRequest req) {
        var l = tim(id);
        V2Support.khoa(req.version(), l.version);
        gan(l, req);
        return res(repo.saveAndFlush(l));
    }

    LoaiXeRes doiTrangThai(UUID id, String trangThai, Long version) {
        if (!Set.of("hoat_dong", "ngung").contains(trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Trạng thái không hợp lệ");
        }
        var l = tim(id);
        V2Support.khoa(version, l.version);
        l.trangThai = trangThai;
        return res(repo.saveAndFlush(l));
    }

    void xoa(UUID id) {
        var l = tim(id);
        V2Support.chanNeuDangDungKemTen(V2Support.liet(
                (Long) xeRepo.countByLoaiXeId(id), "xe",
                (Long) bangGiaRepo.countByLoaiXeId(id), "bảng giá",
                (Long) changRepo.countByLoaiXeId(id), "chặng",
                (long) tourRepo.findAllByLoaiXeIdOrderByTen(id).size(), "tour"), "loại xe này",
                TourV2Service.tenGon(tourRepo.findAllByLoaiXeIdOrderByTen(id)));
        V2Support.xoaCoFk(repo, l);
    }

    private void gan(LoaiXe l, LoaiXeRequest req) {
        V2Support.sach("ten", req.ten());
        var dv = dichVuRepo.findById(req.dichVuId())
                .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "dichVuId", "Dịch vụ không tồn tại"));
        // Dịch vụ ngừng chỉ bị chặn khi CHỌN mới (bản ghi mới, hoặc đổi sang dịch vụ khác) — bản ghi
        // cũ đang trỏ vào dịch vụ đã ngừng vẫn sửa được các field khác.
        boolean doiDichVu = l.dichVu == null || !l.dichVu.id.equals(dv.id);
        if (doiDichVu && "ngung".equals(dv.trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "dichVuId", "Dịch vụ này đang ngừng hoạt động, hãy chọn dịch vụ khác");
        }
        // Đổi dịch vụ của loại xe đang có bảng giá/chặng dùng làm chúng lệch khớp mà không ai hay (AC-63b).
        // Các field khác (tên, số chỗ, trạng thái) vẫn sửa bình thường.
        if (l.id != null && doiDichVu) {
            var dem = V2Support.liet((Long) bangGiaRepo.countByLoaiXeId(l.id), "bảng giá",
                    (Long) changRepo.countByLoaiXeId(l.id), "chặng",
                    (long) tourRepo.findAllByLoaiXeIdOrderByTen(l.id).size(), "tour");
            if (!dem.isEmpty()) {
                throw V2Support.loi(HttpStatus.CONFLICT, "dichVuId",
                        "Đang có " + dem + " dùng loại xe này, hãy gỡ trước khi đổi dịch vụ");
            }
        }
        l.ten = req.ten().trim();
        l.soCho = req.soCho();
        l.dichVu = dv;
        l.trangThai = req.trangThai();
    }

    private LoaiXe tim(UUID id) {
        return repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("loại xe này"));
    }

    static LoaiXeRes res(LoaiXe l) {
        return new LoaiXeRes(l.id, l.ten, l.soCho, l.dichVu.id, l.dichVu.ten, l.dichVu.trangThai, l.trangThai, l.version);
    }
}
