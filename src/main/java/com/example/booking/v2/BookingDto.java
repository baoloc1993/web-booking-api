package com.example.booking.v2;

import com.example.booking.v2.TourDto.ThamChieu;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

// Payload + response Đại lý · Cấu hình Đại lý · Booking (vòng 24, AC-109..AC-114). Như KhoDto: số nhận BigDecimal rồi kiểm
// nguyên/miền ở service để lỗi ra 400 ĐÚNG Ô; V2BodyAdvice kiểm kiểu cho cả record lồng (đường dẫn "giuCho.soKhachToiDa").
public final class BookingDto {
    private BookingDto() {}

    // Số điện thoại: chữ số, + ( ) - . và dấu cách, 6–30 ký tự (cùng quy tắc với form)
    static final String SDT = "^[-0-9+(). ]{6,30}$";
    static final String SDT_LOI = "Số điện thoại chỉ gồm chữ số, dấu + ( ) - . và khoảng trắng (6–30 ký tự)";

    // ---- Đại lý ----
    public record DaiLyRequest(
            @NotBlank(message = "Mã đại lý là bắt buộc") @Size(max = 50, message = "Tối đa 50 ký tự") String ma,
            @NotBlank(message = "Tên đại lý là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            @NotBlank(message = "Chọn loại đại lý") @Pattern(regexp = "chien_luoc|tieu_chuan|ctv", message = "Loại đại lý không hợp lệ") String hang,
            @Size(max = 50, message = "Tối đa 50 ký tự") String maSoThue,
            @NotBlank(message = "Người đại diện là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String nguoiDaiDien,
            @NotBlank(message = "Thị trường là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String thiTruong,
            @NotBlank(message = "Số điện thoại là bắt buộc") @Pattern(regexp = SDT, message = SDT_LOI) String soDienThoai,
            @NotBlank(message = "Email là bắt buộc") @Email(message = "Email không hợp lệ") @Size(max = 200, message = "Tối đa 200 ký tự") String email,
            @NotBlank(message = "Địa chỉ là bắt buộc") @Size(max = 300, message = "Tối đa 300 ký tự") String diaChi,
            BigDecimal tyLeChietKhau,
            BigDecimal hanMucCongNo,
            BigDecimal thoiHanThanhToan,
            @Size(max = 2000, message = "Tối đa 2000 ký tự") String ghiChu,
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = KhoDto.TT, message = "Trạng thái không hợp lệ") String trangThai,
            Long version) {}

    public record DaiLyRes(UUID id, String ma, String ten, String hang, String maSoThue, String nguoiDaiDien, String thiTruong,
                           String soDienThoai, String email, String diaChi, BigDecimal tyLeChietKhau, long hanMucCongNo,
                           int thoiHanThanhToan, String ghiChu, String trangThai, long congNo, int soBookingQuaHan,
                           long soBooking, long version) {}

    // ---- Cấu hình Đại lý (7 tab — khoá cố định theo intake/loops/l24 §3.2) ----
    public record ChietKhauCH(
            @NotNull(message = "Nhập tỷ lệ") BigDecimal chienLuoc,
            @NotNull(message = "Nhập tỷ lệ") BigDecimal tieuChuan,
            @NotNull(message = "Nhập tỷ lệ") BigDecimal ctv,
            @NotNull(message = "Chọn bật hoặc tắt") Boolean choPhepRieng,
            @NotBlank(message = "Chọn phạm vi") @Pattern(regexp = "ve|toan_bo|ve_dich_vu", message = "Phạm vi không hợp lệ") String phamVi,
            @NotBlank(message = "Chọn thời điểm") @Pattern(regexp = "tao|thanh_toan", message = "Thời điểm không hợp lệ") String thoiDiemChot) {}

    public record GiuChoCH(
            @NotNull(message = "Nhập số ngày") BigDecimal soNgayToiDa,
            @NotNull(message = "Nhập số khách") BigDecimal soKhachToiDa,
            @NotNull(message = "Nhập số ngày") BigDecimal truocKhoiHanhToiThieu,
            @NotBlank(message = "Chọn cách xử lý") @Pattern(regexp = "tu_huy|thong_bao", message = "Cách xử lý không hợp lệ") String khiHetHan,
            @NotNull(message = "Chọn bật hoặc tắt") Boolean canhBao24h) {}

    public record HuyTourCH(
            @NotNull(message = "Nhập phần trăm") BigDecimal truoc30,
            @NotNull(message = "Nhập phần trăm") BigDecimal tu15Den29,
            @NotNull(message = "Nhập phần trăm") BigDecimal tu7Den14,
            @NotNull(message = "Nhập phần trăm") BigDecimal duoi7) {}

    public record KhoiHanhCH(
            @NotNull(message = "Nhập số khách") BigDecimal soKhachToiThieu,
            @NotNull(message = "Nhập số ngày") BigDecimal chotTruoc,
            @NotNull(message = "Chọn bật hoặc tắt") Boolean canhBaoChuaDu,
            @NotNull(message = "Chọn bật hoặc tắt") Boolean tuHuy) {}

    public record ThanhToanCH(
            @NotNull(message = "Nhập số ngày") BigDecimal hanTruocKhoiHanh,
            @NotNull(message = "Nhập số ngày") BigDecimal canNgayDuoi,
            @NotNull(message = "Nhập phần trăm") BigDecimal laiCham,
            @NotBlank(message = "Chọn phương thức") @Pattern(regexp = "ck_the|chi_ck", message = "Phương thức không hợp lệ") String phuongThuc) {}

    public record HoanTienCH(
            @NotNull(message = "Nhập số ngày") BigDecimal soNgayXuLy,
            @NotNull(message = "Nhập phí") BigDecimal phiXuLy,
            @NotBlank(message = "Chọn phương thức") @Pattern(regexp = "goc|chuyen_khoan", message = "Phương thức không hợp lệ") String phuongThuc,
            @NotBlank(message = "Chọn cấp duyệt") @Pattern(regexp = "admin|ke_toan", message = "Cấp duyệt không hợp lệ") String capDuyet) {}

    public record VanHanhCH(
            @NotNull(message = "Nhập số ngày") BigDecimal hanBoSungNgaySinh,
            @NotBlank(message = "Chọn đơn vị") @Pattern(regexp = "truoc_khoi_hanh|sau_dat", message = "Đơn vị không hợp lệ") String donVi,
            @NotNull(message = "Chọn bật hoặc tắt") Boolean emailXacNhan,
            @NotNull(message = "Chọn bật hoặc tắt") Boolean ghiNhatKy,
            @NotNull(message = "Chọn bật hoặc tắt") Boolean lyDoDoiCk) {}

    public record CauHinh(
            @NotNull(message = "Thiếu nhóm chiết khấu") @Valid ChietKhauCH chietKhau,
            @NotNull(message = "Thiếu nhóm giữ chỗ") @Valid GiuChoCH giuCho,
            @NotNull(message = "Thiếu nhóm huỷ tour") @Valid HuyTourCH huyTour,
            @NotNull(message = "Thiếu nhóm khởi hành") @Valid KhoiHanhCH khoiHanh,
            @NotNull(message = "Thiếu nhóm thanh toán") @Valid ThanhToanCH thanhToan,
            @NotNull(message = "Thiếu nhóm hoàn tiền") @Valid HoanTienCH hoanTien,
            @NotNull(message = "Thiếu nhóm vận hành") @Valid VanHanhCH vanHanh) {}

    public record CauHinhRequest(@NotNull(message = "Thiếu nội dung cấu hình") @Valid CauHinh cauHinh, Long version) {}

    public record CauHinhRes(CauHinh cauHinh, boolean macDinh, long version) {}

    // ---- Booking ----
    public record KhachReq(
            @NotBlank(message = "Họ tên là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String hoTen,
            LocalDate ngaySinh,
            @Pattern(regexp = "nam|nu|khac", message = "Giới tính không hợp lệ") String gioiTinh,
            @NotBlank(message = "Chọn loại giá") @Pattern(regexp = "nguoi_lon|tre_em_ghe|tre_em_khong_ghe|em_be", message = "Loại giá không hợp lệ") String loaiGia,
            @Pattern(regexp = SDT, message = SDT_LOI) String soDienThoai,
            @Size(max = 50, message = "Tối đa 50 ký tự") String hoChieu,
            @Size(max = 500, message = "Tối đa 500 ký tự") String yeuCau) {}

    public record BookingRequest(
            UUID khoaChongTrung,
            @NotBlank(message = "Chọn nguồn đặt") @Pattern(regexp = "dai_ly|khach_tu_dat", message = "Nguồn đặt không hợp lệ") String nguon,
            UUID daiLyId,
            @Pattern(regexp = "website_b2b|tong_dai|ota|cong_khach_hang", message = "Kênh đặt không hợp lệ") String kenh,
            @NotBlank(message = "Chọn hình thức đặt") @Pattern(regexp = "tour|doan", message = "Hình thức đặt không hợp lệ") String hinhThuc,
            UUID tourId,
            LocalDate ngayKhoiHanh,
            UUID tuyenId,
            UUID notId,
            LocalDate ngayDi,
            UUID diemLenId,
            UUID diemXuongId,
            @NotNull(message = "Thêm ít nhất một khách") @Size(min = 1, max = 100, message = "Từ 1 đến 100 khách") List<@Valid KhachReq> khach,
            @NotBlank(message = "Họ tên người đặt là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String nguoiDatTen,
            @NotBlank(message = "Số điện thoại người đặt là bắt buộc") @Pattern(regexp = SDT, message = SDT_LOI) String nguoiDatSdt,
            @Email(message = "Email không hợp lệ") @Size(max = 200, message = "Tối đa 200 ký tự") String nguoiDatEmail,
            @NotNull(message = "Nhập tổng tiền gốc") BigDecimal tongGoc,
            BigDecimal phuThu,
            BigDecimal chietKhau,
            @Size(max = 500, message = "Tối đa 500 ký tự") String lyDoDoiCk,
            @Size(max = 50, message = "Tối đa 50 ký tự") String maKhuyenMai,
            LocalDate hanThanhToan,
            @Pattern(regexp = "chuyen_khoan|the", message = "Phương thức không hợp lệ") String phuongThuc,
            @NotBlank(message = "Chọn trạng thái thanh toán") @Pattern(regexp = "chua|mot_phan|du|qua_han|hoan_tien", message = "Trạng thái thanh toán không hợp lệ") String trangThaiTt,
            @NotBlank(message = "Chọn trạng thái booking") @Pattern(regexp = "giu_cho|cho_thanh_toan|xac_nhan|hoan_tat|da_huy", message = "Trạng thái booking không hợp lệ") String trangThai,
            @Size(max = 2000, message = "Tối đa 2000 ký tự") String ghiChu,
            Long version) {}

    public record KhachRes(int thuTu, String hoTen, LocalDate ngaySinh, String gioiTinh, String loaiGia, String soDienThoai,
                           String hoChieu, String yeuCau) {}

    public record BookingRes(UUID id, String ma, String nguon, ThamChieu daiLy, String kenh, String hinhThuc,
                             ThamChieu tour, LocalDate ngayKhoiHanh, ThamChieu tuyen, ThamChieu not, LocalDate ngayDi,
                             ThamChieu diemLen, ThamChieu diemXuong, Integer changTu, Integer changDen,
                             String nguoiDatTen, String nguoiDatSdt, String nguoiDatEmail, List<KhachRes> khach, int soKhach,
                             long tongGoc, long phuThu, BigDecimal chietKhau, String maKhuyenMai, long tongThanhToan,
                             LocalDate hanThanhToan, String phuongThuc, String trangThaiTt, String trangThai, Long phiHuy,
                             String ghiChu, String nhatKy, String maDonHang, boolean quaHan, boolean canhBaoKhoiHanh,
                             LocalDate hetHanGiuCho, java.time.OffsetDateTime taoLuc, long version) {}

    public record ThongKe(long tong, long khachTuDat, long choXuLy, long daThanhToan, long noQuaHan, long soQuaHan, long tongGiaTri) {}

    public record GoiYGia(long tongGoc) {}

    public record ChoTrong(int soGhe, int conTrong, List<String> changDiQua) {}
}
