package com.example.booking.v2;

import com.example.booking.v2.KhoDto.NhaHangRequest;
import com.example.booking.v2.KhoDto.NhaHangRes;
import com.example.booking.v2.V2Dto.TrangThaiRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 18, AC-76) — chỉ /api/v2/admin/** nên đã được V2SecurityConfig bảo vệ.
@RestController
@RequestMapping("/api/v2/admin/nha-hang")
@SecurityRequirement(name = "adminBasicAuth")
public class NhaHangController {

    private final NhaHangService service;

    NhaHangController(NhaHangService service) {
        this.service = service;
    }

    @GetMapping
    public List<NhaHangRes> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public NhaHangRes chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @PostMapping
    public ResponseEntity<NhaHangRes> themMoi(@Valid @RequestBody NhaHangRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public NhaHangRes capNhat(@PathVariable UUID id, @Valid @RequestBody NhaHangRequest req) {
        return service.capNhat(id, req);
    }

    @PutMapping("/{id}/trang-thai")
    public NhaHangRes doiTrangThai(@PathVariable UUID id, @Valid @RequestBody TrangThaiRequest req) {
        return service.doiTrangThai(id, req.trangThai(), req.version());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }
}
