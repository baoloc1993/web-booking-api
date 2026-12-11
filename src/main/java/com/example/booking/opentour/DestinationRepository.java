package com.example.booking.opentour;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface DestinationRepository extends JpaRepository<DestinationEntity, UUID> {
    List<DestinationEntity> findAllByOrderByThuTuAsc();
    java.util.Optional<DestinationEntity> findBySlug(String slug);
    java.util.Optional<DestinationEntity> findTopByOrderByThuTuDesc();
}
