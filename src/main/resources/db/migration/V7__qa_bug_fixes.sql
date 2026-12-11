-- Fix bug QA báo 2026-08-24 (context/DECISIONS.md): banner riêng khỏi anh_url, điểm
-- dừng có cờ quốc gia, hero banner + điểm đến cho trang open-tour, bảng giá dạng list.

-- #6: anh_url đang bị dùng kép làm banner lẫn poster tour detail — tách banner_url riêng.
ALTER TABLE tour ADD COLUMN banner_url TEXT;

-- #5: điểm dừng trong hành trình, kèm cờ quốc gia (mã ISO-2, khớp FlagIcon phía FE).
-- thu_tu KHÔNG unique — admin lưu bằng xoá hết/tạo lại toàn bộ danh sách mỗi lần (không
-- match lại theo id như ngay_lich_trinh), nên insert mới và delete orphan xen kẽ trong
-- cùng 1 flush; ràng buộc unique sẽ vỡ tạm thời dù kết quả cuối đúng.
CREATE TABLE diem_dung (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id     UUID NOT NULL REFERENCES tour(id) ON DELETE CASCADE,
    thu_tu      INTEGER NOT NULL,
    ten         TEXT NOT NULL,
    ma_quoc_gia TEXT NOT NULL
);
CREATE INDEX idx_diem_dung_tour ON diem_dung(tour_id);

-- #2: hero banner của trang open-tour — nội dung chung, không gắn 1 tour cụ thể.
CREATE TABLE hero_slide (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    thu_tu          INTEGER NOT NULL UNIQUE,
    ten             TEXT NOT NULL,
    mo_ta           TEXT NOT NULL,
    lich_khoi_hanh  TEXT NOT NULL,
    gia_cap_doi     TEXT NOT NULL,
    gia_ca_nhan     TEXT NOT NULL,
    gia_tre_em      TEXT NOT NULL,
    ghi_chu         TEXT,
    anh_url         TEXT NOT NULL
);

-- #3: điểm đến được yêu thích nhất, theo vùng.
CREATE TABLE diem_den (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    thu_tu      INTEGER NOT NULL UNIQUE,
    thanh_pho   TEXT NOT NULL,
    so_tour     TEXT NOT NULL,
    vung        TEXT NOT NULL,
    anh_url     TEXT NOT NULL
);

-- #7: bảng giá đổi từ 3 cột cố định sang danh sách mục (tiêu đề + nội dung mô tả),
-- khớp MucBangGia[] mà FE đã mock (demotravel-web mockBooking.ts) — tab "Bảng giá" cần
-- hiển thị mô tả cho từng mục, không chỉ 3 khối cố định. thu_tu không unique — cùng lý
-- do diem_dung ở trên (AdminTourService thay toàn bộ danh sách mỗi lần lưu).
CREATE TABLE bang_gia_muc (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id             UUID NOT NULL REFERENCES tour(id) ON DELETE CASCADE,
    thu_tu              INTEGER NOT NULL,
    tieu_de             TEXT NOT NULL,
    noi_dung_tieu_de    TEXT NOT NULL,
    noi_dung_doan_van   TEXT NOT NULL
);
CREATE INDEX idx_bang_gia_muc_tour ON bang_gia_muc(tour_id);

-- Chuyển dữ liệu bang_gia cũ (nếu có) sang 3 mục tương ứng trước khi xoá bảng cũ.
INSERT INTO bang_gia_muc (tour_id, thu_tu, tieu_de, noi_dung_tieu_de, noi_dung_doan_van)
SELECT tour_id, 1, 'Giá bao gồm', 'Giá bao gồm', gia_bao_gom FROM bang_gia;

INSERT INTO bang_gia_muc (tour_id, thu_tu, tieu_de, noi_dung_tieu_de, noi_dung_doan_van)
SELECT tour_id, 2, 'Giá không bao gồm', 'Giá không bao gồm', gia_khong_bao_gom FROM bang_gia;

INSERT INTO bang_gia_muc (tour_id, thu_tu, tieu_de, noi_dung_tieu_de, noi_dung_doan_van)
SELECT tour_id, 3, 'Ghi chú', 'Ghi chú', ghi_chu FROM bang_gia WHERE ghi_chu IS NOT NULL AND ghi_chu <> '';

DROP TABLE bang_gia;
