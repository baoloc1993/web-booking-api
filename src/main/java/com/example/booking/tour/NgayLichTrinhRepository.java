package com.example.booking.tour;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface NgayLichTrinhRepository extends JpaRepository<NgayLichTrinhEntity, UUID> {
}
