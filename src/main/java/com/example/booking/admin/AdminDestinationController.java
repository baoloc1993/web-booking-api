package com.example.booking.admin;

import com.example.booking.admin.dto.AdminDestinationDetail;
import com.example.booking.admin.dto.AdminDestinationRequest;
import com.example.booking.admin.dto.AdminSlideThuTuRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/destinations")
@SecurityRequirement(name = "adminBasicAuth")
public class AdminDestinationController {

    private final AdminDestinationService service;

    public AdminDestinationController(AdminDestinationService service) {
        this.service = service;
    }

    @GetMapping
    public List<AdminDestinationDetail> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public AdminDestinationDetail chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @PostMapping
    public ResponseEntity<AdminDestinationDetail> themMoi(@Valid @RequestBody AdminDestinationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public AdminDestinationDetail capNhat(@PathVariable UUID id, @Valid @RequestBody AdminDestinationRequest req) {
        return service.capNhat(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/thu-tu")
    public List<AdminDestinationDetail> doiViTri(@PathVariable UUID id, @Valid @RequestBody AdminSlideThuTuRequest req) {
        return service.doiViTri(id, req.huong());
    }
}
