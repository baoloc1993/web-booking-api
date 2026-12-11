package com.example.booking.donhang;

import com.example.booking.donhang.dto.DonHangRequest;
import com.example.booking.donhang.dto.DonHangResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Vòng 6 — public, không yêu cầu đăng nhập (context/PRD.md AC-27, cùng mức truy cập với
// /api/dat-tour-tuy-chinh — ARCHITECTURE.md §10 "không đăng nhập khách hàng").
@RestController
@RequestMapping("/api/don-hang")
public class DonHangController {

    private final DonHangService service;

    public DonHangController(DonHangService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<DonHangResponse> taoDon(@Valid @RequestBody DonHangRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.taoDon(req));
    }
}
