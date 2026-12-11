package com.example.booking.v2;

import com.example.booking.v2.KhoDto.KhuyenMaiRequest;
import com.example.booking.v2.KhoDto.KhuyenMaiRes;
import com.example.booking.v2.V2Dto.TrangThaiRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 18, AC-77) — chỉ /api/v2/admin/** nên đã được V2SecurityConfig bảo vệ. Không có màn/endpoint chi tiết riêng
// (bản thiết kế không có) — GET /{id} chỉ để form Sửa nạp lại.
@RestController
@RequestMapping("/api/v2/admin/khuyen-mai")
@SecurityRequirement(name = "adminBasicAuth")
public class KhuyenMaiController {

    private final KhuyenMaiService service;

    KhuyenMaiController(KhuyenMaiService service) {
        this.service = service;
    }

    @GetMapping
    public List<KhuyenMaiRes> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public KhuyenMaiRes chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @PostMapping
    public ResponseEntity<KhuyenMaiRes> themMoi(@Valid @RequestBody KhuyenMaiRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public KhuyenMaiRes capNhat(@PathVariable UUID id, @Valid @RequestBody KhuyenMaiRequest req) {
        return service.capNhat(id, req);
    }

    @PutMapping("/{id}/trang-thai")
    public KhuyenMaiRes doiTrangThai(@PathVariable UUID id, @Valid @RequestBody TrangThaiRequest req) {
        return service.doiTrangThai(id, req.trangThai(), req.version());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }
}
