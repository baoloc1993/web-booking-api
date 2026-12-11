package com.example.booking.tour;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Ca biên AC-5: danh sách tour rỗng phải trả về mảng rỗng (200 []), không phải lỗi —
 * đây là điểm dễ sai khi ai đó đổi service để ném exception hoặc trả null lúc chưa
 * seed dữ liệu / bảng bị xoá sạch.
 */
@ExtendWith(MockitoExtension.class)
class TourServiceTest {

    @Mock
    private TourRepository repository;

    @Test
    void danhSachRong_traVeMangRong_khongPhaiLoi() {
        when(repository.findAll()).thenReturn(List.of());

        TourService service = new TourService(repository);
        var ketQua = service.danhSach();

        assertThat(ketQua).isNotNull();
        assertThat(ketQua).isEmpty();
    }
}
