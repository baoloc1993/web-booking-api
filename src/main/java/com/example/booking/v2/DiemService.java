package com.example.booking.v2;

import com.example.booking.v2.V2Dto.DiemRequest;
import com.example.booking.v2.V2Dto.DiemRes;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// CMS v2 (vòng 14, AC-58) — kho điểm dùng chung.
@Service
@Transactional
class DiemService {

    private static final String LOAI_THAM_QUAN = "tham_quan";

    private final DiemRepository repo;
    private final DiemAnhRepository anhRepo;
    private final ChangRepository changRepo;
    private final TourV2Repository tourRepo;
    private final EntityManager em;

    DiemService(DiemRepository repo, DiemAnhRepository anhRepo, ChangRepository changRepo, TourV2Repository tourRepo, EntityManager em) {
        this.em = em;
        this.tourRepo = tourRepo;
        this.repo = repo;
        this.anhRepo = anhRepo;
        this.changRepo = changRepo;
    }

    @Transactional(readOnly = true)
    List<DiemRes> danhSach() {
        var ds = repo.findAllByOrderByTaoLucAsc();
        var anh = anhTheoDiem(ds.stream().map(d -> d.id).toList());
        return ds.stream().map(d -> res(d, anh.getOrDefault(d.id, List.of()))).toList();
    }

    @Transactional(readOnly = true)
    DiemRes chiTiet(UUID id) {
        var d = tim(id);
        return res(d, anhTheoDiem(List.of(id)).getOrDefault(id, List.of()));
    }

    DiemRes themMoi(DiemRequest req) {
        var d = new Diem();
        gan(d, req);
        // Sinh mã trong CÙNG transaction với insert, sau khi giữ khoá theo tiền tố — hai người thêm
        // điểm cùng thành phố (hoặc hai thành phố cùng tiền tố) đồng thời không ra trùng mã.
        var tienTo = tienToMa(req.thanhPho());
        repo.khoaTienTo(tienTo);
        d.ma = String.format("%s-%03d", tienTo, repo.soLonNhat(tienTo) + 1);
        d = repo.saveAndFlush(d);
        if (req.anh() != null) thayAnh(d.id, req.anh());
        return chiTiet(d.id);
    }

    DiemRes capNhat(UUID id, DiemRequest req) {
        var d = tim(id);
        V2Support.khoa(req.version(), d.version);
        // Gallery (bảng diem_anh) ghi riêng, cha có thể không "dơ" → ép tăng version (V2Support.epTangPhienBan)
        V2Support.epTangPhienBan(em, d);
        gan(d, req);
        repo.save(d);
        // null = giữ nguyên gallery; danh sách (kể cả rỗng) = thay toàn bộ.
        if (req.anh() != null) thayAnh(id, req.anh());
        repo.flush();
        return chiTiet(id);
    }

    DiemRes doiTrangThai(UUID id, String trangThai, Long version) {
        if (!Set.of("hoat_dong", "ngung").contains(trangThai)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "trangThai", "Trạng thái không hợp lệ");
        }
        var d = tim(id);
        V2Support.khoa(version, d.version);
        d.trangThai = trangThai;
        repo.saveAndFlush(d);
        return chiTiet(id);
    }

    // Vòng 15: chặn khi còn Chặng dùng làm điểm đi hoặc điểm đến (đếm cả hai đầu) — không thì mồ côi Chặng.
    void xoa(UUID id) {
        var d = tim(id);
        V2Support.chanNeuDangDungKemTen(V2Support.liet(changRepo.countByDiemDiIdOrDiemDenId(id, id), "chặng",
                (long) tourRepo.findAllByDiemXuatPhatIdOrderByTen(id).size(), "tour làm điểm xuất phát",
                (long) tourRepo.dungDiemChon(id).size(), "tour chọn điểm này trong nội dung"), "điểm này",
                TourV2Service.tenGon(tourRepo.findAllByDiemXuatPhatIdOrderByTen(id), tourRepo.dungDiemChon(id)));
        anhRepo.deleteByDiemId(id);
        V2Support.xoaCoFk(repo, d);
    }

    private void gan(Diem d, DiemRequest req) {
        V2Support.sach("ten", req.ten());
        V2Support.sach("quocGia", req.quocGia());
        V2Support.sach("thanhPho", req.thanhPho());
        V2Support.sach("diaChi", req.diaChi());
        V2Support.sach("moTa", req.moTa());
        V2Support.sach("anhBiaUrl", req.anhBiaUrl());
        // Đổi loại điểm khiến điểm này lạc nhóm trong Tour đang chọn nó → 409 (nếu để lọt, lần lưu lại Tour kế tiếp mới 400: lỗi lộ sai chỗ)
        if (d.id != null && !req.loaiDiem().equals(d.loaiDiem)) {
            var lac = tourRepo.dungDiemChon(d.id).stream()
                    .filter(t -> t.diems.stream().anyMatch(x -> x.diem.id.equals(d.id) && !TourV2Service.hopNhom(x.nhom, req.loaiDiem())))
                    .toList();
            if (!lac.isEmpty()) {
                throw V2Support.loi(HttpStatus.CONFLICT, "loaiDiem", "Không thể đổi loại điểm: đang có " + lac.size()
                        + " tour chọn điểm này ở nhóm không hợp loại mới (" + String.join(", ", TourV2Service.tenGon(lac)) + "). Hãy bỏ chọn ở các tour đó trước.");
            }
        }
        d.ten = req.ten().trim();
        d.loaiDiem = req.loaiDiem();
        d.quocGia = req.quocGia().trim();
        d.thanhPho = req.thanhPho().trim();
        d.diaChi = V2Support.trimHoacNull(req.diaChi());
        d.moTa = V2Support.trimHoacNull(req.moTa());
        d.anhBiaUrl = V2Support.urlAnhHopLe("anhBiaUrl", req.anhBiaUrl());
        d.trangThai = req.trangThai();

        // Nửa toạ độ là rác: cả hai cùng có hoặc cùng trống.
        if ((req.viDo() == null) != (req.kinhDo() == null)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, req.viDo() == null ? "viDo" : "kinhDo",
                    "Cần cả vĩ độ và kinh độ, hoặc để trống cả hai");
        }
        d.viDo = req.viDo();
        d.kinhDo = req.kinhDo();

        // Khoảng giá chỉ tồn tại với điểm Thăm quan. Loại khác gửi lên thì bỏ (không giữ giá mồ côi);
        // đổi từ Thăm quan sang loại khác cũng tự xoá về NULL.
        if (LOAI_THAM_QUAN.equals(req.loaiDiem())) {
            if (req.giaTu() == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "giaTu", "Điểm thăm quan cần nhập giá từ");
            if (req.giaDen() == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "giaDen", "Điểm thăm quan cần nhập giá đến");
            if (req.giaTu().compareTo(req.giaDen()) > 0) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "giaDen", "Giá đến phải lớn hơn hoặc bằng giá từ");
            }
            d.giaTu = req.giaTu();
            d.giaDen = req.giaDen();
        } else {
            d.giaTu = null;
            d.giaDen = null;
        }
    }

    private void thayAnh(UUID diemId, List<String> urls) {
        V2Support.khongNull("anh", urls);
        anhRepo.deleteByDiemId(diemId);
        var moi = new ArrayList<DiemAnh>();
        int i = 0;
        for (var u : urls) {
            var url = V2Support.urlAnhHopLe("anh", u);
            if (url == null) continue;
            var a = new DiemAnh();
            a.diemId = diemId;
            a.url = url;
            a.thuTu = i++;
            moi.add(a);
        }
        anhRepo.saveAll(moi);
    }

    private Map<UUID, List<String>> anhTheoDiem(List<UUID> ids) {
        var kq = new HashMap<UUID, List<String>>();
        if (ids.isEmpty()) return kq;
        anhRepo.findByDiemIdInOrderByThuTuAsc(ids).stream()
                .sorted(Comparator.comparing((DiemAnh a) -> a.thuTu))
                .forEach(a -> kq.computeIfAbsent(a.diemId, k -> new ArrayList<>()).add(a.url));
        return kq;
    }

    // 3 chữ Latin đầu của thành phố (bỏ dấu, HOA). Ít hơn 3 → đệm X; không có chữ Latin nào
    // (vd tên kanji) → DIA. Quyết định ở DECISIONS.md 2026-09-19 pha I.
    static String tienToMa(String thanhPho) {
        var chu = V2Support.boDau(thanhPho).toUpperCase().replaceAll("[^A-Z]", "");
        if (chu.isEmpty()) return "DIA";
        return (chu + "XX").substring(0, 3);
    }

    private Diem tim(UUID id) {
        return repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("điểm này"));
    }

    static DiemRes res(Diem d, List<String> anh) {
        return new DiemRes(d.id, d.ma, d.ten, d.loaiDiem, d.quocGia, d.thanhPho, d.diaChi, d.viDo, d.kinhDo, d.moTa,
                d.anhBiaUrl, d.giaTu, d.giaDen, d.trangThai, anh, d.version);
    }
}
