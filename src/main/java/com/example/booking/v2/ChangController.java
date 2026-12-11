package com.example.booking.v2;

import com.example.booking.v2.V2Dto.ChangRequest;
import com.example.booking.v2.V2Dto.ChangRes;
import com.example.booking.v2.V2Dto.TrangThaiRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 15, AC-62) — chỉ /api/v2/admin/** nên đã được V2SecurityConfig bảo vệ.
@RestController
@RequestMapping("/api/v2/admin/chang")
@SecurityRequirement(name = "adminBasicAuth")
public class ChangController {

    private final ChangService service;

    ChangController(ChangService service) {
        this.service = service;
    }

    @GetMapping
    public List<ChangRes> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public ChangRes chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @PostMapping
    public ResponseEntity<ChangRes> themMoi(@Valid @RequestBody ChangRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public ChangRes capNhat(@PathVariable UUID id, @Valid @RequestBody ChangRequest req) {
        return service.capNhat(id, req);
    }

    @PutMapping("/{id}/trang-thai")
    public ChangRes doiTrangThai(@PathVariable UUID id, @Valid @RequestBody TrangThaiRequest req) {
        return service.doiTrangThai(id, req.trangThai(), req.version());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }
}
