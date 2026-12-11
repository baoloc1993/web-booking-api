package com.example.booking.v2;

import com.example.booking.common.ApiError;
import jakarta.persistence.OptimisticLockException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Xử lý lỗi RIÊNG cho controller v2 (basePackages) — không đụng GlobalExceptionHandler dùng chung với v1.
@RestControllerAdvice(basePackages = "com.example.booking.v2")
@Order(Ordered.HIGHEST_PRECEDENCE)
class V2ExceptionHandler {

    // Đua hai request (cả hai qua phép so version tay, một bên thua ở UPDATE ... WHERE version = ?), hoặc lỗi lộ ra lúc commit
    @ExceptionHandler({OptimisticLockingFailureException.class, OptimisticLockException.class})
    ResponseEntity<ApiError> lechPhienBan(Exception e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError("version: " + V2Support.MSG_LECH_PHIEN_BAN));
    }
}
