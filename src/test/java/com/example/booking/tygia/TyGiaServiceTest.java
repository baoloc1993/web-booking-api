package com.example.booking.tygia;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ca biên ARCHITECTURE.md §6 "API tỷ giá ngoài lỗi/timeout lúc khởi động": trước khi
 * @Scheduled chạy lần đầu (hoặc khi mọi lần gọi đều lỗi), layTyGia() phải trả ngay tỷ
 * giá mặc định cứng thay vì rỗng/null — đây là điều kiện để GET /api/ty-gia không bao
 * giờ trả 500 hay chặn khởi động app.
 */
class TyGiaServiceTest {

    @Test
    void khoiTao_chuaGoiApiNgoaiLanNao_traTyGiaMacDinh_khongRong() {
        TyGiaService service = new TyGiaService();

        assertThat(service.dangDungMacDinh()).isTrue();
        assertThat(service.layThoiDiemCapNhat()).isNull();
        assertThat(service.layTyGia()).isNotEmpty();
        assertThat(service.layTyGia().get("USD")).isNotNull();
    }
}
