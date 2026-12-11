package com.example.booking.tygia;

import com.example.booking.tygia.dto.TyGiaResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * GET /api/ty-gia là endpoint public (AC-37, vòng 8) — không có SecurityConfig riêng
 * cho package tygia nên test này canh việc request không kèm auth vẫn phải trả 200,
 * và khi service báo đang dùng mặc định (chưa từng gọi API ngoài thành công) thì field
 * macDinh phải phản ánh đúng, không phải lỗi 500.
 */
@WebMvcTest(TyGiaController.class)
class TyGiaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TyGiaService tyGiaService;

    @Test
    void goiKhongCoAuth_tra200() throws Exception {
        when(tyGiaService.layTyGia()).thenReturn(Map.of("USD", new BigDecimal("0.0000395")));
        when(tyGiaService.layThoiDiemCapNhat()).thenReturn(Instant.now());
        when(tyGiaService.dangDungMacDinh()).thenReturn(false);

        mockMvc.perform(get("/api/ty-gia"))
                .andExpect(status().isOk());
    }

    @Test
    void chuaTungGoiApiNgoaiThanhCong_traMacDinhTrue_khongPhaiLoi() throws Exception {
        when(tyGiaService.layTyGia()).thenReturn(Map.of("USD", new BigDecimal("0.0000395")));
        when(tyGiaService.layThoiDiemCapNhat()).thenReturn(null);
        when(tyGiaService.dangDungMacDinh()).thenReturn(true);

        mockMvc.perform(get("/api/ty-gia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.macDinh").value(true))
                .andExpect(jsonPath("$.capNhatLuc").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.tyGia.USD").exists());
    }
}
