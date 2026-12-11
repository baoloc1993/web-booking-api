package com.example.booking.admin;

import com.example.booking.admin.dto.AdminTourDetail;
import com.example.booking.admin.dto.AdminTourRequest;
import com.example.booking.tour.dto.TourSummary;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/tours")
@SecurityRequirement(name = "adminBasicAuth")
public class AdminTourController {

    private final AdminTourService service;

    public AdminTourController(AdminTourService service) {
        this.service = service;
    }

    @GetMapping
    public List<TourSummary> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public AdminTourDetail chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @PostMapping
    public ResponseEntity<AdminTourDetail> themMoi(@Valid @RequestBody AdminTourRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public AdminTourDetail capNhat(@PathVariable UUID id, @Valid @RequestBody AdminTourRequest req) {
        return service.capNhat(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }
}
