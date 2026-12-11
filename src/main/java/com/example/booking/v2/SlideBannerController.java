package com.example.booking.v2;

import com.example.booking.admin.dto.AdminSlideDetail;
import com.example.booking.admin.dto.AdminSlideRequest;
import com.example.booking.admin.dto.AdminSlideThuTuRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 28, AC-127..AC-129) — Quản lý website › Slide banner. Chỉ /api/v2/admin/** nên đã được V2SecurityConfig bảo vệ.
// Cùng SlideBannerService với /api/admin/slides (v1); khác biệt: PUT BẮT BUỘC `version`.
@RestController
@RequestMapping("/api/v2/admin/slides")
@SecurityRequirement(name = "adminBasicAuth")
public class SlideBannerController {

    private final SlideBannerService service;

    SlideBannerController(SlideBannerService service) {
        this.service = service;
    }

    @GetMapping
    public List<AdminSlideDetail> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public AdminSlideDetail chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @PostMapping
    public ResponseEntity<AdminSlideDetail> themMoi(@Valid @RequestBody AdminSlideRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req, auth.getName()));
    }

    @PutMapping("/{id}")
    public AdminSlideDetail capNhat(@PathVariable UUID id, @Valid @RequestBody AdminSlideRequest req, Authentication auth) {
        return service.capNhat(id, req, auth.getName(), true);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/thu-tu")
    public List<AdminSlideDetail> doiViTri(@PathVariable UUID id, @Valid @RequestBody AdminSlideThuTuRequest req) {
        return service.doiViTri(id, req.huong());
    }
}
