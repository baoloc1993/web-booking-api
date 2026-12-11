package com.example.booking.admin;

import com.example.booking.admin.dto.AdminDonHangDetail;
import com.example.booking.admin.dto.AdminDonHangTrangThaiRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/don-hang")
@SecurityRequirement(name = "adminBasicAuth")
public class AdminDonHangController {

    private final AdminDonHangService service;

    public AdminDonHangController(AdminDonHangService service) {
        this.service = service;
    }

    @GetMapping
    public List<AdminDonHangDetail> danhSach() {
        return service.danhSach();
    }

    @PutMapping("/{id}/trang-thai")
    public AdminDonHangDetail doiTrangThai(@PathVariable UUID id, @Valid @RequestBody AdminDonHangTrangThaiRequest req) {
        return service.doiTrangThai(id, req.trangThai());
    }
}
