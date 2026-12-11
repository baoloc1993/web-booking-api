package com.example.booking.v2;

import com.example.booking.v2.TourDto.ThamChieu;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

// Payload + response Khách sạn · Nhà hàng · Khuyến mại (vòng 18). Số nhận BigDecimal rồi kiểm nguyên/miền ở service:
// Long/Integer trần của Jackson lặng lẽ cắt "7.5" và ném lỗi đọc với "1e30" — cả hai phải ra 400 ĐÚNG Ô (bài học dogfood vòng 14–17).
// Mảng con nhận phần tử có thể null → service chặn (Bean Validation không bắt phần tử null của mảng đối tượng).
public final class KhoDto {
    private KhoDto() {}

    static final String TT = "hoat_dong|ngung";

    // Bản ghi Tour đang dùng một khách sạn/nhà hàng làm add-on. `dong` = tên loại phòng / các món đã chọn.
    public record TourDungLuuTru(UUID tourId, String ten, String trangThai, Integer soNgay, Integer soDem, String dong) {}

    // ---- Khách sạn ----
    public record PhongReq(
            UUID id,
            @NotBlank(message = "Tên loại phòng là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            BigDecimal sucChua,
            @NotNull(message = "Giá/đêm là bắt buộc") BigDecimal giaDem) {}

    public record KhachSanRequest(
            @NotBlank(message = "Tên khách sạn là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            @NotBlank(message = "Thành phố là bắt buộc") @Size(max = 100, message = "Tối đa 100 ký tự") String thanhPho,
            @Size(max = 300, message = "Tối đa 300 ký tự") String diaChi,
            BigDecimal hangSao,
            BigDecimal phuPhiTreEm,
            BigDecimal phuThuPhongDon,
            @Pattern(regexp = "khong_ket_noi|agoda|booking|truc_tiep", message = "Nhà cung cấp OTA không hợp lệ") String nguonOta,
            @Size(max = 100, message = "Tối đa 100 ký tự") String maOta,
            @Size(max = 500, message = "Tối đa 500 ký tự") String anhBiaUrl,
            @Size(max = 2000, message = "Tối đa 2000 ký tự") String moTa,
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = TT, message = "Trạng thái không hợp lệ") String trangThai,
            @NotNull(message = "Danh sách loại phòng là bắt buộc") @Size(max = 50, message = "Tối đa 50 loại phòng") List<@Valid PhongReq> phongs,
            @Size(max = 30, message = "Tối đa 30 ảnh chi tiết") List<@Size(max = 500) String> anh,
            Long version) {}

    public record PhongRes(UUID id, String ten, int sucChua, long giaDem, int soTour) {}

    public record KhachSanRes(UUID id, String ten, String thanhPho, String diaChi, int hangSao, long phuPhiTreEm,
                              long phuThuPhongDon, String nguonOta, String maOta, String dongBoOta, String anhBiaUrl,
                              String moTa, String trangThai, List<PhongRes> phongs, List<String> anh,
                              List<TourDungLuuTru> tourDung, long version) {}

    // ---- Nhà hàng ----
    public record MonReq(
            UUID id,
            @NotBlank(message = "Tên món là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            @NotNull(message = "Giá là bắt buộc") BigDecimal gia) {}

    public record NhaHangRequest(
            @NotBlank(message = "Tên nhà hàng là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            @NotBlank(message = "Thành phố là bắt buộc") @Size(max = 100, message = "Tối đa 100 ký tự") String thanhPho,
            @Pattern(regexp = "nha_hang|quan_ca_phe", message = "Loại hình không hợp lệ") String loaiHinh,
            @Size(max = 500, message = "Tối đa 500 ký tự") String anhBiaUrl,
            @Size(max = 2000, message = "Tối đa 2000 ký tự") String moTa,
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = TT, message = "Trạng thái không hợp lệ") String trangThai,
            @NotNull(message = "Danh sách món là bắt buộc") @Size(max = 100, message = "Tối đa 100 món") List<@Valid MonReq> mons,
            Long version) {}

    public record MonRes(UUID id, String ten, long gia, int soTour) {}

    public record NhaHangRes(UUID id, String ten, String thanhPho, String loaiHinh, int soMon, String anhBiaUrl, String moTa,
                             String trangThai, List<MonRes> mons, List<TourDungLuuTru> tourDung, long version) {}

    // ---- Khuyến mại ----
    public record KhuyenMaiRequest(
            @NotBlank(message = "Tên chương trình là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            @Size(max = 50, message = "Tối đa 50 ký tự") String ma,
            @NotBlank(message = "Chọn loại khuyến mại") @Pattern(regexp = "phan_tram|so_tien_co_dinh|tang_dich_vu", message = "Loại khuyến mại không hợp lệ") String loai,
            BigDecimal giaTri,
            @NotBlank(message = "Chọn đối tượng áp dụng") @Pattern(regexp = "toan_he_thong|tour_cu_the|tuyen_cu_the", message = "Đối tượng áp dụng không hợp lệ") String doiTuong,
            BigDecimal gioiHanLuot,
            @Size(max = 1000, message = "Tối đa 1000 ký tự") String dieuKien,
            @NotNull(message = "Chọn ngày bắt đầu") LocalDate tuNgay,
            @NotNull(message = "Chọn ngày kết thúc") LocalDate denNgay,
            @NotBlank(message = "Chọn trạng thái") @Pattern(regexp = TT, message = "Trạng thái không hợp lệ") String trangThai,
            @Size(max = 200, message = "Tối đa 200 tour") List<UUID> tourIds,
            @Size(max = 200, message = "Tối đa 200 tuyến") List<UUID> tuyenIds,
            @Size(max = 50, message = "Tối đa 50 dịch vụ") List<UUID> dichVuIds,
            Long version) {}

    public record KhuyenMaiRes(UUID id, String ten, String ma, String loai, Long giaTri, String doiTuong, Integer gioiHanLuot,
                               String dieuKien, LocalDate tuNgay, LocalDate denNgay, String trangThai,
                               boolean dangChay, boolean hetHan,
                               List<ThamChieu> tours, List<ThamChieu> tuyens, List<ThamChieu> dichVus, long version) {}

    // ---- add-on lưu trú của Tour ----
    // Khách sạn: khachSanId + phongId. Nhà hàng: nhaHangId + monIds (≥1). Đúng một trong hai.
    public record AddonLuuTruReq(UUID khachSanId, UUID phongId, UUID nhaHangId, List<UUID> monIds) {}

    public record MonAddonRes(UUID id, String ten, long gia) {}

    public record AddonLuuTruRes(String loai, UUID id, String ten, String trangThai, UUID phongId, String phongTen,
                                 Integer sucChua, Long giaDem, List<MonAddonRes> mons) {}
}
