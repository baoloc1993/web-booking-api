package com.example.booking.v2;

import com.example.booking.v2.V2Dto.BangGiaRequest;
import com.example.booking.v2.V2Dto.BangGiaRes;
import com.example.booking.v2.V2Dto.TrangThaiRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 15, AC-61) — chỉ /api/v2/admin/** nên đã được V2SecurityConfig bảo vệ.
@RestController
@RequestMapping("/api/v2/admin/bang-gia")
@SecurityRequirement(name = "adminBasicAuth")
public class BangGiaController {

    private final BangGiaService service;

    BangGiaController(BangGiaService service) {
        this.service = service;
    }

    @GetMapping
    public List<BangGiaRes> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public BangGiaRes chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @PostMapping
    public ResponseEntity<BangGiaRes> themMoi(@Valid @RequestBody BangGiaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public BangGiaRes capNhat(@PathVariable UUID id, @Valid @RequestBody BangGiaRequest req) {
        return service.capNhat(id, req);
    }

    @PutMapping("/{id}/trang-thai")
    public BangGiaRes doiTrangThai(@PathVariable UUID id, @Valid @RequestBody TrangThaiRequest req) {
        return service.doiTrangThai(id, req.trangThai(), req.version());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }
}
