package com.example.booking.v2;

import com.example.booking.v2.TourDto.TourDong;
import com.example.booking.v2.TourDto.TourRequest;
import com.example.booking.v2.TourDto.TourRes;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 17, AC-70..74) — chỉ /api/v2/admin/** nên đã được V2SecurityConfig bảo vệ.
// KHÔNG endpoint công khai nào đọc v2_tour: trang khách vẫn đọc Tour v1.
@RestController
@RequestMapping("/api/v2/admin/tour")
@SecurityRequirement(name = "adminBasicAuth")
public class TourV2Controller {

    private final TourV2Service service;
    private final TuyChonService tuyChon;

    TourV2Controller(TourV2Service service, TuyChonService tuyChon) {
        this.service = service;
        this.tuyChon = tuyChon;
    }

    // Literal `/tuy-chon` thắng `/{id}` (UUID) khi so khớp đường dẫn — không xung đột với chi tiết tour
    @GetMapping("/tuy-chon")
    public TourDto.TuyChonRes tuyChon() {
        return tuyChon.tatCa();
    }

    @GetMapping
    public List<TourDong> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public TourRes chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    @PostMapping
    public ResponseEntity<TourRes> themMoi(@Valid @RequestBody TourRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.themMoi(req));
    }

    @PutMapping("/{id}")
    public TourRes capNhat(@PathVariable UUID id, @Valid @RequestBody TourRequest req) {
        return service.capNhat(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> xoa(@PathVariable UUID id) {
        service.xoa(id);
        return ResponseEntity.noContent().build();
    }
}
