package com.example.booking.v2;

import com.example.booking.admin.dto.AdminSlideDetail;
import com.example.booking.admin.dto.AdminSlideRequest;
import com.example.booking.opentour.HeroSlideEntity;
import com.example.booking.opentour.HeroSlideRepository;
import com.example.booking.opentour.dto.HeroSlideSummary;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

// Vòng 28 (AC-127..AC-130) — Slide banner. MỘT service cho cả /api/admin/slides (v1) lẫn /api/v2/admin/slides (v2) và cho banner
// công khai: hai nơi ghi cùng bảng hero_slide mà luật validate khác nhau thì lệch ngay đúng chỗ vòng này đổi luật.
//   - v1 gọi với batBuocVersion=false (không gửi version = ghi đè như cũ, nhưng @Version vẫn tăng nên màn v2 đang mở sẽ 409);
//   - v2 gọi với batBuocVersion=true (thiếu → 400, lệch → 409).
@Service
@Transactional
public class SlideBannerService {

    private final HeroSlideRepository repo;
    private final EntityManager em;

    SlideBannerService(HeroSlideRepository repo, EntityManager em) {
        this.repo = repo;
        this.em = em;
    }

    // Thêm/đổi vị trí đụng cùng cột thu_tu UNIQUE: nhiều request đồng thời đọc cùng danh sách rồi ghi chồng lên nhau → vỡ UNIQUE (500).
    // Khoá tư vấn theo transaction (tự nhả khi commit) xếp chúng thành hàng; dogfood breaker vòng 28 (8–12 PUT thu-tu song song).
    private static final long KHOA_VI_TRI = 2_028_001L;

    private void khoaViTri() {
        em.createNativeQuery("select pg_advisory_xact_lock(:k)").setParameter("k", KHOA_VI_TRI).getSingleResult();
    }

    @Transactional(readOnly = true)
    public List<AdminSlideDetail> danhSach() {
        return repo.findAllByOrderByThuTuAsc().stream().map(SlideBannerService::toDetail).toList();
    }

    @Transactional(readOnly = true)
    public AdminSlideDetail chiTiet(UUID id) {
        return toDetail(repo.findById(id).orElseThrow(SlideBannerService::khongThay));
    }

    public AdminSlideDetail themMoi(AdminSlideRequest req, String nguoiDangNhap) {
        khoaViTri();
        var s = new HeroSlideEntity();
        gan(s, req, true);
        s.setNguoiDang(nguoiDangNhap);
        s.setThuTu(repo.findTopByOrderByThuTuDesc().map(HeroSlideEntity::getThuTu).orElse(0) + 1);
        return luu(s);
    }

    public AdminSlideDetail capNhat(UUID id, AdminSlideRequest req, String nguoiDangNhap, boolean batBuocVersion) {
        var s = repo.timVaKhoa(id).orElseThrow(SlideBannerService::khongThay);
        if (batBuocVersion || req.version() != null) V2Support.khoa(req.version(), s.getVersion());
        gan(s, req, false);
        s.setNguoiDang(nguoiDangNhap);
        return luu(s);
    }

    public void xoa(UUID id) {
        V2Support.xoaCoFk(repo, repo.timVaKhoa(id).orElseThrow(SlideBannerService::khongThay));
    }

    // Hoán đổi với slide liền kề. hero_slide.thu_tu có UNIQUE (V7) nên đi qua -1 tạm; mỗi bước là bulk UPDATE (không tăng version).
    public List<AdminSlideDetail> doiViTri(UUID id, String huong) {
        khoaViTri();
        var ds = repo.findAllByOrderByThuTuAsc();
        int i = -1;
        for (int k = 0; k < ds.size(); k++) if (ds.get(k).getId().equals(id)) { i = k; break; }
        if (i < 0) throw khongThay();
        int j = "len".equals(huong) ? i - 1 : i + 1;
        if (j < 0 || j >= ds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Đã ở đầu/cuối danh sách, không thể đổi vị trí thêm");
        }
        var a = ds.get(i);
        var b = ds.get(j);
        int ta = a.getThuTu(), tb = b.getThuTu();
        var idA = a.getId();
        var idB = b.getId();
        repo.datThuTu(idA, -1);
        repo.datThuTu(idB, ta);
        repo.datThuTu(idA, tb);
        return danhSach();
    }

    // ---- banner công khai (AC-130): slide Hoạt động theo Vị trí, KHUÔN JSON KHÔNG ĐỔI (giá vẫn là chuỗi định dạng sẵn) ----

    @Transactional(readOnly = true)
    public List<HeroSlideSummary> congKhai() {
        return repo.findAllByTrangThaiOrderByThuTuAsc("hoat_dong").stream().map(s -> new HeroSlideSummary(
                s.getId(), s.getTen(), nz(s.getMoTa()), nz(s.getLichKhoiHanh()),
                tienHoacMienPhi(s.getGiaCapDoi()),
                null,   // giá cá nhân là NỘI BỘ ("lưu trữ, không hiện trên banner") — không ra API công khai (review P1 vòng 28)
                tienHoacMienPhi(s.getGiaTreEm()),
                // nhập 0 = "Miễn phí" (V27 đổi chữ "Miễn phí" cũ thành 0 ở mọi cột giá)
                tienHoacMienPhi(s.getGiaTreDuoi2()),
                null,   // ghi chú là nội bộ — không ra banner (Authority chốt 2026-11-16)
                s.getAnhUrl())).toList();
    }

    private static String tienHoacMienPhi(Long vnd) {
        if (vnd == null) return null;
        return vnd == 0 ? "Miễn phí" : PublicTourV2Service.tien(vnd);
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    // ---- ghi ----

    private AdminSlideDetail luu(HeroSlideEntity s) {
        try {
            return toDetail(repo.saveAndFlush(s));
        } catch (ObjectOptimisticLockingFailureException e) {
            throw V2Support.lechPhienBan();
        } catch (DataIntegrityViolationException e) {
            // chỉ thu_tu UNIQUE (hai người thêm cùng lúc cùng nhận max+1) là "có người vừa thêm"; ràng buộc khác là lỗi thật → để 500 lộ ra log
            if (!String.valueOf(e.getMostSpecificCause().getMessage()).contains("thu_tu")) throw e;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vừa có người thêm/đổi slide, tải lại danh sách rồi thử lại");
        }
    }

    // Kiểm hết TRƯỚC khi gán field (query tự flush entity dirty — bài học dogfood vòng 15)
    private void gan(HeroSlideEntity s, AdminSlideRequest req, boolean moi) {
        V2Support.sach("tenAnh", req.tenAnh());
        V2Support.sach("ten", req.ten());
        V2Support.sach("moTa", req.moTa());
        V2Support.sach("lichKhoiHanh", req.lichKhoiHanh());
        V2Support.sach("ghiChu", req.ghiChu());
        if (!V2Support.coChuHienThi(req.tenAnh())) throw V2Support.loi(HttpStatus.BAD_REQUEST, "tenAnh", "Tên ảnh là bắt buộc");
        if (!V2Support.coChuHienThi(req.ten())) throw V2Support.loi(HttpStatus.BAD_REQUEST, "ten", "Tiêu đề là bắt buộc");
        if (req.anhUrl() == null || req.anhUrl().isBlank()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "anhUrl", "Bắt buộc chọn ảnh nền");
        // Ảnh chỉ kiểm khi ĐỔI: slide cũ có link ngoài / file lạ vẫn lưu được khi chỉ sửa chữ (dogfood vòng 28 challenge)
        var anh = req.anhUrl().trim();
        if (moi || !anh.equals(s.getAnhUrl())) anh = V2Support.anhHopLe("anhUrl", anh, true);
        var nl = gia("giaCapDoi", req.giaCapDoi());
        var ca = gia("giaCaNhan", req.giaCaNhan());
        var te = gia("giaTreEm", req.giaTreEm());
        var eb = gia("giaTreDuoi2", req.giaTreDuoi2());

        s.setAnhUrl(anh);
        s.setTenAnh(req.tenAnh().trim());
        s.setTen(req.ten().trim());
        s.setMoTa(V2Support.trimHoacNull(req.moTa()));
        s.setLichKhoiHanh(V2Support.trimHoacNull(req.lichKhoiHanh()));
        s.setGiaCapDoi(nl);
        s.setGiaCaNhan(ca);
        s.setGiaTreEm(te);
        s.setGiaTreDuoi2(eb);
        s.setGhiChu(V2Support.trimHoacNull(req.ghiChu()));
        s.setTrangThai(req.trangThai() == null ? "hoat_dong" : req.trangThai());
    }

    private static Long gia(String truong, BigDecimal v) {
        return v == null ? null : V2Support.giaHopLe(truong, v, 0);
    }

    private static ResponseStatusException khongThay() {
        return V2Support.khongTimThay("slide banner này");
    }

    private static AdminSlideDetail toDetail(HeroSlideEntity s) {
        return new AdminSlideDetail(s.getId(), s.getThuTu(), s.getAnhUrl(), s.getTenAnh(), s.getTen(), s.getMoTa(),
                s.getLichKhoiHanh(), s.getGiaCapDoi(), s.getGiaCaNhan(), s.getGiaTreEm(), s.getGiaTreDuoi2(),
                s.getGhiChu(), s.getTrangThai(), s.getNguoiDang(), s.getVersion());
    }
}
