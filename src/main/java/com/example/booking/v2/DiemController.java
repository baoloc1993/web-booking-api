package com.example.booking.v2;

import com.example.booking.v2.V2Dto.DiemRequest;
import com.example.booking.v2.V2Dto.DiemRes;
import com.example.booking.v2.V2Dto.TrangThaiRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 14, AC-58) — chỉ /api/v2/admin/** nên đã được V2SecurityConfig bảo vệ.
@RestController
@RequestMapping("/api/v2/admin/diem")
@SecurityRequirement(name = "adminBasicAuth")
public class DiemController {

    private final DiemService service;

    DiemController(DiemService service) {
        this.service = service;
    }

    @GetMapping
    public List<DiemRes> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public DiemRes chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @PostMapping
    public ResponseEntity<DiemRes> themMoi(@Valid @RequestBody DiemRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public DiemRes capNhat(@PathVariable UUID id, @Valid @RequestBody DiemRequest req) {
        return service.capNhat(id, req);
    }

    @PutMapping("/{id}/trang-thai")
    public DiemRes doiTrangThai(@PathVariable UUID id, @Valid @RequestBody TrangThaiRequest req) {
        return service.doiTrangThai(id, req.trangThai(), req.version());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }
}
