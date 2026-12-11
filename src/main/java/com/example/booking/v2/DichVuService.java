package com.example.booking.v2;

import com.example.booking.v2.V2Dto.DichVuRequest;
import com.example.booking.v2.V2Dto.DichVuRes;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

// CMS v2 (vòng 14, AC-55). Viết riêng cho v2 — không dùng lại service v1.
@Service
@Transactional
class DichVuService {

    private final DichVuRepository repo;
    private final LoaiXeRepository loaiXeRepo;
    private final BangGiaRepository bangGiaRepo;
    private final ChangRepository changRepo;
    private final TourV2Repository tourRepo;
    private final KhuyenMaiRepository khuyenMaiRepo;

    DichVuService(DichVuRepository repo, LoaiXeRepository loaiXeRepo, BangGiaRepository bangGiaRepo, ChangRepository changRepo,
                  TourV2Repository tourRepo, KhuyenMaiRepository khuyenMaiRepo) {
        this.tourRepo = tourRepo;
        this.khuyenMaiRepo = khuyenMaiRepo;
        this.repo = repo;
        this.loaiXeRepo = loaiXeRepo;
        this.bangGiaRepo = bangGiaRepo;
        this.changRepo = changRepo;
    }

    @Transactional(readOnly = true)
    List<DichVuRes> danhSach() {
        return repo.findAllByOrderByTaoLucAsc().stream().map(DichVuService::res).toList();
    }

    @Transactional(readOnly = true)
    DichVuRes chiTiet(UUID id) {
        return res(tim(id));
    }

    DichVuRes themMoi(DichVuRequest req) {
        var d = new DichVu();
        gan(d, req);
        return luu(d);
    }

    DichVuRes capNhat(UUID id, DichVuRequest req) {
        var d = tim(id);
        V2Support.khoa(req.version(), d.version);
        gan(d, req);
        return luu(d);
    }

    DichVuRes doiTrangThai(UUID id, String trangThai, Long version) {
        if (!Set.of("hoat_dong", "ngung").contains(trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Trạng thái không hợp lệ");
        }
        var d = tim(id);
        V2Support.khoa(version, d.version);
        d.trangThai = trangThai;
        return res(repo.saveAndFlush(d));
    }

    void xoa(UUID id) {
        var d = tim(id);
        // Liệt kê từng loại đang dùng (loại xe, bảng giá, chặng, tour, khuyến mại) để người xoá biết gỡ cái nào trước.
        var khuyenMai = khuyenMaiRepo.dungDichVu(id);
        var tenDung = new java.util.ArrayList<>(TourV2Service.tenGon(tourRepo.findAllByDichVuIdOrderByTen(id), tourRepo.dungDichVuAddon(id)));
        tenDung.addAll(KhuyenMaiService.tenGon(khuyenMai));
        V2Support.chanNeuDangDungKemTen(V2Support.liet(
                (Long) loaiXeRepo.countByDichVuId(id), "loại xe",
                (Long) bangGiaRepo.countByDichVuId(id), "bảng giá",
                (Long) changRepo.countByDichVuId(id), "chặng",
                (long) tourRepo.findAllByDichVuIdOrderByTen(id).size(), "tour",
                (long) tourRepo.dungDichVuAddon(id).size(), "tour làm add-on",
                (long) khuyenMai.size(), "chương trình khuyến mại"), "dịch vụ này", tenDung);
        V2Support.xoaCoFk(repo, d);
    }

    private void gan(DichVu d, DichVuRequest req) {
        V2Support.sach("ten", req.ten());
        V2Support.sach("ma", req.ma());
        d.ten = req.ten().trim();
        // Mã bỏ trống → sinh từ tên; người nhập tay thì chuẩn hoá về cùng dạng. Sinh ở service
        // (không phải DB default) để người nhập ghi đè được.
        var nguon = V2Support.trimHoacNull(req.ma()) != null ? req.ma() : req.ten();
        var ma = V2Support.chuanHoaMa(nguon);
        if (ma.isEmpty()) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "ma", "Không sinh được mã từ tên này, hãy nhập mã bằng chữ hoặc số");
        }
        boolean trung = d.id == null ? repo.existsByMa(ma) : repo.existsByMaAndIdNot(ma, d.id);
        if (trung) {
            throw V2Support.loi(HttpStatus.CONFLICT, "ma", "Mã \"" + ma + "\" đã tồn tại, hãy chọn mã khác");
        }
        d.ma = ma;
        d.trangThai = req.trangThai();
    }

    // Hai người lưu cùng mã đồng thời: UNIQUE ở DB là chốt chặn cuối → dịch thành 409 đúng ô.
    private DichVuRes luu(DichVu d) {
        try {
            return res(repo.saveAndFlush(d));
        } catch (DataIntegrityViolationException e) {
            throw V2Support.loi(HttpStatus.CONFLICT, "ma", "Mã \"" + d.ma + "\" đã tồn tại, hãy chọn mã khác");
        }
    }

    private DichVu tim(UUID id) {
        return repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("dịch vụ này"));
    }

    static DichVuRes res(DichVu d) {
        return new DichVuRes(d.id, d.ma, d.ten, d.trangThai, d.version);
    }
}
