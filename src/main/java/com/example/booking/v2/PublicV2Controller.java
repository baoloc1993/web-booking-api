package com.example.booking.v2;

import com.example.booking.donhang.dto.DonHangRequest;
import com.example.booking.donhang.dto.DonHangResponse;
import com.example.booking.opentour.dto.DestinationSummary;
import com.example.booking.opentour.dto.HeroSlideSummary;
import com.example.booking.tour.dto.TourDetail;
import com.example.booking.tour.dto.TourSummary;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// Vòng 23 (AC-103, AC-105) — nhánh public cho web khách, KHÔNG cần đăng nhập: không chuỗi bảo mật nào khớp
// /api/v2/public/** (chuỗi v2 chỉ securityMatcher /api/v2/admin/**), cùng mức truy cập với /api/tours của v1.
// Response giữ nguyên hình dạng DTO v1; request đặt tour dùng lại DonHangRequest của v1 (ngayLichTrinhId = id
// chặng đầu nhóm "ngày" mà GET tours/{id} trả về).
@RestController
@RequestMapping("/api/v2/public")
class PublicV2Controller {

    private final PublicTourV2Service service;
    private final PublicDonHangV2Service donHang;

    PublicV2Controller(PublicTourV2Service service, PublicDonHangV2Service donHang) {
        this.service = service;
        this.donHang = donHang;
    }

    @GetMapping("/tours")
    List<TourSummary> tours() {
        return service.danhSach();
    }

    @GetMapping("/tours/{id}")
    TourDetail tour(@PathVariable UUID id) {
        return service.chiTiet(id);
    }

    // "hero-slides", KHÔNG "banners" — ad-blocker chặn path chứa "banners" (DECISIONS.md 2026-08-25)
    @GetMapping("/hero-slides")
    List<HeroSlideSummary> slides() {
        return service.slides();
    }

    @GetMapping("/destinations")
    List<DestinationSummary> destinations() {
        return service.diemDen();
    }

    @GetMapping("/destinations/{slug}")
    PublicTourV2Service.DiemDenV2Detail destination(@PathVariable String slug) {
        return service.diemDenChiTiet(slug);
    }

    @PostMapping("/don-hang")
    ResponseEntity<DonHangResponse> taoDon(@Valid @RequestBody DonHangRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(donHang.taoDon(req));
    }
}
