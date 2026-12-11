-- Vòng 19 (AC-80): khoá lạc quan cho 11 thực thể gốc của CMS v2. Chỉ ADD COLUMN trên bảng v2 (không đụng bảng v1,
-- không đụng bảng con): dòng cũ nhận version = 0, không cần di trú dữ liệu.
ALTER TABLE v2_dich_vu    ADD COLUMN version bigint NOT NULL DEFAULT 0;
ALTER TABLE v2_loai_xe    ADD COLUMN version bigint NOT NULL DEFAULT 0;
ALTER TABLE v2_xe         ADD COLUMN version bigint NOT NULL DEFAULT 0;
ALTER TABLE v2_diem       ADD COLUMN version bigint NOT NULL DEFAULT 0;
ALTER TABLE v2_bang_gia   ADD COLUMN version bigint NOT NULL DEFAULT 0;
ALTER TABLE v2_chang      ADD COLUMN version bigint NOT NULL DEFAULT 0;
ALTER TABLE v2_tuyen      ADD COLUMN version bigint NOT NULL DEFAULT 0;
ALTER TABLE v2_tour       ADD COLUMN version bigint NOT NULL DEFAULT 0;
ALTER TABLE v2_khach_san  ADD COLUMN version bigint NOT NULL DEFAULT 0;
ALTER TABLE v2_nha_hang   ADD COLUMN version bigint NOT NULL DEFAULT 0;
ALTER TABLE v2_khuyen_mai ADD COLUMN version bigint NOT NULL DEFAULT 0;
