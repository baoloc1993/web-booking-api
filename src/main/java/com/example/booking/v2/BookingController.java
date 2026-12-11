package com.example.booking.v2;

import com.example.booking.v2.BookingDto.*;
import com.example.booking.v2.V2Dto.TrangThaiRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

// CMS v2 (vòng 24, AC-109..AC-114) — Đại lý · Cấu hình Đại lý · Booking. Chỉ /api/v2/admin/** nên đã được V2SecurityConfig
// bảo vệ. Booking không có DELETE (đúng thiết kế — chỉ đổi trạng thái Đã huỷ).
@RestController
@RequestMapping("/api/v2/admin")
@SecurityRequirement(name = "adminBasicAuth")
public class BookingController {

    private final DaiLyService daiLy;
    private final CauHinhDaiLyService cauHinh;
    private final BookingService booking;

    BookingController(DaiLyService daiLy, CauHinhDaiLyService cauHinh, BookingService booking) {
        this.daiLy = daiLy;
        this.cauHinh = cauHinh;
        this.booking = booking;
    }

    // ---- Đại lý ----
    @GetMapping("/dai-ly")
    public List<DaiLyRes> daiLyDanhSach() {
        return daiLy.danhSach();
    }

    @GetMapping("/dai-ly/{id}")
    public DaiLyRes daiLyChiTiet(@PathVariable UUID id) {
        return daiLy.chiTiet(id);
    }

    @PostMapping("/dai-ly")
    public ResponseEntity<DaiLyRes> daiLyThem(@Valid @RequestBody DaiLyRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(daiLy.themMoi(req));
    }

    @PutMapping("/dai-ly/{id}")
    public DaiLyRes daiLySua(@PathVariable UUID id, @Valid @RequestBody DaiLyRequest req) {
        return daiLy.capNhat(id, req);
    }

    @PutMapping("/dai-ly/{id}/trang-thai")
    public DaiLyRes daiLyDoiTrangThai(@PathVariable UUID id, @Valid @RequestBody TrangThaiRequest req) {
        return daiLy.doiTrangThai(id, req.trangThai(), req.version());
    }

    @DeleteMapping("/dai-ly/{id}")
    public ResponseEntity<Void> daiLyXoa(@PathVariable UUID id) {
        daiLy.xoa(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Cấu hình Đại lý ----
    @GetMapping("/cau-hinh-dai-ly")
    public CauHinhRes cauHinhDoc() {
        return cauHinh.doc();
    }

    @PutMapping("/cau-hinh-dai-ly")
    public CauHinhRes cauHinhLuu(@Valid @RequestBody CauHinhRequest req) {
        return cauHinh.luu(req);
    }

    // ---- Booking ----
    @GetMapping("/booking")
    public List<BookingRes> bookingDanhSach(@RequestParam(required = false) String q,
                                            @RequestParam(required = false) String nguon,
                                            @RequestParam(required = false) String hinhThuc,
                                            @RequestParam(required = false) UUID daiLyId,
                                            @RequestParam(required = false) String kenh,
                                            @RequestParam(required = false) String trangThai,
                                            @RequestParam(required = false) String trangThaiTt,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        return booking.danhSach(new BookingService.Loc(rong(q), rong(nguon), rong(hinhThuc), daiLyId, rong(kenh), rong(trangThai),
                rong(trangThaiTt), tuNgay, denNgay));
    }

    @GetMapping("/booking/thong-ke")
    public ThongKe bookingThongKe() {
        return booking.thongKe();
    }

    @GetMapping("/booking/goi-y-gia")
    public GoiYGia bookingGoiYGia(@RequestParam String hinhThuc,
                                  @RequestParam(required = false) UUID tourId,
                                  @RequestParam(required = false) UUID tuyenId,
                                  @RequestParam(required = false) UUID diemLenId,
                                  @RequestParam(required = false) UUID diemXuongId,
                                  @RequestParam(defaultValue = "0") int nl,
                                  @RequestParam(defaultValue = "0") int te,
                                  @RequestParam(defaultValue = "0") int eb) {
        return booking.goiYGia(hinhThuc, tourId, tuyenId, diemLenId, diemXuongId, nl, te, eb);
    }

    @GetMapping("/booking/cho-trong")
    public ChoTrong bookingChoTrong(@RequestParam UUID tuyenId, @RequestParam UUID notId,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ngayDi,
                                    @RequestParam UUID diemLenId, @RequestParam UUID diemXuongId,
                                    @RequestParam(required = false) UUID boQuaBookingId) {
        return booking.choTrong(tuyenId, notId, ngayDi, diemLenId, diemXuongId, boQuaBookingId);
    }

    @GetMapping("/booking/{id}")
    public BookingRes bookingChiTiet(@PathVariable UUID id) {
        return booking.chiTiet(id);
    }

    // Gửi hai lần cùng khoaChongTrung → lần sau trả lại booking cũ với 200 (không tạo bản thứ hai)
    @PostMapping("/booking")
    public ResponseEntity<BookingRes> bookingTao(@Valid @RequestBody BookingRequest req) {
        var kq = booking.themMoi(req);
        return ResponseEntity.status(kq.taoMoi() ? HttpStatus.CREATED : HttpStatus.OK).body(kq.booking());
    }

    @PutMapping("/booking/{id}")
    public BookingRes bookingSua(@PathVariable UUID id, @Valid @RequestBody BookingRequest req) {
        return booking.capNhat(id, req);
    }

    private static String rong(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
