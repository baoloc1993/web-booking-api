package com.example.booking.upload;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// Vòng 4 — admin upload ảnh thật cho tour (hành trình/bìa/chặng/điểm du lịch),
// AC-17 / DECISIONS.md 2026-08-21. Chỉ /api/admin/** nên đã được AdminSecurityConfig
// bảo vệ bằng Basic Auth — không auth riêng ở đây.
@RestController
@RequestMapping("/api/admin/uploads")
@SecurityRequirement(name = "adminBasicAuth")
public class UploadController {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");
    private static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;

    private final Path uploadDir;

    public UploadController(@Value("${app.upload.dir}") String uploadDir) {
        this.uploadDir = Path.of(uploadDir);
    }

    @PostMapping
    public Map<String, String> upload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chưa chọn file");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File quá lớn (tối đa 5MB)");
        }
        var contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chỉ nhận ảnh JPEG/PNG/WebP/GIF");
        }
        byte[] header;
        try {
            header = file.getInputStream().readNBytes(16);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không đọc được file");
        }
        // Không tin Content-Type client tự khai (đổi được tuỳ ý) — đọc byte đầu file để
        // xác nhận đúng loại ảnh thật. Phát hiện qua dogfood đợt 2 (harness-user-breaker):
        // file .pdf đổi tên/Content-Type thành .jpg lọt qua trước đó (DECISIONS.md 2026-08-21).
        if (!matchesDeclaredType(header, contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File không đúng định dạng ảnh đã khai (kiểm tra nội dung thật, không chỉ đuôi file)");
        }
        var ext = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".gif";
        };
        var filename = UUID.randomUUID() + ext;
        try {
            Files.createDirectories(uploadDir);
            file.transferTo(uploadDir.resolve(filename));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Không lưu được file");
        }
        return Map.of("url", "/uploads/" + filename);
    }

    private static boolean matchesDeclaredType(byte[] h, String contentType) {
        if (h.length < 4) return false;
        return switch (contentType) {
            case "image/jpeg" -> (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
            case "image/png" -> (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case "image/gif" -> h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8';
            case "image/webp" -> h.length >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                    && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            default -> false;
        };
    }
}
