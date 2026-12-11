-- Vòng 28 (AC-129): màn Slide banner CMS v2 dùng CHUNG bảng hero_slide với /admin v1 (Authority chốt 2026-11-16,
-- intake/loops/l28 §4–§5 — legacy được phép phá đúng ở đây).
--   1. 4 cột giá TEXT → BIGINT NULL (số đồng): "18.990.000đ" → 18990000 · "Miễn phí" → 0 · chữ khác ("Liên hệ", rỗng) → NULL
--   2. mo_ta, lich_khoi_hanh bỏ NOT NULL (thiết kế chỉ bắt buộc Ảnh nền, Tên ảnh, Tiêu đề)
--   3. version — khoá lạc quan cho màn v2 (409 khi hai người sửa cùng slide)
-- KHÔNG đảo tự động được (chữ "Liên hệ" mất): đường lùi = pg_dump -t hero_slide trước deploy + xoá dòng
-- flyway_schema_history version 27 (DEPLOY.md).

CREATE FUNCTION v27_gia_so(t text) RETURNS bigint AS $$
DECLARE s text;
BEGIN
    IF t IS NULL THEN RETURN NULL; END IF;
    s := btrim(regexp_replace(t, '[\s' || chr(160) || ']+', ' ', 'g'));    -- mọi khoảng trắng (tab, xuống dòng, NBSP) → một dấu cách
    IF s ~* '^mi.{1,3}n +ph.{1,3}$' THEN RETURN 0; END IF;                 -- "Miễn phí"
    s := btrim(regexp_replace(s, '(vnđ|vnd|đ|d)\s*$', '', 'i'));            -- hậu tố tiền
    -- một kiểu dấu ngăn nghìn cho cả chuỗi ("1.246.000" hoặc "1,246,000"), tối đa 5 nhóm; "1.246.000,500" KHÔNG bị đọc nhầm thành 1,2 tỷ
    IF s ~ '^[0-9]{1,3}(\.[0-9]{3}){1,4}$' OR s ~ '^[0-9]{1,3}(,[0-9]{3}){1,4}$' THEN RETURN regexp_replace(s, '[.,]', '', 'g')::bigint; END IF;
    IF s ~ '^[0-9]{1,12}$' THEN RETURN s::bigint; END IF;
    RETURN NULL;
END $$ LANGUAGE plpgsql IMMUTABLE;

ALTER TABLE hero_slide ADD COLUMN gia_cap_doi_so    BIGINT;
ALTER TABLE hero_slide ADD COLUMN gia_ca_nhan_so    BIGINT;
ALTER TABLE hero_slide ADD COLUMN gia_tre_em_so     BIGINT;
ALTER TABLE hero_slide ADD COLUMN gia_tre_duoi_2_so BIGINT;

UPDATE hero_slide SET
    gia_cap_doi_so    = v27_gia_so(gia_cap_doi),
    gia_ca_nhan_so    = v27_gia_so(gia_ca_nhan),
    gia_tre_em_so     = v27_gia_so(gia_tre_em),
    gia_tre_duoi_2_so = v27_gia_so(gia_tre_duoi_2);

ALTER TABLE hero_slide DROP COLUMN gia_cap_doi;
ALTER TABLE hero_slide DROP COLUMN gia_ca_nhan;
ALTER TABLE hero_slide DROP COLUMN gia_tre_em;
ALTER TABLE hero_slide DROP COLUMN gia_tre_duoi_2;
ALTER TABLE hero_slide RENAME COLUMN gia_cap_doi_so    TO gia_cap_doi;
ALTER TABLE hero_slide RENAME COLUMN gia_ca_nhan_so    TO gia_ca_nhan;
ALTER TABLE hero_slide RENAME COLUMN gia_tre_em_so     TO gia_tre_em;
ALTER TABLE hero_slide RENAME COLUMN gia_tre_duoi_2_so TO gia_tre_duoi_2;

ALTER TABLE hero_slide ADD CONSTRAINT hero_slide_gia_khong_am CHECK (
    COALESCE(gia_cap_doi, 0) >= 0 AND COALESCE(gia_ca_nhan, 0) >= 0
    AND COALESCE(gia_tre_em, 0) >= 0 AND COALESCE(gia_tre_duoi_2, 0) >= 0);

DROP FUNCTION v27_gia_so(text);

ALTER TABLE hero_slide ALTER COLUMN mo_ta DROP NOT NULL;
ALTER TABLE hero_slide ALTER COLUMN lich_khoi_hanh DROP NOT NULL;
ALTER TABLE hero_slide ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
