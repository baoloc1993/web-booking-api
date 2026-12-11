-- AC-4 đòi hỏi đủ ba khối (giá bao gồm / giá không bao gồm / ghi chú) luôn hiện, không điều kiện.
-- Toàn bộ seed hiện có đã điền ghi_chu thật cho mọi tour; khoá NOT NULL để tương lai không lỡ bỏ trống.
ALTER TABLE bang_gia ALTER COLUMN ghi_chu SET NOT NULL;
