package com.example.booking.tour;

import com.example.booking.tour.dto.TourDetail;
import com.example.booking.tour.dto.TourSummary;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tours")
public class TourController {

    private final TourService service;

    public TourController(TourService service) {
        this.service = service;
    }

    @GetMapping
    public List<TourSummary> danhSach() {
        return service.danhSach();
    }

    @GetMapping("/{id}")
    public TourDetail chiTiet(@PathVariable UUID id) {
        return service.chiTiet(id);
    }
}
