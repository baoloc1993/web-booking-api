package com.example.booking.v2;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

// Payload + response của CMS v2 (vòng 14). Thông báo lỗi validate viết sẵn tiếng Việt vì
// GlobalExceptionHandler trả nguyên "<field>: <message>" cho 400 — frontend tách tiền tố
// để viền đỏ đúng ô.
public final class V2Dto {
    private V2Dto() {}

    static final String TT_CHUNG = "hoat_dong|ngung";

    // ---- Dịch vụ ----
    public record DichVuRequest(
            @NotBlank(message = "Tên dịch vụ là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            @Size(max = 100, message = "Tối đa 100 ký tự") String ma,
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = TT_CHUNG, message = "Trạng thái không hợp lệ") String trangThai,
            Long version) {}

    public record DichVuRes(UUID id, String ma, String ten, String trangThai, long version) {}

    // ---- Loại xe ----
    public record LoaiXeRequest(
            @NotBlank(message = "Tên loại xe là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            @NotNull(message = "Số chỗ ngồi là bắt buộc") @Min(value = 1, message = "Số chỗ ngồi phải từ 1 trở lên") @Max(value = 200, message = "Số chỗ ngồi tối đa 200") Integer soCho,
            @NotNull(message = "Chọn dịch vụ") UUID dichVuId,
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = TT_CHUNG, message = "Trạng thái không hợp lệ") String trangThai,
            Long version) {}

    public record LoaiXeRes(UUID id, String ten, int soCho, UUID dichVuId, String dichVuTen, String dichVuTrangThai, String trangThai, long version) {}

    // ---- Xe ----
    public record XeRequest(
            @NotBlank(message = "Biển kiểm soát là bắt buộc") @Size(max = 30, message = "Tối đa 30 ký tự") String bienKiemSoat,
            @NotBlank(message = "Hãng xe là bắt buộc") @Size(max = 100, message = "Tối đa 100 ký tự") String hangXe,
            @NotNull(message = "Chọn loại xe") UUID loaiXeId,
            @NotNull(message = "Số ghế là bắt buộc") @Min(value = 1, message = "Số ghế phải từ 1 trở lên") @Max(value = 200, message = "Số ghế tối đa 200") Integer soGhe,
            @Size(max = 100, message = "Tối đa 100 ký tự") String soDangKiem,
            LocalDate hanDangKiem,
            @Size(max = 500, message = "Tối đa 500 ký tự") String giayDangKiemUrl,
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = "dang_chay|bao_tri|ngung", message = "Trạng thái không hợp lệ") String trangThai,
            Long version) {}

    public record XeRes(UUID id, String bienKiemSoat, String hangXe, UUID loaiXeId, String loaiXeTen, int soGhe,
                        String soDangKiem, LocalDate hanDangKiem, String giayDangKiemUrl, String trangThai, long version) {}

    // Vòng 30: một Nốt đang gán xe — dòng của khối "Nốt đang gán xe này" ở chi tiết Xe
    public record XeNotRes(UUID id, UUID tuyenId, String tuyenTen, String mau, String ten, String gioXuatPhat, List<String> cacThu,
                           String trangThai, int gheTrong) {}

    // ---- Điểm ----
    public record DiemRequest(
            @NotBlank(message = "Tên điểm là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            @NotBlank(message = "Chọn loại điểm") @Pattern(regexp = "don_tra|tham_quan|nghi|an_uong|trung_chuyen|chung", message = "Loại điểm không hợp lệ") String loaiDiem,
            @NotBlank(message = "Quốc gia là bắt buộc") @Size(max = 100, message = "Tối đa 100 ký tự") String quocGia,
            @NotBlank(message = "Thành phố là bắt buộc") @Size(max = 100, message = "Tối đa 100 ký tự") String thanhPho,
            @Size(max = 300, message = "Tối đa 300 ký tự") String diaChi,
            @DecimalMin(value = "-90", message = "Vĩ độ trong khoảng -90 đến 90") @DecimalMax(value = "90", message = "Vĩ độ trong khoảng -90 đến 90") BigDecimal viDo,
            @DecimalMin(value = "-180", message = "Kinh độ trong khoảng -180 đến 180") @DecimalMax(value = "180", message = "Kinh độ trong khoảng -180 đến 180") BigDecimal kinhDo,
            @Size(max = 2000, message = "Tối đa 2000 ký tự") String moTa,
            @Size(max = 500, message = "Tối đa 500 ký tự") String anhBiaUrl,
            @DecimalMin(value = "0", message = "Giá không được âm") @DecimalMax(value = "1000000000000", message = "Giá quá lớn") BigDecimal giaTu,
            @DecimalMin(value = "0", message = "Giá không được âm") @DecimalMax(value = "1000000000000", message = "Giá quá lớn") BigDecimal giaDen,
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = TT_CHUNG, message = "Trạng thái không hợp lệ") String trangThai,
            @Size(max = 30, message = "Tối đa 30 ảnh chi tiết") List<@Size(max = 500) String> anh,
            Long version) {}

    public record DiemRes(UUID id, String ma, String ten, String loaiDiem, String quocGia, String thanhPho, String diaChi,
                          BigDecimal viDo, BigDecimal kinhDo, String moTa, String anhBiaUrl, BigDecimal giaTu,
                          BigDecimal giaDen, String trangThai, List<String> anh, long version) {}

    // ---- Bảng giá (vòng 15) ----
    // Giá nhận BigDecimal rồi kiểm số nguyên ở service: Long trần của Jackson sẽ lặng lẽ cắt "4800000.5"
    // và ném lỗi đọc với "1e30" — cả hai đều phải ra 400 ĐÚNG Ô, không thì rơi thông báo chung.
    public record BangGiaRequest(
            @NotBlank(message = "Tên bảng giá là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            @NotNull(message = "Chọn dịch vụ") UUID dichVuId,
            @NotNull(message = "Chọn loại xe") UUID loaiXeId,
            @NotNull(message = "Giá người lớn là bắt buộc") BigDecimal giaNl,
            @NotNull(message = "Giá trẻ em là bắt buộc") BigDecimal giaTe,
            @NotNull(message = "Giá em bé là bắt buộc") BigDecimal giaEb,
            @NotBlank(message = "Chọn mùa áp dụng") @Pattern(regexp = "ca_nam|cao_diem|thap_diem", message = "Mùa áp dụng không hợp lệ") String muaApDung,
            @NotNull(message = "Chọn ngày bắt đầu") LocalDate tuNgay,
            @NotNull(message = "Chọn ngày kết thúc") LocalDate denNgay,
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = TT_CHUNG, message = "Trạng thái không hợp lệ") String trangThai,
            Long version) {}

    public record ChangTomTat(UUID id, String ten, String trangThai) {}

    public record BangGiaRes(UUID id, String ten, UUID dichVuId, String dichVuTen, String dichVuTrangThai,
                             UUID loaiXeId, String loaiXeTen, String loaiXeTrangThai, int loaiXeSoCho,
                             long giaNl, long giaTe, long giaEb, String muaApDung, LocalDate tuNgay, LocalDate denNgay,
                             String trangThai, List<ChangTomTat> changDung, List<TourDto.TourTomTat> tourDung, long version) {}

    // ---- Chặng (vòng 15) ----
    public record ChangRequest(
            @Size(max = 300, message = "Tối đa 300 ký tự") String ten,
            @NotNull(message = "Chọn điểm đi") UUID diemDiId,
            @NotNull(message = "Chọn điểm đến") UUID diemDenId,
            @NotNull(message = "Chọn dịch vụ") UUID dichVuId,
            @NotNull(message = "Chọn loại xe") UUID loaiXeId,
            @Min(value = 1, message = "Số ghế phải từ 1 trở lên") @Max(value = 200, message = "Số ghế tối đa 200") Integer soGhe,
            @NotNull(message = "Chọn bảng giá") UUID bangGiaId,
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = TT_CHUNG, message = "Trạng thái không hợp lệ") String trangThai,
            Long version) {}

    public record ChangRes(UUID id, String ten, boolean tenSuaTay,
                           UUID diemDiId, String diemDiTen, String diemDiMa, String diemDiTrangThai,
                           UUID diemDenId, String diemDenTen, String diemDenMa, String diemDenTrangThai,
                           UUID dichVuId, String dichVuTen, String dichVuTrangThai,
                           UUID loaiXeId, String loaiXeTen, String loaiXeTrangThai, int loaiXeSoCho,
                           int soGhe,
                           UUID bangGiaId, String bangGiaTen, String bangGiaTrangThai, long giaNl, long giaTe, long giaEb,
                           String muaApDung, LocalDate tuNgay, LocalDate denNgay, String trangThai, long version) {}

    // ---- Tuyến & Nốt (vòng 16) ----
    // Chặng gửi kèm dạng MẢNG id THEO THỨ TỰ (vị trí = thứ tự); server đánh số lại liên tục từ 1 trong một transaction.
    // Điều chỉnh nhận BigDecimal rồi kiểm số nguyên ở service (cùng lý do giá ở vòng 15).
    static final String MAU_TUYEN = "do|vang|hong|xanh_bien|tim|cam|xanh_la|bac|nau";

    public record TuyenRequest(
            @NotBlank(message = "Tên tuyến là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            @NotBlank(message = "Chọn màu tuyến") @Pattern(regexp = MAU_TUYEN, message = "Màu tuyến không hợp lệ") String mau,
            BigDecimal dieuChinhGia,
            @NotNull(message = "Danh sách chặng là bắt buộc") @Size(max = 100, message = "Tối đa 100 chặng trong một tuyến") List<UUID> changIds,
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = TT_CHUNG, message = "Trạng thái không hợp lệ") String trangThai,
            Long version) {}

    public record TuyenChangRes(int thuTu, UUID id, String ten, String trangThai,
                                UUID diemDiId, String diemDiTen, UUID diemDenId, String diemDenTen,
                                long giaNl, long giaTe, long giaEb, int soTour) {}

    // gheTrong = số ghế của xe (chưa có đặt chỗ ở v2 nên chưa trừ ai — Authority chốt, DECISIONS vòng 16)
    public record NotRes(UUID id, UUID tuyenId, String ten, String gioXuatPhat, UUID xeId, String bienKiemSoat,
                         String xeTrangThai, int gheTrong, List<String> cacThu, String trangThai) {}

    public record TuyenRes(UUID id, String ten, String mau, long dieuChinhGia, String trangThai,
                           int soChang, int soNot, long tongNl, long tongTe, long tongEb,
                           List<TuyenChangRes> changs, List<NotRes> nots,
                           List<TourDto.TourTomTat> tourDung, long version) {}

    public record NotRequest(
            @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            @NotBlank(message = "Giờ xuất phát là bắt buộc") @Size(max = 10, message = "Giờ không hợp lệ") String gioXuatPhat,
            @NotNull(message = "Chọn xe áp dụng") UUID xeId,
            @NotNull(message = "Chọn ít nhất một ngày chạy") @Size(min = 1, max = 7, message = "Chọn từ 1 đến 7 ngày chạy") List<@Size(max = 5) String> cacThu,
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = TT_CHUNG, message = "Trạng thái không hợp lệ") String trangThai) {}

    public record TrangThaiRequest(
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = "hoat_dong|dang_chay|bao_tri|ngung", message = "Trạng thái không hợp lệ") String trangThai,
            Long version) {}
}
