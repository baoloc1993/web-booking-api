-- Vòng 5: CRUD slide banner ở admin (context/PRD.md AC-18..AC-23). Đổi hero_slide từ
-- "mỗi field text cứng theo cấu trúc giá tour" sang field generic hơn theo yêu cầu
-- Authority (context/DECISIONS.md 2026-08-25, intake/loops/l5/tu-chat-2026-08-25.md):
-- giữ ten/mo_ta, gộp lich_khoi_hanh+3 giá+ghi_chu thành một field noi_dung tự do,
-- thêm ten_anh/trang_thai/nguoi_dang cho màn quản lý.

ALTER TABLE hero_slide ADD COLUMN ten_anh TEXT;
ALTER TABLE hero_slide ADD COLUMN trang_thai TEXT;
ALTER TABLE hero_slide ADD COLUMN nguoi_dang TEXT;
ALTER TABLE hero_slide ADD COLUMN noi_dung TEXT;

UPDATE hero_slide SET
    ten_anh = COALESCE(NULLIF(split_part(anh_url, '/', -1), ''), 'slide.jpg'),
    trang_thai = 'hoat_dong',
    nguoi_dang = 'admin',
    noi_dung = concat_ws(E'\n', lich_khoi_hanh,
        'Cặp đôi ' || gia_cap_doi || ' | Cá nhân ' || gia_ca_nhan || ' | Trẻ em ' || gia_tre_em,
        NULLIF(ghi_chu, ''));

ALTER TABLE hero_slide ALTER COLUMN ten_anh SET NOT NULL;
ALTER TABLE hero_slide ALTER COLUMN trang_thai SET NOT NULL;
ALTER TABLE hero_slide ALTER COLUMN nguoi_dang SET NOT NULL;
ALTER TABLE hero_slide ALTER COLUMN noi_dung SET NOT NULL;

ALTER TABLE hero_slide DROP COLUMN lich_khoi_hanh;
ALTER TABLE hero_slide DROP COLUMN gia_cap_doi;
ALTER TABLE hero_slide DROP COLUMN gia_ca_nhan;
ALTER TABLE hero_slide DROP COLUMN gia_tre_em;
ALTER TABLE hero_slide DROP COLUMN ghi_chu;
