-- Vòng 4 — CRUD tour ở trang admin (context/ARCHITECTURE.md §6, §8, DECISIONS.md
-- 2026-08-21). Ba cột mới, tất cả nullable — additive, không phá dữ liệu đã seed
-- từ vòng 1 và không đổi shape response public GET /api/tours(/:id) (chỉ thêm field).

ALTER TABLE tour ADD COLUMN anh_hanh_trinh_url TEXT;
ALTER TABLE tour ADD COLUMN youtube_url TEXT;
ALTER TABLE ngay_lich_trinh ADD COLUMN anh_url TEXT;
