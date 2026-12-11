-- Vòng 23 (AC-105) — đặt tour trên Tour v2, đơn ghi vào CHÍNH bảng đơn cũ để admin v1
-- "Đơn hàng" vẫn thấy (CMS v2 không có mục đơn hàng). Chỉ ADD + nới NOT NULL — mọi dòng cũ
-- giữ nguyên, API v1 không đổi (BACKWARD-COMPATIBILITY-CHECKLIST.md §1b).
--
-- tour_chang_dau_id / tour_chang_cuoi_id KHÔNG có FK: CMS v2 thay toàn bộ dòng v2_tour_chang
-- mỗi lần lưu wizard (orphanRemoval) — FK sẽ làm CMS không lưu được tour đã có đơn
-- (STATE.md §Challenge log pha I vòng 23). Chỉ là dấu vết; số ngày thực đi chụp vào
-- so_ngay_thuc_te lúc đặt.

ALTER TABLE yeu_cau_dat_tour_tuy_chinh ADD COLUMN tour_v2_id UUID REFERENCES v2_tour(id);
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ADD COLUMN tour_chang_dau_id UUID;
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ADD COLUMN tour_chang_cuoi_id UUID;
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ADD COLUMN so_ngay_thuc_te INTEGER;

ALTER TABLE yeu_cau_dat_tour_tuy_chinh ALTER COLUMN tour_id DROP NOT NULL;
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ALTER COLUMN ngay_lich_trinh_id DROP NOT NULL;

-- Đúng một trong hai hệ: dòng cũ (tour_id có, tour_v2_id null) thoả sẵn.
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ADD CONSTRAINT yeu_cau_dung_mot_he
    CHECK ((tour_id IS NULL) <> (tour_v2_id IS NULL));
ALTER TABLE yeu_cau_dat_tour_tuy_chinh ADD CONSTRAINT yeu_cau_v1_co_ngay
    CHECK (tour_id IS NULL OR ngay_lich_trinh_id IS NOT NULL);

CREATE INDEX idx_yeu_cau_tour_v2 ON yeu_cau_dat_tour_tuy_chinh (tour_v2_id) WHERE tour_v2_id IS NOT NULL;

-- Rollback (chỉ khi chưa có đơn v2):
--   DELETE FROM don_hang WHERE yeu_cau_dat_tour_tuy_chinh_id IN (SELECT id FROM yeu_cau_dat_tour_tuy_chinh WHERE tour_v2_id IS NOT NULL);
--   DELETE FROM yeu_cau_dat_tour_tuy_chinh WHERE tour_v2_id IS NOT NULL;
--   ALTER TABLE yeu_cau_dat_tour_tuy_chinh DROP CONSTRAINT yeu_cau_v1_co_ngay, DROP CONSTRAINT yeu_cau_dung_mot_he;
--   ALTER TABLE yeu_cau_dat_tour_tuy_chinh ALTER COLUMN tour_id SET NOT NULL, ALTER COLUMN ngay_lich_trinh_id SET NOT NULL;
--   ALTER TABLE yeu_cau_dat_tour_tuy_chinh DROP COLUMN so_ngay_thuc_te, DROP COLUMN tour_chang_cuoi_id,
--     DROP COLUMN tour_chang_dau_id, DROP COLUMN tour_v2_id;
