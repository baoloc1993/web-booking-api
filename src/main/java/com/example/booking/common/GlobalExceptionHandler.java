package com.example.booking.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ApiError> responseStatus(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(new ApiError(e.getReason()));
    }

    // Id đường dẫn chỉ toàn dấu cách (/tuyen/%20): Spring đổi thành UUID null → "present but converted to null". Lỗi do
    // đầu vào, phải là 400 như mọi id không phải uuid khác chứ không phải 500 (dogfood vòng 16, vai breaker).
    @ExceptionHandler(MissingPathVariableException.class)
    ResponseEntity<ApiError> idRong(MissingPathVariableException e) {
        return ResponseEntity.badRequest().body(new ApiError("Tham số không hợp lệ: " + e.getVariableName()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> badParam(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body(new ApiError("Tham số không hợp lệ: " + e.getName()));
    }

    // Body JSON sai định dạng / sai kiểu field (vd soKhach:"abc", ngày không đúng format) —
    // lỗi do đầu vào người dùng, phải là 400 chứ không rơi xuống 500 (phát hiện dogfood vai breaker).
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> badBody(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new ApiError("Dữ liệu gửi lên không đúng định dạng"));
    }

    // @Valid trên body admin (AdminTourRequest) thiếu trường bắt buộc — vòng 4.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> badValidation(MethodArgumentNotValidException e) {
        var field = e.getBindingResult().getFieldErrors().stream().findFirst();
        var msg = field.map(f -> f.getField() + ": " + f.getDefaultMessage()).orElse("Dữ liệu không hợp lệ");
        return ResponseEntity.badRequest().body(new ApiError(msg));
    }

    // File upload vượt spring.servlet.multipart.max-file-size — ném TRƯỚC khi vào
    // UploadController, nên phép kiểm kích thước trong controller không chạy tới, rơi
    // xuống 500 sai mã lỗi (phát hiện dogfood đợt 2, harness-user-breaker).
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> fileTooLarge(MaxUploadSizeExceededException e, jakarta.servlet.http.HttpServletRequest req) {
        // Vòng 22: v2 nới 10MB; v1 giữ nguyên chữ và mã cũ (multipart chung nay 11MB, v1 chặn 5MB trong controller).
        var uri = req.getRequestURI();
        var msg = uri != null && uri.startsWith("/api/v2/") ? "File quá lớn (tối đa 10MB)" : "File quá lớn (tối đa 5MB)";
        return ResponseEntity.badRequest().body(new ApiError(msg));
    }

    // Request sai đường/method/Content-Type/thiếu part từng rơi xuống 500 (dogfood vòng 14, vai breaker).
    // Trả đúng 404/405/415/400 — không client hợp lệ nào phụ thuộc vào 500.
    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> noResource(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError("Không tìm thấy"));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiError> methodNotAllowed(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(new ApiError("Phương thức không được hỗ trợ"));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiError> unsupportedMedia(HttpMediaTypeNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(new ApiError("Định dạng dữ liệu không được hỗ trợ"));
    }

    // POST multipart/form-data vào endpoint JSON (hoặc multipart hỏng) từng rơi xuống 500 (dogfood vòng 15, vai breaker).
    @ExceptionHandler(MultipartException.class)
    ResponseEntity<ApiError> multipartLoi(MultipartException e) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(new ApiError("Định dạng dữ liệu không được hỗ trợ"));
    }

    @ExceptionHandler({MissingServletRequestPartException.class, MissingServletRequestParameterException.class})
    ResponseEntity<ApiError> missingPart(Exception e) {
        return ResponseEntity.badRequest().body(new ApiError("Thiếu dữ liệu gửi lên"));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> fallback(Exception e) {
        log.error("Lỗi không xử lý được", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("Không tải được dữ liệu, vui lòng thử lại"));
    }
}
