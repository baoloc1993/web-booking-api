package com.example.booking.tour;

import com.example.booking.tour.dto.TourDetail;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiểm tra TourController ở biên HTTP: mã trạng thái đúng cho ca biên (404 tour không
 * tồn tại, 400 id sai định dạng — AC-5 phần "lỗi tải") và JSON trả ra không vỡ khi
 * field nullable (ghiChu, gia) là null. TourService bị mock — phần logic thật (mapping
 * entity → DTO, dữ liệu seed) đã có TourFlowIntegrationTest bao phủ trên Postgres thật.
 */
@WebMvcTest(TourController.class)
class TourControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TourService tourService;

    @Test
    void danhSachRong_tra200MangRong_khongPhaiLoi() throws Exception {
        when(tourService.danhSach()).thenReturn(List.of());

        mockMvc.perform(get("/api/tours"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void chiTietTourKhongTonTai_tra404_khongPhai500() throws Exception {
        var id = UUID.randomUUID();
        when(tourService.chiTiet(id))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tour"));

        mockMvc.perform(get("/api/tours/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void idSaiDinhDang_tra400_khongPhai500() throws Exception {
        mockMvc.perform(get("/api/tours/khong-phai-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void moGio_ghiChuNull_vaDiemThamQuan_giaNull_serializeThanhNullKhongLoi() throws Exception {
        var id = UUID.randomUUID();
        var mocGioKhongGhiChu = new TourDetail.MocGio("08:00", "Khởi hành", null);
        var ngay = new TourDetail.NgayLichTrinh(UUID.randomUUID(), 1, "Ngày 1", null, List.of(mocGioKhongGhiChu));
        var diemKhongGia = new TourDetail.DiemThamQuan("Điểm A", "Mô tả", null, "/images/attractions/diem-a.jpg");
        var bangGia = new TourDetail.MucBangGia("Giá bao gồm", "Bao gồm", List.of("Ghi chú"));
        var detail = new TourDetail(id, "TOKYO - HAKONE - TOKYO", "TOKYO - HAKONE - TOKYO", 4, 3, "Nagoya", null,
                "CN hàng tuần", "Tiếng Việt",
                BigDecimal.valueOf(45000), BigDecimal.valueOf(45000), BigDecimal.ZERO,
                "/images/tours/do.jpg", null, null, null, List.of(ngay), List.of(diemKhongGia),
                List.of(), List.of(bangGia));
        when(tourService.chiTiet(id)).thenReturn(detail);

        mockMvc.perform(get("/api/tours/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lichTrinh[0].mocGio[0].ghiChu").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.diemThamQuan[0].gia").value(org.hamcrest.Matchers.nullValue()));
    }
}
