package com.example.booking.admin;

import com.example.booking.admin.dto.AdminDestinationDetail;
import com.example.booking.admin.dto.AdminDestinationRequest;
import com.example.booking.opentour.DestinationEntity;
import com.example.booking.opentour.DestinationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

// CRM cho "Điểm đến yêu thích" ở trang chủ (bug fix: UI có sẵn nhưng thiếu CMS thật —
// dùng lại pattern SlideBannerService (vòng 28; trước là AdminSlideService), cùng repository với package opentour).
@Service
@Transactional
public class AdminDestinationService {

    private final DestinationRepository repository;

    public AdminDestinationService(DestinationRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<AdminDestinationDetail> danhSach() {
        return repository.findAllByOrderByThuTuAsc().stream().map(this::toDetail).toList();
    }

    @Transactional(readOnly = true)
    public AdminDestinationDetail chiTiet(UUID id) {
        return toDetail(timDiemDen(id));
    }

    public AdminDestinationDetail themMoi(AdminDestinationRequest req) {
        var diem = new DestinationEntity();
        int viTriMoi = repository.findTopByOrderByThuTuDesc().map(DestinationEntity::getThuTu).orElse(0) + 1;
        diem.setThuTu(viTriMoi);
        apply(diem, req, null);
        return toDetail(repository.save(diem));
    }

    public AdminDestinationDetail capNhat(UUID id, AdminDestinationRequest req) {
        var diem = timDiemDen(id);
        apply(diem, req, id);
        return toDetail(repository.save(diem));
    }

    public void xoa(UUID id) {
        repository.delete(timDiemDen(id));
    }

    public List<AdminDestinationDetail> doiViTri(UUID id, String huong) {
        var sorted = repository.findAllByOrderByThuTuAsc();
        int i = -1;
        for (int k = 0; k < sorted.size(); k++) {
            if (sorted.get(k).getId().equals(id)) { i = k; break; }
        }
        if (i < 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy điểm đến");
        int j = "len".equals(huong) ? i - 1 : i + 1;
        if (j < 0 || j >= sorted.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Đã ở đầu/cuối danh sách, không thể đổi vị trí thêm");
        }
        var a = sorted.get(i);
        var b = sorted.get(j);
        int thuTuA = a.getThuTu();
        int thuTuB = b.getThuTu();
        // Cùng lý do với SlideBannerService.doiViTri — diem_den.thu_tu không có UNIQUE
        // constraint hiện tại nhưng đi qua giá trị tạm cho nhất quán, tránh vỡ nếu sau
        // này thêm ràng buộc.
        a.setThuTu(-1);
        repository.saveAndFlush(a);
        b.setThuTu(thuTuA);
        repository.saveAndFlush(b);
        a.setThuTu(thuTuB);
        repository.saveAndFlush(a);
        return danhSach();
    }

    private DestinationEntity timDiemDen(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy điểm đến"));
    }

    private void apply(DestinationEntity diem, AdminDestinationRequest req, UUID idDangSua) {
        boolean slugTuSinh = req.slug() == null || req.slug().isBlank();
        String slug = slugTuSinh ? layTenSlugKhongTrung(toSlug(req.thanhPho()), idDangSua) : req.slug();
        if (!slugTuSinh) {
            repository.findBySlug(slug).ifPresent(existing -> {
                if (!existing.getId().equals(idDangSua)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Slug \"" + slug + "\" đã được dùng cho điểm đến khác");
                }
            });
        }
        diem.setThanhPho(req.thanhPho());
        diem.setSoTour(req.soTour());
        diem.setVung(req.vung());
        diem.setAnhUrl(req.anhUrl());
        diem.setSlug(slug);
        diem.setNoiDung(req.noiDung() == null ? null : String.join("\n", req.noiDung()));
    }

    // Slug tự sinh từ thanhPho không phải thứ admin nhập tay (form ẩn field này khi để
    // trống) — hai thành phố trùng tên (vd 2 "Phú Quốc" khác vùng) không nên bị chặn
    // bằng lỗi 409 nhắc "slug", tự thêm hậu tố -2/-3... thay vì bắt admin tự sửa
    // (phát hiện dogfood vai breaker, DECISIONS.md).
    private String layTenSlugKhongTrung(String slugGoc, UUID idDangSua) {
        String slug = slugGoc;
        int i = 2;
        while (true) {
            var trung = repository.findBySlug(slug);
            if (trung.isEmpty() || trung.get().getId().equals(idDangSua)) return slug;
            slug = slugGoc + "-" + i;
            i++;
        }
    }

    private String toSlug(String ten) {
        String noDiacritics = java.text.Normalizer.normalize(ten, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return noDiacritics.toLowerCase().trim()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-");
    }

    private AdminDestinationDetail toDetail(DestinationEntity d) {
        var noiDung = d.getNoiDung() == null || d.getNoiDung().isBlank()
                ? List.<String>of()
                : List.of(d.getNoiDung().split("\n"));
        return new AdminDestinationDetail(d.getId(), d.getThuTu(), d.getThanhPho(), d.getSoTour(), d.getVung(),
                d.getAnhUrl(), d.getSlug(), noiDung);
    }
}
