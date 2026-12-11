package com.example.booking.opentour;

import com.example.booking.opentour.dto.DestinationDetail;
import com.example.booking.opentour.dto.DestinationSummary;
import com.example.booking.opentour.dto.HeroSlideSummary;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Public — nội dung trang open-tour ngoài danh sách tour phẳng (đã có ở /api/tours):
// hero banner và điểm đến được yêu thích nhất (bug QA 2026-08-24, context/DECISIONS.md).
@RestController
@RequestMapping("/api/open-tour")
public class OpenTourController {

    private final OpenTourService service;

    public OpenTourController(OpenTourService service) {
        this.service = service;
    }

    // Path KHÔNG được chứa "banners"/"ads" như một segment riêng — trình duyệt có
    // ad-blocker (uBlock/AdGuard/Brave...) chặn cứng ở tầng network (net::ERR_FAILED,
    // không phải CORS/lỗi HTTP) theo đúng nghĩa filter-list kiểu EasyList, phát hiện
    // qua dogfood vòng 5 (`DECISIONS.md` 2026-08-25).
    @GetMapping("/hero-slides")
    public List<HeroSlideSummary> banners() {
        return service.banner();
    }

    @GetMapping("/destinations")
    public List<DestinationSummary> destinations() {
        return service.diemDenYeuThich();
    }

    @GetMapping("/destinations/{slug}")
    public DestinationDetail destinationDetail(@PathVariable String slug) {
        return service.diemDenChiTiet(slug);
    }
}
