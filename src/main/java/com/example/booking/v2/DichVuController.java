package com.example.booking.v2;

import com.example.booking.v2.V2Dto.DichVuRequest;
import com.example.booking.v2.V2Dto.DichVuRes;
import com.example.booking.v2.V2Dto.TrangThaiRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 14, AC-55) — chỉ /api/v2/admin/** nên đã được V2SecurityConfig bảo vệ.
@RestController
@RequestMapping("/api/v2/admin/dich-vu")
@SecurityRequirement(name = "adminBasicAuth")
public class DichVuController {

    private final DichVuService service;

    DichVuController(DichVuService service) {
        this.service = service;
    }

    @GetMapping
    public List<DichVuRes> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public DichVuRes chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @PostMapping
    public ResponseEntity<DichVuRes> themMoi(@Valid @RequestBody DichVuRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public DichVuRes capNhat(@PathVariable UUID id, @Valid @RequestBody DichVuRequest req) {
        return service.capNhat(id, req);
    }

    @PutMapping("/{id}/trang-thai")
    public DichVuRes doiTrangThai(@PathVariable UUID id, @Valid @RequestBody TrangThaiRequest req) {
        return service.doiTrangThai(id, req.trangThai(), req.version());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }
}
