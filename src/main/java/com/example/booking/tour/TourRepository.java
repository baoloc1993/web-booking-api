package com.example.booking.tour;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TourRepository extends JpaRepository<TourEntity, UUID> {

    @EntityGraph(attributePaths = {"ngayLichTrinh", "ngayLichTrinh.mocGio", "diemThamQuan", "diemDung", "bangGiaMuc"})
    @Override
    Optional<TourEntity> findById(UUID id);
}
