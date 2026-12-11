package com.example.booking.v2;

import com.example.booking.v2.KhoDto.KhachSanRequest;
import com.example.booking.v2.KhoDto.KhachSanRes;
import com.example.booking.v2.V2Dto.TrangThaiRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 18, AC-75) — chỉ /api/v2/admin/** nên đã được V2SecurityConfig bảo vệ.
@RestController
@RequestMapping("/api/v2/admin/khach-san")
@SecurityRequirement(name = "adminBasicAuth")
public class KhachSanController {

    private final KhachSanService service;

    KhachSanController(KhachSanService service) {
        this.service = service;
    }

    @GetMapping
    public List<KhachSanRes> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public KhachSanRes chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @PostMapping
    public ResponseEntity<KhachSanRes> themMoi(@Valid @RequestBody KhachSanRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public KhachSanRes capNhat(@PathVariable UUID id, @Valid @RequestBody KhachSanRequest req) {
        return service.capNhat(id, req);
    }

    @PutMapping("/{id}/trang-thai")
    public KhachSanRes doiTrangThai(@PathVariable UUID id, @Valid @RequestBody TrangThaiRequest req) {
        return service.doiTrangThai(id, req.trangThai(), req.version());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }
}
