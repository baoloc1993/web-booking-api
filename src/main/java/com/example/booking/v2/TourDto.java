package com.example.booking.v2;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

// Payload + response của Tour v2 (vòng 17). Một request lưu TRỌN wizard trong một transaction. Ô nào chỉ bắt
// buộc khi `Đã xuất bản` thì KHÔNG đặt @NotNull ở đây (lưu dở ở bước ① phải qua được) — service kiểm.
// Lỗi gắn với MỘT ô: "<field>: <nội dung>", field có thể là "changs[2].thu" để frontend nhảy đúng bước.
public final class TourDto {
    private TourDto() {}

    public record MocGioReq(
            @NotBlank(message = "Giờ là bắt buộc") @Size(max = 10, message = "Giờ không hợp lệ") String gio,
            @NotBlank(message = "Nội dung hoạt động là bắt buộc") @Size(max = 500, message = "Tối đa 500 ký tự") String hoatDong,
            @Size(max = 500, message = "Tối đa 500 ký tự") String ghiChu) {}

    // Chặng nhận bằng cặp (tuyenId, changId) — phân giải ra dòng TuyenChang ở service
    public record ChangReq(
            @NotNull(message = "Chọn tuyến") UUID tuyenId,
            @NotNull(message = "Chọn chặng") UUID changId,
            @NotBlank(message = "Chọn thứ") @Size(max = 5, message = "Thứ không hợp lệ") String thu,
            @Size(max = 300, message = "Tối đa 300 ký tự") String tenOverride,
            @Size(max = 1000, message = "Tối đa 1000 ký tự") String anhBiaUrl,
            @Size(max = 200, message = "Tối đa 200 mốc giờ trong một chặng") List<@Valid MocGioReq> mocGios) {}

    public record BangGiaNDReq(
            @NotBlank(message = "Tiêu đề là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String tieuDe,
            @Size(max = 500, message = "Tối đa 500 ký tự") String moTa,
            @NotBlank(message = "Nội dung là bắt buộc") @Size(max = 5000, message = "Tối đa 5000 ký tự") String noiDung) {}

    public record AddonReq(
            @NotNull(message = "Chọn dịch vụ") UUID dichVuId,
            UUID bangGiaId) {}

    public record TourRequest(
            @NotBlank(message = "Tên tour là bắt buộc") @Size(max = 200, message = "Tối đa 200 ký tự") String ten,
            UUID diemXuatPhatId,
            @Size(max = 500, message = "Tối đa 500 ký tự") String diemThamGia,
            @Size(max = 5000, message = "Tối đa 5000 ký tự") String moTa,
            @Size(max = 1000, message = "Tối đa 1000 ký tự") String anhHanhTrinhUrl,
            @Size(max = 1000, message = "Tối đa 1000 ký tự") String anhBiaUrl,
            @Size(max = 1000, message = "Tối đa 1000 ký tự") String anhBannerUrl,
            @Size(max = 1000, message = "Tối đa 1000 ký tự") String linkYoutube,
            BigDecimal soNgay,
            BigDecimal soDem,
            @Size(max = 300, message = "Tối đa 300 ký tự") String tanSuat,
            @Pattern(regexp = "khung_gio|moc_buoc", message = "Chế độ nhập giờ không hợp lệ") String cheDoGio,
            @Size(max = 200, message = "Tối đa 200 khung giờ") List<@Size(max = 10, message = "Giờ không hợp lệ") String> gios,
            @Size(max = 10, message = "Giờ không hợp lệ") String mocGioBatDau,
            BigDecimal buocNhayPhut,
            UUID bangGiaId,
            UUID dichVuId,
            UUID loaiXeId,
            BigDecimal phuThuPhongDon,
            @Size(max = 50, message = "Tối đa 50 tuyến trong một tour") List<UUID> tuyenIds,
            @Size(max = 500, message = "Tối đa 500 chặng trong một tour") List<@Valid ChangReq> changs,
            @Size(max = 200, message = "Tối đa 200 điểm") List<UUID> diemDuLichIds,
            @Size(max = 200, message = "Tối đa 200 điểm") List<UUID> diemDungIds,
            @Size(max = 100, message = "Tối đa 100 mục bảng giá nội dung") List<@Valid BangGiaNDReq> bangGiaNoiDung,
            @Size(max = 50, message = "Tối đa 50 add-on") List<@Valid AddonReq> addons,
            // Vòng 18: add-on khách sạn/nhà hàng. THIẾU (null) = giữ nguyên add-on lưu trú hiện có; mảng (kể cả rỗng) = thay toàn bộ.
            @Size(max = 50, message = "Tối đa 50 add-on lưu trú") List<com.example.booking.v2.KhoDto.AddonLuuTruReq> addonLuuTru,
            @Pattern(regexp = "nhap|da_xuat_ban|ngung_ban", message = "Trạng thái không hợp lệ") String trangThai,
            Long version) {}

    // ---- response ----
    public record MocGioRes(String gio, String hoatDong, String ghiChu) {}

    public record ThamChieu(UUID id, String ten, String trangThai) {}

    public record TourTomTat(UUID id, String ten, String trangThai) {}

    public record TuyenTrongTour(UUID id, String ten, String mau, String trangThai, int soChang, long tongNl, long tongTe, long tongEb) {}

    public record ChangTrongTour(UUID tuyenId, String tuyenTen, String tuyenMau, UUID changId, String tenGoc, String trangThaiChang,
                                 String thu, String tenOverride, String anhBiaUrl, UUID diemDiId, String diemDiTen,
                                 UUID diemDenId, String diemDenTen, List<MocGioRes> mocGios) {}

    public record DiemTrongTour(UUID id, String ten, String loaiDiem, String trangThai, boolean tuDong) {}

    public record BangGiaNDRes(String tieuDe, String moTa, String noiDung) {}

    public record GiaBan(UUID id, String ten, String trangThai, long giaNl, long giaTe, long giaEb) {}

    public record AddonRes(UUID dichVuId, String dichVuTen, String dichVuTrangThai, UUID bangGiaId, String bangGiaTen,
                           String bangGiaTrangThai, long giaNl, long giaTe, long giaEb) {}

    public record TourRes(UUID id, String ten, ThamChieu diemXuatPhat, String diemThamGia, String moTa,
                          String anhHanhTrinhUrl, String anhBiaUrl, String anhBannerUrl, String linkYoutube,
                          Integer soNgay, Integer soDem, String tanSuat, String cheDoGio, String mocGioBatDau,
                          Integer buocNhayPhut, List<String> gios, List<String> gioKhoiHanh,
                          GiaBan bangGia, ThamChieu dichVu, ThamChieu loaiXe, long phuThuPhongDon, String trangThai,
                          List<TuyenTrongTour> tuyens, long tongNl, long tongTe, long tongEb,
                          List<ChangTrongTour> changs, List<DiemTrongTour> diemDuLich, List<DiemTrongTour> diemDung,
                          List<BangGiaNDRes> bangGiaNoiDung, List<AddonRes> addons,
                          List<com.example.booking.v2.KhoDto.AddonLuuTruRes> addonLuuTru, long version) {}

    // Vòng 19 (AC-84c): gộp danh mục cho wizard Tour vào MỘT response. Mỗi mảng GIỐNG HỆT mảng của endpoint danh sách tương ứng
    // (cùng record, cùng thứ tự, không lọc) — bộ lọc "được phép chọn" là việc của từng dropdown ở frontend.
    public record TuyChonRes(List<V2Dto.DiemRes> diem, List<V2Dto.DichVuRes> dichVu, List<V2Dto.LoaiXeRes> loaiXe,
                             List<V2Dto.BangGiaRes> bangGia, List<V2Dto.TuyenRes> tuyen,
                             List<KhoDto.KhachSanRes> khachSan, List<KhoDto.NhaHangRes> nhaHang) {}

    public record TourDong(UUID id, String ten, String anhBiaUrl, int soTuyen, Integer soNgay, Integer soDem, String trangThai) {}
}
