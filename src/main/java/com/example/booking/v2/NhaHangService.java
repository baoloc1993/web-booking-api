package com.example.booking.v2;

import com.example.booking.v2.KhoDto.*;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

// CMS v2 (vòng 18, AC-76/78) — kho nhà hàng / quán cà phê. Món đối chiếu theo id (Tour chọn món qua FK).
@Service
@Transactional
class NhaHangService {

    private static final Set<String> TT = Set.of("hoat_dong", "ngung");

    private final NhaHangRepository repo;
    private final TourV2Repository tourRepo;
    private final TourV2LuuTruRepository luuTruRepo;
    private final EntityManager em;

    NhaHangService(NhaHangRepository repo, TourV2Repository tourRepo, TourV2LuuTruRepository luuTruRepo, EntityManager em) {
        this.em = em;
        this.repo = repo;
        this.tourRepo = tourRepo;
        this.luuTruRepo = luuTruRepo;
    }

    @Transactional(readOnly = true)
    List<NhaHangRes> danhSach() {
        var dung = luuTruRepo.tatCaNhaHang().stream().collect(Collectors.groupingBy(l -> l.nhaHang.id));
        return repo.findAllByOrderByTaoLucAsc().stream().map(n -> res(n, dung.getOrDefault(n.id, List.of()))).toList();
    }

    @Transactional(readOnly = true)
    NhaHangRes chiTiet(UUID id) {
        var n = repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("nhà hàng này"));
        return res(n, luuTruRepo.theoNhaHang(id));
    }

    NhaHangRes themMoi(NhaHangRequest req) {
        var n = new NhaHang();
        gan(n, req);
        return luu(n);
    }

    NhaHangRes capNhat(UUID id, NhaHangRequest req) {
        var n = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("nhà hàng này"));
        V2Support.khoa(req.version(), n.version);
        // Món là dòng con — chỉ đổi giá một món thì cha không "dơ" → ép tăng version
        V2Support.epTangPhienBan(em, n);
        gan(n, req);
        return luu(n);
    }

    NhaHangRes doiTrangThai(UUID id, String trangThai, Long version) {
        if (!TT.contains(trangThai)) throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Trạng thái không hợp lệ");
        var n = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("nhà hàng này"));
        V2Support.khoa(version, n.version);
        n.trangThai = trangThai;
        repo.saveAndFlush(n);
        return chiTiet(id);
    }

    void xoa(UUID id) {
        var n = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("nhà hàng này"));
        var tours = tourRepo.dungNhaHang(id);
        V2Support.chanNeuDangDungKemTen(V2Support.liet((long) tours.size(), "tour làm add-on"), "nhà hàng này", TourV2Service.tenGon(tours));
        V2Support.xoaCoFk(repo, n);
    }

    private NhaHangRes luu(NhaHang n) {
        try {
            repo.saveAndFlush(n);
        } catch (DataIntegrityViolationException e) {
            var goc = String.valueOf(e.getMostSpecificCause().getMessage());
            if (goc.contains("v2_nha_hang_ten_uq")) throw tenTrung(n.ten);
            throw V2Support.loi(HttpStatus.CONFLICT, "mons", "Dữ liệu vừa được người khác sửa, tải lại trang rồi thử lại");
        } catch (ObjectOptimisticLockingFailureException e) {
            throw V2Support.lechPhienBan();
        }
        return chiTiet(n.id);
    }

    private static ResponseStatusException tenTrung(String ten) {
        return V2Support.loi(HttpStatus.CONFLICT, "ten", "Tên nhà hàng \"" + ten + "\" đã có, hãy chọn tên khác");
    }

    private record MonDaKiem(NhaHangMon hienCo, String ten, long gia) {}

    private void gan(NhaHang n, NhaHangRequest req) {
        V2Support.sach("ten", req.ten());
        var ten = req.ten().trim();
        if (ten.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "ten", "Tên nhà hàng là bắt buộc");
        boolean trung = n.id == null ? repo.existsByTenIgnoreCase(ten) : repo.existsByTenIgnoreCaseAndIdNot(ten, n.id);
        if (trung) throw tenTrung(ten);

        var thanhPho = V2Support.thanhPhoHopLe("thanhPho", req.thanhPho());
        V2Support.sach("moTa", req.moTa());
        var anhBia = V2Support.urlAnhHopLe("anhBiaUrl", req.anhBiaUrl());

        V2Support.khongNull("mons", req.mons());
        var dsMon = req.mons();
        if (dsMon.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "mons", "Chưa có món ăn — thêm ít nhất một món/set");
        var hienCo = new HashMap<UUID, NhaHangMon>();
        n.mons.forEach(m -> hienCo.put(m.id, m));
        var daCoTen = new HashSet<String>();
        var daCoId = new HashSet<UUID>();
        var mons = new ArrayList<MonDaKiem>();
        for (int i = 0; i < dsMon.size(); i++) {
            var m = dsMon.get(i);
            var pf = "mons[" + i + "].";
            V2Support.sach(pf + "ten", m.ten());
            var tenMon = m.ten().trim();
            if (tenMon.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, pf + "ten", "Tên món là bắt buộc");
            if (!daCoTen.add(tenMon.toLowerCase())) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, pf + "ten", "Món \"" + tenMon + "\" đã có trong nhà hàng này");
            }
            NhaHangMon cu = null;
            if (m.id() != null) {
                cu = hienCo.get(m.id());
                if (cu == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, pf + "id", "Món không thuộc nhà hàng này, tải lại trang rồi thử lại");
                if (!daCoId.add(m.id())) throw V2Support.loi(HttpStatus.BAD_REQUEST, pf + "id", "Một món xuất hiện hai lần");
            }
            mons.add(new MonDaKiem(cu, tenMon, V2Support.giaHopLe(pf + "gia", m.gia(), 0)));
        }

        var goDi = n.mons.stream().filter(m -> !daCoId.contains(m.id)).toList();
        if (!goDi.isEmpty()) {
            var tours = tourRepo.dungMon(goDi.stream().map(m -> m.id).toList());
            if (!tours.isEmpty()) {
                throw V2Support.loi(HttpStatus.CONFLICT, "mons", "Không thể gỡ món: đang có " + tours.size() + " tour chọn ("
                        + String.join(", ", TourV2Service.tenGon(tours)) + "). Hãy bỏ chọn ở các tour đó trước.");
            }
        }

        n.ten = ten;
        n.thanhPho = thanhPho;
        n.loaiHinh = req.loaiHinh() == null ? "nha_hang" : req.loaiHinh();
        n.anhBiaUrl = anhBia;
        n.moTa = V2Support.trimHoacNull(req.moTa());
        n.trangThai = req.trangThai();

        n.mons.removeAll(goDi);
        for (int i = 0; i < mons.size(); i++) {
            var d = mons.get(i);
            var m = d.hienCo() != null ? d.hienCo() : new NhaHangMon();
            m.nhaHang = n;
            m.ten = d.ten();
            m.gia = d.gia();
            m.thuTu = i + 1;
            if (d.hienCo() == null) n.mons.add(m);
        }
    }

    static NhaHangRes res(NhaHang n, List<TourV2LuuTru> dung) {
        var soTour = dung.stream().filter(l -> l.nhaHangMon != null)
                .collect(Collectors.groupingBy(l -> l.nhaHangMon.id, Collectors.counting()));
        var mons = n.mons.stream().sorted(Comparator.comparingInt(m -> m.thuTu))
                .map(m -> new MonRes(m.id, m.ten, m.gia, soTour.getOrDefault(m.id, 0L).intValue())).toList();
        return new NhaHangRes(n.id, n.ten, n.thanhPho, n.loaiHinh, mons.size(), n.anhBiaUrl, n.moTa, n.trangThai, mons,
                KhachSanService.dungTheoTour(dung, l -> l.nhaHangMon == null ? "" : l.nhaHangMon.ten), n.version);
    }
}
