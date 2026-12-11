-- Bug fix: tour detail thiếu "điểm tham gia" (điểm đón khách) — cột mới, nullable,
-- additive, không đổi shape response cũ (chỉ thêm field).

ALTER TABLE tour ADD COLUMN diem_tham_gia TEXT;
