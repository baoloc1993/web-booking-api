package com.example.booking.opentour;

import com.example.booking.opentour.dto.DestinationDetail;
import com.example.booking.opentour.dto.DestinationSummary;
import com.example.booking.opentour.dto.HeroSlideSummary;
import com.example.booking.v2.SlideBannerService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class OpenTourService {

    private final HeroSlideRepository heroSlideRepository;
    private final DestinationRepository destinationRepository;
    private final SlideBannerService slideBanner;

    public OpenTourService(HeroSlideRepository heroSlideRepository, DestinationRepository destinationRepository,
                           SlideBannerService slideBanner) {
        this.heroSlideRepository = heroSlideRepository;
        this.destinationRepository = destinationRepository;
        this.slideBanner = slideBanner;
    }

    // Vòng 28: cùng một hàm với /api/v2/public/hero-slides (giá số → chuỗi định dạng sẵn, ghi chú không ra banner)
    public List<HeroSlideSummary> banner() {
        return slideBanner.congKhai();
    }

    public List<DestinationSummary> diemDenYeuThich() {
        return destinationRepository.findAllByOrderByThuTuAsc().stream()
                .map(d -> new DestinationSummary(d.getId(), d.getThanhPho(), d.getSoTour(), d.getVung(), d.getAnhUrl(), d.getSlug()))
                .toList();
    }

    public DestinationDetail diemDenChiTiet(String slug) {
        var d = destinationRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy điểm đến"));
        var noiDung = d.getNoiDung() == null || d.getNoiDung().isBlank()
                ? List.<String>of()
                : Arrays.asList(d.getNoiDung().split("\n"));
        return new DestinationDetail(d.getId(), d.getThanhPho(), d.getSoTour(), d.getVung(), d.getAnhUrl(), d.getSlug(), noiDung);
    }
}
