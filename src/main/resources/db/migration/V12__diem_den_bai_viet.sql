-- Bug fix: trang chủ có UI "Điểm đến yêu thích" nhưng chưa có màn CRM quản lý và
-- chưa có trang chi tiết dạng bài viết khi bấm vào một điểm đến. Thêm slug (định danh
-- URL trang chi tiết) và nội dung bài viết (mỗi dòng một đoạn, cùng quy ước với
-- bang_gia_muc.noi_dung_doan_van).

ALTER TABLE diem_den ADD COLUMN slug TEXT;
UPDATE diem_den SET slug = lower(regexp_replace(trim(thanh_pho), '\s+', '-', 'g')) WHERE slug IS NULL;
ALTER TABLE diem_den ALTER COLUMN slug SET NOT NULL;
ALTER TABLE diem_den ADD CONSTRAINT diem_den_slug_key UNIQUE (slug);

ALTER TABLE diem_den ADD COLUMN noi_dung TEXT;
