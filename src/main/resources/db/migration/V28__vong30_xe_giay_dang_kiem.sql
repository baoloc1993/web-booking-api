-- Vòng 30 (AC-134): thiết kế BA vẽ ô tải ảnh/PDF "Giấy đăng kiểm" ở form Xe. Chỉ THÊM một cột nullable —
-- jar cũ bỏ qua cột thừa nên đường lùi không cần xoá cột (DECISIONS.md vòng 30).
ALTER TABLE v2_xe ADD COLUMN giay_dang_kiem_url TEXT;
