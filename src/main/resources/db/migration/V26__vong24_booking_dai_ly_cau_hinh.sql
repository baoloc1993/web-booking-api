-- Vòng 24 — CMS v2: Booking · Đại lý · Cấu hình Đại lý (context/PRD.md AC-108..AC-114,
-- ARCHITECTURE.md §6 khối "vòng 24").
--
-- HOÀN TOÀN ADDITIVE: 4 bảng MỚI + 1 sequence, chỉ CREATE TABLE/INDEX + INSERT bổ sung booking cho đơn web v2 đã có.
-- KHÔNG ALTER/UPDATE/DROP bảng nào đang có (don_hang, yeu_cau_dat_tour_tuy_chinh, v2_* giữ nguyên).
--
-- FK trỏ tới thứ cần được BẢO VỆ (đại lý, tour, tuyến, nốt, điểm, đơn hàng) khai trần, KHÔNG CASCADE — service đếm và
-- trả 409 trước; FK là chốt chặn cuối. Khách của booking → booking thì CASCADE.

CREATE TABLE v2_dai_ly (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version BIGINT NOT NULL DEFAULT 0,
    ma TEXT NOT NULL,
    ten TEXT NOT NULL,
    hang TEXT NOT NULL CHECK (hang IN ('chien_luoc', 'tieu_chuan', 'ctv')),
    ma_so_thue TEXT,
    nguoi_dai_dien TEXT NOT NULL,
    thi_truong TEXT NOT NULL,
    so_dien_thoai TEXT NOT NULL,
    email TEXT NOT NULL,
    dia_chi TEXT NOT NULL,
    ty_le_chiet_khau NUMERIC(5, 2) NOT NULL CHECK (ty_le_chiet_khau BETWEEN 0 AND 100),
    han_muc_cong_no BIGINT NOT NULL DEFAULT 0 CHECK (han_muc_cong_no BETWEEN 0 AND 1000000000000),
    thoi_han_thanh_toan INTEGER NOT NULL DEFAULT 15 CHECK (thoi_han_thanh_toan BETWEEN 0 AND 3650),
    ghi_chu TEXT,
    trang_thai TEXT NOT NULL DEFAULT 'hoat_dong' CHECK (trang_thai IN ('hoat_dong', 'ngung')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX v2_dai_ly_ma_uq ON v2_dai_ly (lower(ma));

-- Đúng MỘT dòng (id = 1). Chưa có dòng = dùng mặc định của bản thiết kế (service trả khi GET).
CREATE TABLE v2_cau_hinh_dai_ly (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    version BIGINT NOT NULL DEFAULT 0,
    noi_dung JSONB NOT NULL,
    cap_nhat_luc TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE SEQUENCE v2_booking_seq START WITH 1;

CREATE TABLE v2_booking (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version BIGINT NOT NULL DEFAULT 0,
    ma TEXT NOT NULL UNIQUE,
    nguon TEXT NOT NULL CHECK (nguon IN ('dai_ly', 'khach_tu_dat')),
    dai_ly_id UUID REFERENCES v2_dai_ly(id),
    kenh TEXT NOT NULL CHECK (kenh IN ('website_b2b', 'tong_dai', 'ota', 'cong_khach_hang')),
    hinh_thuc TEXT NOT NULL CHECK (hinh_thuc IN ('tour', 'doan')),
    tour_v2_id UUID REFERENCES v2_tour(id),
    ngay_khoi_hanh DATE,
    tuyen_id UUID REFERENCES v2_tuyen(id),
    not_id UUID REFERENCES v2_not(id),
    ngay_di DATE,
    diem_len_id UUID REFERENCES v2_diem(id),
    diem_xuong_id UUID REFERENCES v2_diem(id),
    chang_tu INTEGER,
    chang_den INTEGER,
    nguoi_dat_ten TEXT NOT NULL,
    nguoi_dat_sdt TEXT NOT NULL,
    nguoi_dat_email TEXT,
    tong_goc BIGINT NOT NULL CHECK (tong_goc BETWEEN 0 AND 1000000000000),
    phu_thu BIGINT NOT NULL DEFAULT 0 CHECK (phu_thu BETWEEN 0 AND 1000000000000),
    chiet_khau_pt NUMERIC(5, 2) NOT NULL DEFAULT 0 CHECK (chiet_khau_pt BETWEEN 0 AND 100),
    ma_khuyen_mai TEXT,
    tong_thanh_toan BIGINT NOT NULL CHECK (tong_thanh_toan >= 0),
    han_thanh_toan DATE,
    phuong_thuc TEXT CHECK (phuong_thuc IN ('chuyen_khoan', 'the')),
    trang_thai_tt TEXT NOT NULL DEFAULT 'chua' CHECK (trang_thai_tt IN ('chua', 'mot_phan', 'du', 'qua_han', 'hoan_tien')),
    trang_thai TEXT NOT NULL DEFAULT 'giu_cho' CHECK (trang_thai IN ('giu_cho', 'cho_thanh_toan', 'xac_nhan', 'hoan_tat', 'da_huy')),
    phi_huy BIGINT CHECK (phi_huy >= 0),
    da_chot_ck_thanh_toan BOOLEAN NOT NULL DEFAULT false,
    ghi_chu TEXT,
    nhat_ky TEXT,
    don_hang_id UUID UNIQUE REFERENCES don_hang(id),
    khoa_chong_trung UUID UNIQUE,
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT v2_booking_nguon_dai_ly CHECK ((nguon = 'dai_ly') = (dai_ly_id IS NOT NULL)),
    CONSTRAINT v2_booking_hinh_thuc_tour CHECK (hinh_thuc <> 'tour' OR (tour_v2_id IS NOT NULL AND ngay_khoi_hanh IS NOT NULL)),
    CONSTRAINT v2_booking_hinh_thuc_doan CHECK (hinh_thuc <> 'doan' OR (tuyen_id IS NOT NULL AND not_id IS NOT NULL AND ngay_di IS NOT NULL
        AND diem_len_id IS NOT NULL AND diem_xuong_id IS NOT NULL AND chang_tu IS NOT NULL AND chang_den IS NOT NULL AND chang_tu <= chang_den))
);
CREATE INDEX v2_booking_tao_luc_idx ON v2_booking (tao_luc DESC);
CREATE INDEX v2_booking_dai_ly_idx ON v2_booking (dai_ly_id) WHERE dai_ly_id IS NOT NULL;
CREATE INDEX v2_booking_not_ngay_idx ON v2_booking (not_id, ngay_di) WHERE not_id IS NOT NULL;
CREATE INDEX v2_booking_tour_ngay_idx ON v2_booking (tour_v2_id, ngay_khoi_hanh) WHERE tour_v2_id IS NOT NULL;

CREATE TABLE v2_booking_khach (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL REFERENCES v2_booking(id) ON DELETE CASCADE,
    thu_tu INTEGER NOT NULL CHECK (thu_tu >= 1),
    ho_ten TEXT NOT NULL,
    ngay_sinh DATE,
    gioi_tinh TEXT CHECK (gioi_tinh IN ('nam', 'nu', 'khac')),
    loai_gia TEXT NOT NULL CHECK (loai_gia IN ('nguoi_lon', 'tre_em_ghe', 'tre_em_khong_ghe', 'em_be')),
    so_dien_thoai TEXT,
    ho_chieu TEXT,
    yeu_cau TEXT,
    CONSTRAINT v2_booking_khach_uq UNIQUE (booking_id, thu_tu) DEFERRABLE INITIALLY DEFERRED
);

-- Bổ sung booking cho đơn web đặt trên Tour v2 (vòng 23) đã có trước vòng 24 — nguồn "Khách tự đặt", kênh "Cổng khách hàng".
-- Đơn trên tour v1 (tour_id) KHÔNG vào Booking. Ngày sinh/giới tính của khách web không có → để trống.
INSERT INTO v2_booking (ma, nguon, kenh, hinh_thuc, tour_v2_id, ngay_khoi_hanh, nguoi_dat_ten, nguoi_dat_sdt, nguoi_dat_email,
                        tong_goc, tong_thanh_toan, trang_thai_tt, trang_thai, don_hang_id, tao_luc)
SELECT 'OT-' || to_char(d.tao_luc, 'YYMM') || '-' || lpad(nextval('v2_booking_seq')::text, 4, '0'),
       'khach_tu_dat', 'cong_khach_hang', 'tour', y.tour_v2_id, y.ngay_khoi_hanh, d.ho_ten, d.so_dien_thoai, d.email,
       round(d.tong_tien), round(d.tong_tien),
       CASE d.trang_thai WHEN 'DA_THANH_TOAN' THEN 'du' ELSE 'chua' END,
       CASE d.trang_thai WHEN 'DA_THANH_TOAN' THEN 'xac_nhan' WHEN 'DA_HUY' THEN 'da_huy' ELSE 'cho_thanh_toan' END,
       d.id, d.tao_luc
FROM don_hang d
JOIN yeu_cau_dat_tour_tuy_chinh y ON y.id = d.yeu_cau_dat_tour_tuy_chinh_id
WHERE y.tour_v2_id IS NOT NULL
ORDER BY d.tao_luc;

INSERT INTO v2_booking_khach (booking_id, thu_tu, ho_ten, loai_gia, so_dien_thoai)
SELECT b.id, g.n,
       CASE WHEN g.n = 1 THEN d.ho_ten ELSE 'Khách ' || g.n END,
       CASE WHEN g.n <= y.so_nguoi_lon THEN 'nguoi_lon'
            WHEN g.n <= y.so_nguoi_lon + y.so_tre_em THEN 'tre_em_ghe'
            ELSE 'em_be' END,
       CASE WHEN g.n = 1 THEN d.so_dien_thoai END
FROM v2_booking b
JOIN don_hang d ON d.id = b.don_hang_id
JOIN yeu_cau_dat_tour_tuy_chinh y ON y.id = d.yeu_cau_dat_tour_tuy_chinh_id
CROSS JOIN LATERAL generate_series(1, greatest(1, y.so_nguoi_lon + y.so_tre_em + y.so_tre_duoi_2)) AS g(n);

-- Rollback (chạy tay, chỉ khi cần gỡ vòng 24; không đụng don_hang):
--   DROP TABLE v2_booking_khach; DROP TABLE v2_booking; DROP SEQUENCE v2_booking_seq;
--   DROP TABLE v2_cau_hinh_dai_ly; DROP TABLE v2_dai_ly;
--   DELETE FROM flyway_schema_history WHERE version = '26';
