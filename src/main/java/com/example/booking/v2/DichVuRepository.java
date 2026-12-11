package com.example.booking.v2;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

interface DichVuRepository extends JpaRepository<DichVu, UUID> {
    List<DichVu> findAllByOrderByTaoLucAsc();
    boolean existsByMaAndIdNot(String ma, UUID id);
    boolean existsByMa(String ma);
}
