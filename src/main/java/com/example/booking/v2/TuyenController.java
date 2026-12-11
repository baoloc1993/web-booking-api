package com.example.booking.v2;

import com.example.booking.v2.V2Dto.NotRequest;
import com.example.booking.v2.V2Dto.NotRes;
import com.example.booking.v2.V2Dto.TrangThaiRequest;
import com.example.booking.v2.V2Dto.TuyenChangRes;
import com.example.booking.v2.V2Dto.TuyenRequest;
import com.example.booking.v2.V2Dto.TuyenRes;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 16, AC-66/AC-67) — chỉ /api/v2/admin/** nên đã được V2SecurityConfig bảo vệ.
// Nốt là tài nguyên con: KHÔNG có đường nào cho Nốt đứng ngoài Tuyến.
@RestController
@RequestMapping("/api/v2/admin/tuyen")
@SecurityRequirement(name = "adminBasicAuth")
public class TuyenController {

    private final TuyenService service;
    private final NotService notService;

    TuyenController(TuyenService service, NotService notService) {
        this.service = service;
        this.notService = notService;
    }

    @GetMapping
    public List<TuyenRes> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public TuyenRes chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @GetMapping("/{id}/chang")
    public List<TuyenChangRes> chang(@PathVariable UUID id) {
        return service.changCua(id);
    }

    @PostMapping
    public ResponseEntity<TuyenRes> themMoi(@Valid @RequestBody TuyenRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public TuyenRes capNhat(@PathVariable UUID id, @Valid @RequestBody TuyenRequest req) {
        return service.capNhat(id, req);
    }

    @PutMapping("/{id}/trang-thai")
    public TuyenRes doiTrangThai(@PathVariable UUID id, @Valid @RequestBody TrangThaiRequest req) {
        return service.doiTrangThai(id, req.trangThai(), req.version());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Nốt xuất phát (tài nguyên con) ----

    @GetMapping("/{id}/not")
    public List<NotRes> dsNot(@PathVariable UUID id) {
        return notService.danhSach(id);
    }

    @PostMapping("/{id}/not")
    public ResponseEntity<NotRes> themNot(@PathVariable UUID id, @Valid @RequestBody NotRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notService.themMoi(id, req));
    }

    @PutMapping("/{id}/not/{notId}")
    public NotRes suaNot(@PathVariable UUID id, @PathVariable UUID notId, @Valid @RequestBody NotRequest req) {
        return notService.capNhat(id, notId, req);
    }

    @DeleteMapping("/{id}/not/{notId}")
    public ResponseEntity<Void> xoaNot(@PathVariable UUID id, @PathVariable UUID notId) {
        notService.xoa(id, notId);
        return ResponseEntity.noContent().build();
    }
}
