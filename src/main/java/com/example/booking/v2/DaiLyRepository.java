package com.example.booking.v2;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface DaiLyRepository extends JpaRepository<DaiLy, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DaiLy d where d.id = :id")
    Optional<DaiLy> timVaKhoa(@Param("id") UUID id);

    List<DaiLy> findAllByOrderByTaoLucDesc();
    boolean existsByMaIgnoreCase(String ma);
    boolean existsByMaIgnoreCaseAndIdNot(String ma, UUID id);
}

interface CauHinhDaiLyRepository extends JpaRepository<CauHinhDaiLy, Integer> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CauHinhDaiLy c where c.id = 1")
    Optional<CauHinhDaiLy> timVaKhoa();
}
