-- Vòng 11 — giá theo 3 loại khách + breakdown đơn + chuẩn hoá định dạng giờ + tên tour
-- (context/PRD.md AC-42..AC-46, context/ARCHITECTURE.md §6/§7,
--  context/BACKWARD-COMPATIBILITY-CHECKLIST.md — Authority chốt "Legacy được phép phá"
--  qua chat 2026-09-02, intake/loops/l11/tu-chat-2026-09-02.md).
--
-- ADDITIVE-FIRST: chỉ THÊM cột nullable + UPDATE chuẩn hoá dữ liệu HIỂN THỊ. KHÔNG
-- DROP/RENAME cột đang dùng. `so_khach` GIỮ = tổng 3 loại (mọi report/DTO đọc nó vẫn chạy).
-- Chạy trên schema V16 CÓ dữ liệu thật (32 tour production). Đường xuống ở cuối file.

-- ── AC-44: 3 mức giá theo loại khách ────────────────────────────────────────────
-- gia_co_ban_per_khach GIỮ TÊN = "giá người lớn" (DECISIONS.md 2026-09-02 — không rename
-- cột đang dùng ở yeu_cau_dat_tour_tuy_chinh/don_hang). Hai cột mới nullable — tour cũ
-- NULL → service trả default (giá trẻ em = giá người lớn, giá trẻ ≤2t = 0).
ALTER TABLE tour ADD COLUMN gia_tre_em NUMERIC;
ALTER TABLE tour ADD COLUMN gia_tre_duoi_2 NUMERIC;

-- ── AC-45: breakdown 3 loại khách lưu ở yeu_cau_dat_tour_tuy_chinh ──────────────
-- DonHang đọc breakdown QUA FK (không lưu lặp). Backfill: đơn cũ coi hết là người lớn.
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ADD COLUMN so_nguoi_lon INTEGER;
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ADD COLUMN so_tre_em INTEGER;
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ADD COLUMN so_tre_duoi_2 INTEGER;
UPDATE yeu_cau_dat_tour_tuy_chinh SET so_nguoi_lon = so_khach, so_tre_em = 0, so_tre_duoi_2 = 0;
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ALTER COLUMN so_nguoi_lon SET NOT NULL;
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ALTER COLUMN so_tre_em SET NOT NULL;
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ALTER COLUMN so_tre_duoi_2 SET NOT NULL;
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ALTER COLUMN so_nguoi_lon SET DEFAULT 1;
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ALTER COLUMN so_tre_em SET DEFAULT 0;
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ALTER COLUMN so_tre_duoi_2 SET DEFAULT 0;
-- CHECK cũ `so_khach > 0` GIỮ (so_khach vẫn = tổng ≥ 1). Ràng buộc 3 loại
-- (so_nguoi_lon ≥ 1, so_nguoi_lon + so_tre_em ≤ 20) kiểm ở service, cùng pattern vòng 2/6.

-- ── AC-45: banner hero — dòng giá thứ 4 "Trẻ ≤2t" (nhãn đổi ở frontend) ─────────
ALTER TABLE hero_slide ADD COLUMN gia_tre_duoi_2 TEXT;

-- ── AC-46: chuẩn hoá moc_gio.gio "8g00"/"8h30" → "08:00"/"08:30" ───────────────
-- Chuỗi hiển thị, không có consumer parse (demotravel-web render thẳng). Chỉ đụng bản ghi
-- khớp mẫu <giờ><h|g><phút>; giá trị khác (session word từ migrate vòng 10, "Cả ngày"…)
-- giữ nguyên — re-migrate 32 tour (chuyen_demotravel.py) ghi đè bằng "HH:MM".
UPDATE moc_gio
SET gio = lpad(split_part(translate(gio, 'hg', '::'), ':', 1), 2, '0')
       || ':'
       || lpad(split_part(translate(gio, 'hg', '::'), ':', 2), 2, '0')
WHERE gio ~ '^[0-9]{1,2}[hg][0-9]{2}$';

-- ── AC-42: ten_tuyen đổi nghĩa "tên tuyến màu" → "tên tour" ─────────────────────
-- 9 seed cũ ("Tuyến Đỏ"…) → lấy hanh_trinh làm tên tour. 32 tour migrate vòng 10 đã có
-- ten_tuyen = tên tour thật (không khớp mẫu) → không đụng (DECISIONS.md 2026-09-02).
UPDATE tour SET ten_tuyen = hanh_trinh WHERE ten_tuyen ~ '^Tuyến ';

-- ══════════════════════════════════════════════════════════════════════════════
-- ⬇ ĐƯỜNG XUỐNG (down) — Flyway Community không có undo tự động; chạy tay nếu rollback
--   (DEPLOY.md §5 — rollback code KHÔNG tự rollback schema). Cột thêm mới an toàn để lại
--   (code cũ bỏ qua field lạ); các bước phá huỷ dữ liệu KHÔNG khôi phục được — phục hồi
--   ten_tuyen/gio từ backup pg_dump chạy trước deploy.
--
--   ALTER TABLE tour DROP COLUMN gia_tre_em;
--   ALTER TABLE tour DROP COLUMN gia_tre_duoi_2;
--   ALTER TABLE yeu_cau_dat_tour_tuy_chinh DROP COLUMN so_nguoi_lon;
--   ALTER TABLE yeu_cau_dat_tour_tuy_chinh DROP COLUMN so_tre_em;
--   ALTER TABLE yeu_cau_dat_tour_tuy_chinh DROP COLUMN so_tre_duoi_2;
--   ALTER TABLE hero_slide DROP COLUMN gia_tre_duoi_2;
--   -- ten_tuyen / moc_gio.gio: restore từ backup (giá trị cũ không suy ngược được)
-- ══════════════════════════════════════════════════════════════════════════════
