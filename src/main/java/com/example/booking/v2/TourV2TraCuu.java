package com.example.booking.v2;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

// Vòng 23 (AC-105) — cửa công khai DUY NHẤT cho module ngoài (admin v1 "Đơn hàng") đọc tên Tour v2 của đơn đặt
// trên v2; entity v2 là package-private nên không lộ ra ngoài.
@Service
@Transactional(readOnly = true)
public class TourV2TraCuu {

    private final TourV2Repository repo;

    TourV2TraCuu(TourV2Repository repo) {
        this.repo = repo;
    }

    public String tenTour(UUID tourV2Id) {
        return repo.findById(tourV2Id).map(t -> t.ten).orElse("(tour đã xoá)");
    }
}
