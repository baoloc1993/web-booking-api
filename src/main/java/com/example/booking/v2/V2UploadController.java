package com.example.booking.v2;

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

// CMS v2 (vòng 14, AC-58) — upload ảnh bìa + gallery của Điểm. Controller RIÊNG (không dùng lại của v1)
// nhưng ghi vào cùng thư mục app.upload.dir và được phục vụ qua /uploads/** sẵn có — thư mục và đường
// phục vụ là hạ tầng, không phải nghiệp vụ (DECISIONS.md 2026-09-19 pha I).
@RestController
@RequestMapping("/api/v2/admin/uploads")
@SecurityRequirement(name = "adminBasicAuth")
public class V2UploadController {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");
    private static final long MAX_SIZE_BYTES = 10L * 1024 * 1024;

    private final Path uploadDir;

    V2UploadController(@Value("${app.upload.dir}") String uploadDir) {
        this.uploadDir = Path.of(uploadDir);
        V2Support.thuMucUpload = this.uploadDir;   // để kiểm ảnh nội bộ có file thật (AC-82d)
    }

    @PostMapping
    public Map<String, String> upload(@RequestParam("file") MultipartFile file,
                                      @RequestParam(value = "cho", required = false) String cho) {
        // Vòng 30: giấy tờ (Giấy đăng kiểm Xe) được kèm PDF; mọi ô ảnh khác (?cho bỏ trống) vẫn chỉ nhận ảnh.
        boolean choGiayTo = "giay-to".equals(cho);
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chưa chọn file");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File quá lớn (tối đa 10MB)");
        }
        var contentType = file.getContentType();
        var ten = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if ("image/heic".equals(contentType) || "image/heif".equals(contentType)
                || ten.endsWith(".heic") || ten.endsWith(".heif")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ảnh HEIC của iPhone chưa hỗ trợ — chuyển sang JPEG rồi tải lại");
        }
        boolean laPdf = choGiayTo && "application/pdf".equals(contentType);
        if (contentType == null || !(ALLOWED_TYPES.contains(contentType) || laPdf)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, choGiayTo
                    ? "Chỉ nhận ảnh JPEG, PNG, WebP, GIF hoặc PDF"
                    : "Chỉ nhận ảnh JPEG, PNG, WebP hoặc GIF");
        }
        byte[] header;
        try {
            header = file.getInputStream().readNBytes(16);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không đọc được file");
        }
        // Không tin Content-Type client tự khai — đọc byte đầu file để xác nhận đúng loại ảnh thật.
        if (!khopLoaiDaKhai(header, contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, laPdf ? "File không phải PDF đúng định dạng đã khai" : "File không phải ảnh đúng định dạng đã khai");
        }
        var ext = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "application/pdf" -> ".pdf";
            default -> ".gif";
        };
        var filename = UUID.randomUUID() + ext;
        try {
            Files.createDirectories(uploadDir);
            file.transferTo(uploadDir.resolve(filename).toAbsolutePath());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Không lưu được file");
        }
        return Map.of("url", "/uploads/" + filename);
    }

    private static boolean khopLoaiDaKhai(byte[] h, String contentType) {
        if (h.length < 4) return false;
        return switch (contentType) {
            case "image/jpeg" -> (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
            case "image/png" -> (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case "image/gif" -> h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8';
            case "application/pdf" -> h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F';
            case "image/webp" -> h.length >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                    && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            default -> false;
        };
    }
}
