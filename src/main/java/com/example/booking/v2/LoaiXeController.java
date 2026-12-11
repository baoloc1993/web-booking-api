package com.example.booking.v2;

import com.example.booking.v2.V2Dto.LoaiXeRequest;
import com.example.booking.v2.V2Dto.LoaiXeRes;
import com.example.booking.v2.V2Dto.TrangThaiRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 14, AC-56) — chỉ /api/v2/admin/** nên đã được V2SecurityConfig bảo vệ.
@RestController
@RequestMapping("/api/v2/admin/loai-xe")
@SecurityRequirement(name = "adminBasicAuth")
public class LoaiXeController {

    private final LoaiXeService service;

    LoaiXeController(LoaiXeService service) {
        this.service = service;
    }

    @GetMapping
    public List<LoaiXeRes> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public LoaiXeRes chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @PostMapping
    public ResponseEntity<LoaiXeRes> themMoi(@Valid @RequestBody LoaiXeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public LoaiXeRes capNhat(@PathVariable UUID id, @Valid @RequestBody LoaiXeRequest req) {
        return service.capNhat(id, req);
    }

    @PutMapping("/{id}/trang-thai")
    public LoaiXeRes doiTrangThai(@PathVariable UUID id, @Valid @RequestBody TrangThaiRequest req) {
        return service.doiTrangThai(id, req.trangThai(), req.version());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }
}
