-- Vòng 2: bổ khuyết giá cơ bản/khách cho Tour + luồng đặt tour tùy chỉnh.
-- "Điểm tham gia" KHÔNG phải danh sách cố định riêng — là một điểm dừng trong
-- chính lịch trình tour đang xem (NgayLichTrinh), theo ảnh tham chiếu Authority
-- gửi giữa pha I (context/DECISIONS.md, dòng "SỬA LẠI (giữa pha I)").
-- Xem context/PRD.md §7 "Vòng 2 — chốt thêm" và context/ARCHITECTURE.md §6.

ALTER TABLE tour ADD COLUMN gia_co_ban_per_khach NUMERIC;

UPDATE tour SET gia_co_ban_per_khach = 45000 WHERE ten_tuyen = 'Tuyến Đỏ';
UPDATE tour SET gia_co_ban_per_khach = 32000 WHERE ten_tuyen = 'Tuyến Xanh Biển';
UPDATE tour SET gia_co_ban_per_khach = 40000 WHERE ten_tuyen = 'Tuyến Xanh Lá';
UPDATE tour SET gia_co_ban_per_khach = 55000 WHERE ten_tuyen = 'Tuyến Vàng';
UPDATE tour SET gia_co_ban_per_khach = 38000 WHERE ten_tuyen = 'Tuyến Tím';
UPDATE tour SET gia_co_ban_per_khach = 30000 WHERE ten_tuyen = 'Tuyến Bạc';
UPDATE tour SET gia_co_ban_per_khach = 33000 WHERE ten_tuyen = 'Tuyến Hồng';
UPDATE tour SET gia_co_ban_per_khach = 30000 WHERE ten_tuyen = 'Tuyến Cam';
UPDATE tour SET gia_co_ban_per_khach = 18000 WHERE ten_tuyen = 'Tuyến Nâu';

ALTER TABLE tour ALTER COLUMN gia_co_ban_per_khach SET NOT NULL;

CREATE TABLE yeu_cau_dat_tour_tuy_chinh (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id             UUID NOT NULL REFERENCES tour(id),
    ngay_lich_trinh_id  UUID NOT NULL REFERENCES ngay_lich_trinh(id),
    ngay_khoi_hanh      DATE NOT NULL,
    so_khach            INTEGER NOT NULL CHECK (so_khach > 0),
    tong_gia            NUMERIC NOT NULL,
    tao_luc             TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_yeu_cau_dat_tour_tour ON yeu_cau_dat_tour_tuy_chinh(tour_id);
CREATE INDEX idx_yeu_cau_dat_tour_ngay_lich_trinh ON yeu_cau_dat_tour_tuy_chinh(ngay_lich_trinh_id);
