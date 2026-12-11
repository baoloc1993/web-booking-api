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

// CMS v2 (vòng 18, AC-75/78) — kho khách sạn. Lưu TRỌN (thông tin + loại phòng & giá + ảnh) trong một transaction.
// Loại phòng đối chiếu theo id (không thay toàn bộ): Tour chọn phòng qua FK nên đổi id = làm chết add-on.
@Service
@Transactional
class KhachSanService {

    private static final Set<String> TT = Set.of("hoat_dong", "ngung");

    private final KhachSanRepository repo;
    private final TourV2Repository tourRepo;
    private final TourV2LuuTruRepository luuTruRepo;
    private final EntityManager em;

    KhachSanService(KhachSanRepository repo, TourV2Repository tourRepo, TourV2LuuTruRepository luuTruRepo, EntityManager em) {
        this.em = em;
        this.repo = repo;
        this.tourRepo = tourRepo;
        this.luuTruRepo = luuTruRepo;
    }

    // ---- đọc ----

    @Transactional(readOnly = true)
    List<KhachSanRes> danhSach() {
        var dung = luuTruRepo.tatCaKhachSan().stream().collect(Collectors.groupingBy(l -> l.khachSan.id));
        return repo.findAllByOrderByTaoLucAsc().stream().map(k -> res(k, dung.getOrDefault(k.id, List.of()))).toList();
    }

    @Transactional(readOnly = true)
    KhachSanRes chiTiet(UUID id) {
        var k = tim(id);
        return res(k, luuTruRepo.theoKhachSan(id));
    }

    // ---- ghi ----

    KhachSanRes themMoi(KhachSanRequest req) {
        var k = new KhachSan();
        gan(k, req);
        return luu(k);
    }

    KhachSanRes capNhat(UUID id, KhachSanRequest req) {
        var k = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("khách sạn này"));
        V2Support.khoa(req.version(), k.version);
        // Loại phòng/ảnh là dòng con — chỉ đổi giá một phòng thì cha không "dơ" → ép tăng version
        V2Support.epTangPhienBan(em, k);
        gan(k, req);
        return luu(k);
    }

    // Chuyển Ngừng khi đang có Tour dùng: CẢNH BÁO, vẫn cho (chi tiết Tour đánh dấu "(đã ngừng)") — cảnh báo do frontend hỏi trước.
    KhachSanRes doiTrangThai(UUID id, String trangThai, Long version) {
        if (!TT.contains(trangThai)) throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Trạng thái không hợp lệ");
        var k = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("khách sạn này"));
        V2Support.khoa(version, k.version);
        k.trangThai = trangThai;
        repo.saveAndFlush(k);
        return chiTiet(id);
    }

    // Còn Tour dùng (mọi trạng thái, kể cả Nháp/Ngừng bán) → 409 nêu ≤5 tên + trạng thái. Phòng/ảnh con đi theo (cascade JPA + FK).
    void xoa(UUID id) {
        var k = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("khách sạn này"));
        var tours = tourRepo.dungKhachSan(id);
        V2Support.chanNeuDangDungKemTen(V2Support.liet((long) tours.size(), "tour làm add-on"), "khách sạn này", TourV2Service.tenGon(tours));
        V2Support.xoaCoFk(repo, k);
    }

    private KhachSanRes luu(KhachSan k) {
        try {
            repo.saveAndFlush(k);
        } catch (DataIntegrityViolationException e) {
            var goc = String.valueOf(e.getMostSpecificCause().getMessage());
            if (goc.contains("v2_khach_san_ten_uq")) throw tenTrung(k.ten);
            throw V2Support.loi(HttpStatus.CONFLICT, "phongs", "Dữ liệu vừa được người khác sửa, tải lại trang rồi thử lại");
        } catch (ObjectOptimisticLockingFailureException e) {
            throw V2Support.lechPhienBan();
        }
        return chiTiet(k.id);
    }

    private static ResponseStatusException tenTrung(String ten) {
        return V2Support.loi(HttpStatus.CONFLICT, "ten", "Tên khách sạn \"" + ten + "\" đã có, hãy chọn tên khác");
    }

    private record PhongDaKiem(KhachSanPhong hienCo, String ten, int sucChua, long giaDem) {}

    // Toàn bộ kiểm tra chạy TRƯỚC khi gán field: query tự flush entity đang dirty (bài học dogfood vòng 15).
    private void gan(KhachSan k, KhachSanRequest req) {
        V2Support.sach("ten", req.ten());
        var ten = req.ten().trim();
        if (ten.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "ten", "Tên khách sạn là bắt buộc");
        boolean trung = k.id == null ? repo.existsByTenIgnoreCase(ten) : repo.existsByTenIgnoreCaseAndIdNot(ten, k.id);
        if (trung) throw tenTrung(ten);

        var thanhPho = V2Support.thanhPhoHopLe("thanhPho", req.thanhPho());
        V2Support.sach("diaChi", req.diaChi());
        V2Support.sach("moTa", req.moTa());
        V2Support.sach("maOta", req.maOta());
        int hangSao = V2Support.nguyenTrongMien("hangSao", req.hangSao(), 1, 5, "Hạng sao", 3);
        long phuPhiTreEm = req.phuPhiTreEm() == null ? 0 : V2Support.giaHopLe("phuPhiTreEm", req.phuPhiTreEm(), 0);
        long phuThuPhongDon = req.phuThuPhongDon() == null ? 0 : V2Support.giaHopLe("phuThuPhongDon", req.phuThuPhongDon(), 0);

        var nguon = req.nguonOta() == null ? "khong_ket_noi" : req.nguonOta();
        String maOta = null;
        if (!"khong_ket_noi".equals(nguon)) {
            maOta = V2Support.trimHoacNull(req.maOta());
            if (maOta == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "maOta", "Nhập mã OTA khi chọn nhà cung cấp OTA");
        }
        var anhBia = V2Support.urlAnhHopLe("anhBiaUrl", req.anhBiaUrl());
        var anh = new ArrayList<String>();
        V2Support.khongNull("anh", req.anh());
        for (var u : req.anh() == null ? List.<String>of() : req.anh()) {
            var url = V2Support.urlAnhHopLe("anh", u);
            if (url != null) anh.add(url);
        }

        // Loại phòng: ≥1 dòng; tên không trùng (không phân biệt hoa thường); id phải thuộc khách sạn này
        V2Support.khongNull("phongs", req.phongs());
        var dsPhong = req.phongs();
        if (dsPhong.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "phongs", "Chưa có loại phòng — thêm ít nhất một loại phòng");
        var hienCo = new HashMap<UUID, KhachSanPhong>();
        k.phongs.forEach(p -> hienCo.put(p.id, p));
        var daCoTen = new HashSet<String>();
        var daCoId = new HashSet<UUID>();
        var phongs = new ArrayList<PhongDaKiem>();
        for (int i = 0; i < dsPhong.size(); i++) {
            var p = dsPhong.get(i);
            var pf = "phongs[" + i + "].";
            V2Support.sach(pf + "ten", p.ten());
            var tenPhong = p.ten().trim();
            if (tenPhong.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, pf + "ten", "Tên loại phòng là bắt buộc");
            if (!daCoTen.add(tenPhong.toLowerCase())) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, pf + "ten", "Tên loại phòng \"" + tenPhong + "\" đã có trong khách sạn này");
            }
            KhachSanPhong cu = null;
            if (p.id() != null) {
                cu = hienCo.get(p.id());
                if (cu == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, pf + "id", "Loại phòng không thuộc khách sạn này, tải lại trang rồi thử lại");
                if (!daCoId.add(p.id())) throw V2Support.loi(HttpStatus.BAD_REQUEST, pf + "id", "Một loại phòng xuất hiện hai lần");
            }
            phongs.add(new PhongDaKiem(cu, tenPhong, V2Support.nguyenTrongMien(pf + "sucChua", p.sucChua(), 1, 20, "Sức chứa", 2),
                    V2Support.giaHopLe(pf + "giaDem", p.giaDem(), 0)));
        }

        // Gỡ loại phòng đang được Tour chọn → 409 (không còn giá để hiện, tham chiếu chết) — khác chuyển Ngừng
        var goDi = k.phongs.stream().filter(p -> !daCoId.contains(p.id)).toList();
        if (!goDi.isEmpty()) {
            var tours = tourRepo.dungPhong(goDi.stream().map(p -> p.id).toList());
            if (!tours.isEmpty()) {
                throw V2Support.loi(HttpStatus.CONFLICT, "phongs", "Không thể gỡ loại phòng: đang có " + tours.size() + " tour chọn ("
                        + String.join(", ", TourV2Service.tenGon(tours)) + "). Hãy bỏ chọn ở các tour đó trước.");
            }
        }

        k.ten = ten;
        k.thanhPho = thanhPho;
        k.diaChi = V2Support.trimHoacNull(req.diaChi());
        k.hangSao = hangSao;
        k.phuPhiTreEm = phuPhiTreEm;
        k.phuThuPhongDon = phuThuPhongDon;
        k.nguonOta = nguon;
        k.maOta = maOta;
        k.anhBiaUrl = anhBia;
        k.moTa = V2Support.trimHoacNull(req.moTa());
        k.trangThai = req.trangThai();

        k.phongs.removeAll(goDi);
        for (int i = 0; i < phongs.size(); i++) {
            var d = phongs.get(i);
            var p = d.hienCo() != null ? d.hienCo() : new KhachSanPhong();
            p.khachSan = k;
            p.ten = d.ten();
            p.sucChua = d.sucChua();
            p.giaDem = d.giaDem();
            p.thuTu = i + 1;
            if (d.hienCo() == null) k.phongs.add(p);
        }
        if (req.anh() != null) {
            k.anhs.clear();
            for (int i = 0; i < anh.size(); i++) {
                var a = new KhachSanAnh();
                a.khachSan = k; a.url = anh.get(i); a.thuTu = i;
                k.anhs.add(a);
            }
        }
    }

    private KhachSan tim(UUID id) {
        return repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("khách sạn này"));
    }

    static List<TourDungLuuTru> dungTheoTour(List<TourV2LuuTru> rows, java.util.function.Function<TourV2LuuTru, String> nhanDong) {
        var theoTour = new LinkedHashMap<UUID, List<TourV2LuuTru>>();
        rows.stream().sorted(Comparator.comparing((TourV2LuuTru l) -> l.tour.ten.toLowerCase()))
                .forEach(l -> theoTour.computeIfAbsent(l.tour.id, x -> new ArrayList<>()).add(l));
        return theoTour.values().stream().map(ls -> {
            var t = ls.get(0).tour;
            var dong = ls.stream().map(nhanDong).sorted().collect(Collectors.joining(", "));
            return new TourDungLuuTru(t.id, t.ten, t.trangThai, t.soNgay, t.soDem, dong);
        }).toList();
    }

    static KhachSanRes res(KhachSan k, List<TourV2LuuTru> dung) {
        var soTour = dung.stream().filter(l -> l.khachSanPhong != null)
                .collect(Collectors.groupingBy(l -> l.khachSanPhong.id, Collectors.counting()));
        var phongs = k.phongs.stream().sorted(Comparator.comparingInt(p -> p.thuTu))
                .map(p -> new PhongRes(p.id, p.ten, p.sucChua, p.giaDem, soTour.getOrDefault(p.id, 0L).intValue())).toList();
        return new KhachSanRes(k.id, k.ten, k.thanhPho, k.diaChi, k.hangSao, k.phuPhiTreEm, k.phuThuPhongDon, k.nguonOta, k.maOta,
                "Chưa đồng bộ", k.anhBiaUrl, k.moTa, k.trangThai, phongs,
                k.anhs.stream().sorted(Comparator.comparingInt(a -> a.thuTu)).map(a -> a.url).toList(),
                dungTheoTour(dung, l -> l.khachSanPhong == null ? "" : l.khachSanPhong.ten), k.version);
    }
}
