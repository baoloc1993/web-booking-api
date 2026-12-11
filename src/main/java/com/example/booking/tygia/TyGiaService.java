package com.example.booking.tygia;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tỷ giá quy đổi 5 tiền tệ so với VND (AC-37, vòng 8) — cache thuần in-memory, KHÔNG
 * có bảng DB (ARCHITECTURE.md §8: sai lệch vài giờ chấp nhận được, không phải dữ liệu
 * giao dịch). Nguồn: open.er-api.com (free-tier, không cần API key) — base USD vì
 * base VND không ổn định trên free tier của nhiều nhà cung cấp; tự quy đổi chéo qua USD.
 */
@Service
public class TyGiaService {

    private static final Logger log = LoggerFactory.getLogger(TyGiaService.class);

    private static final String EXTERNAL_API_URL = "https://open.er-api.com/v6/latest/USD";

    // Fallback khi chưa từng gọi thành công lần nào (ARCHITECTURE.md §6 ca biên "API
    // tỷ giá ngoài lỗi/timeout lúc khởi động") — ước lượng gần đúng lúc viết code,
    // không phải nguồn tỷ giá chính thức. Đơn vị: 1 VND = X đơn vị tiền tệ đích.
    private static final Map<String, BigDecimal> TY_GIA_MAC_DINH = Map.of(
            "JPY", new BigDecimal("0.0057"),
            "USD", new BigDecimal("0.0000395"),
            "EUR", new BigDecimal("0.0000365"),
            "KRW", new BigDecimal("0.0525")
    );

    private final RestClient restClient;
    private volatile Map<String, BigDecimal> tyGiaHienTai = TY_GIA_MAC_DINH;
    private volatile Instant capNhatLuc = null;

    public TyGiaService() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(5_000);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    // initialDelay=0 → thử gọi ngay khi context khởi động xong, chạy trên thread pool
    // scheduling riêng nên KHÔNG chặn khởi động app; trong lúc chờ kết quả, tyGiaHienTai
    // đã sẵn có TY_GIA_MAC_DINH nên GET /api/ty-gia luôn trả được ngay từ request đầu.
    @Scheduled(initialDelay = 0, fixedRate = 6 * 60 * 60 * 1000)
    public void capNhatTyGia() {
        try {
            ExternalRateResponse res = restClient.get()
                    .uri(EXTERNAL_API_URL)
                    .retrieve()
                    .body(ExternalRateResponse.class);

            if (res == null || res.rates() == null) {
                throw new IllegalStateException("Response rỗng");
            }
            BigDecimal donViUsdPerVnd = res.rates().get("VND");
            if (donViUsdPerVnd == null || donViUsdPerVnd.signum() == 0) {
                throw new IllegalStateException("Thiếu tỷ giá VND trong response");
            }

            Map<String, BigDecimal> next = new ConcurrentHashMap<>();
            for (String ma : TY_GIA_MAC_DINH.keySet()) {
                BigDecimal donViPerUsd = res.rates().get(ma);
                if (donViPerUsd == null) continue;
                // ma per VND = (ma per USD) / (VND per USD)
                next.put(ma, donViPerUsd.divide(donViUsdPerVnd, 12, RoundingMode.HALF_UP));
            }
            if (next.isEmpty()) {
                throw new IllegalStateException("Không đổi được tỷ giá nào từ response");
            }

            this.tyGiaHienTai = next;
            this.capNhatLuc = Instant.now();
            log.info("Cập nhật tỷ giá thành công lúc {}: {}", capNhatLuc, next);
        } catch (Exception e) {
            // Ca biên ARCHITECTURE.md §6: giữ nguyên cache/mặc định cũ, không xoá/reset —
            // tỷ giá hơi cũ còn hơn không hiện được giá.
            log.warn("Lấy tỷ giá ngoài thất bại, giữ nguyên tỷ giá hiện có (cập nhật lần cuối: {}): {}",
                    capNhatLuc, e.getMessage());
        }
    }

    public Map<String, BigDecimal> layTyGia() {
        return tyGiaHienTai;
    }

    public Instant layThoiDiemCapNhat() {
        return capNhatLuc;
    }

    public boolean dangDungMacDinh() {
        return capNhatLuc == null;
    }

    private record ExternalRateResponse(String result, Map<String, BigDecimal> rates) {}
}
