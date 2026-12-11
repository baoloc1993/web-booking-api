-- Đảo lại quyết định "field generic" của V9 (context/DECISIONS.md 2026-08-25, dòng
-- "Đảo lại (thay cho: V10...)") — Authority muốn quay lại đúng cấu trúc field cũ
-- (lichKhoiHanh/giaCapDoi/giaCaNhan/giaTreEm/ghiChu), không dùng khối noi_dung tự do
-- nữa. Giữ nguyên các field CRUD thêm ở V9 (ten_anh/trang_thai/nguoi_dang) — vẫn cần
-- cho màn quản lý admin.

ALTER TABLE hero_slide ADD COLUMN lich_khoi_hanh TEXT;
ALTER TABLE hero_slide ADD COLUMN gia_cap_doi TEXT;
ALTER TABLE hero_slide ADD COLUMN gia_ca_nhan TEXT;
ALTER TABLE hero_slide ADD COLUMN gia_tre_em TEXT;
ALTER TABLE hero_slide ADD COLUMN ghi_chu TEXT;

-- noi_dung là bản gộp của 5 field cũ (V9, gồm cả nội dung gốc của ghi_chu) — đổ
-- nguyên noi_dung vào ghi_chu sẽ LẶP LẠI toàn bộ lich_khoi_hanh/giá đã hiện riêng ở
-- 3 field trên (bắt được qua dogfood tự tay, không phải chỉ đọc code — STATE.md
-- §Challenge log/dogfood). Gán mặc định giống dữ liệu gốc ban đầu, để ghi_chu RỖNG —
-- admin tự điền lại nếu slide nào thật sự cần ghi chú riêng, không suy đoán lại từ
-- noi_dung (không tách được chính xác cái nào là "ghi chú gốc" giữa nội dung gộp).
UPDATE hero_slide SET
    lich_khoi_hanh = 'Xem lịch khởi hành theo từng tuyến',
    gia_cap_doi = 'Liên hệ',
    gia_ca_nhan = 'Liên hệ',
    gia_tre_em = 'Liên hệ',
    ghi_chu = NULL;

ALTER TABLE hero_slide ALTER COLUMN lich_khoi_hanh SET NOT NULL;
ALTER TABLE hero_slide ALTER COLUMN gia_cap_doi SET NOT NULL;
ALTER TABLE hero_slide ALTER COLUMN gia_ca_nhan SET NOT NULL;
ALTER TABLE hero_slide ALTER COLUMN gia_tre_em SET NOT NULL;

ALTER TABLE hero_slide DROP COLUMN noi_dung;
