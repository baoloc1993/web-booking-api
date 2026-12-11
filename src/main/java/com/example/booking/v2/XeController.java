package com.example.booking.v2;

import com.example.booking.v2.V2Dto.XeRequest;
import com.example.booking.v2.V2Dto.XeNotRes;
import com.example.booking.v2.V2Dto.XeRes;
import com.example.booking.v2.V2Dto.TrangThaiRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 14, AC-57) — chỉ /api/v2/admin/** nên đã được V2SecurityConfig bảo vệ.
@RestController
@RequestMapping("/api/v2/admin/xe")
@SecurityRequirement(name = "adminBasicAuth")
public class XeController {

    private final XeService service;

    XeController(XeService service) {
        this.service = service;
    }

    @GetMapping
    public List<XeRes> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public XeRes chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @GetMapping("/{id}/not")
    public List<XeNotRes> notDangGan(@PathVariable UUID id) {
        return service.notDangGan(id);
    }

    @PostMapping
    public ResponseEntity<XeRes> themMoi(@Valid @RequestBody XeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public XeRes capNhat(@PathVariable UUID id, @Valid @RequestBody XeRequest req) {
        return service.capNhat(id, req);
    }

    @PutMapping("/{id}/trang-thai")
    public XeRes doiTrangThai(@PathVariable UUID id, @Valid @RequestBody TrangThaiRequest req) {
        return service.doiTrangThai(id, req.trangThai(), req.version());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }
}
