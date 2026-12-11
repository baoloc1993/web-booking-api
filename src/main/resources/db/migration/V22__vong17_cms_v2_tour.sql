-- Vòng 17 — CMS "Open Tour Manager" (v2), vòng D: Tour wizard 5 bước (context/PRD.md AC-70..AC-74,
-- ARCHITECTURE.md §6 khối "v2" — Tour (v2), TourGio, TourTuyen, TourChang, TourMocGio, TourDiem,
-- TourBangGiaND, TourAddon).
--
-- HOÀN TOÀN ADDITIVE: 8 bảng MỚI tiền tố v2_tour*, KHÔNG ALTER/DROP bất kỳ bảng nào đang có (10 bảng v2_
-- của vòng 14–16 và mọi bảng v1 giữ nguyên). Bảng sinh ra RỖNG. Không endpoint công khai nào đọc chúng.
--
-- Cột dịch vụ/loại xe/bảng giá/điểm xuất phát/số ngày/tần suất của v2_tour để NULL được: tour LƯU DỞ ở bước ①
-- chưa có những thứ đó (AC-71); ràng buộc "phải đủ" chỉ áp khi chuyển sang `da_xuat_ban` (service kiểm).
-- FK trỏ tới thứ cần được BẢO VỆ (tuyen, diem, bang_gia, dich_vu, loai_xe) khai trần, KHÔNG ON DELETE CASCADE:
-- đó là chốt chặn cuối của ca "A xoá X trong lúc B vừa lưu Tour trỏ tới X" → service bắt lỗi trả 409.
-- FK từ bảng con lên Tour thì CASCADE (xoá Tour kéo theo toàn bộ con). Riêng v2_tour_chang.tuyen_chang_id
-- CASCADE: gỡ chặng khỏi Tuyến thì mốc giờ của nó ở các Tour đi theo (đã cảnh báo trước ở form Tuyến).
-- Mọi UNIQUE của bảng con DEFERRABLE INITIALLY DEFERRED: lưu Tour = thay toàn bộ dòng con trong một transaction,
-- Hibernate chạy INSERT trước DELETE nên UNIQUE tức thời sẽ nổ ở bước giữa.

CREATE TABLE v2_tour (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ten TEXT NOT NULL,
    diem_xuat_phat_id UUID REFERENCES v2_diem(id),
    diem_tham_gia TEXT,
    mo_ta TEXT,
    anh_hanh_trinh_url TEXT,
    anh_bia_url TEXT,
    anh_banner_url TEXT,
    link_youtube TEXT,
    so_ngay INTEGER CHECK (so_ngay BETWEEN 1 AND 60),
    so_dem INTEGER CHECK (so_dem BETWEEN 0 AND 60),
    tan_suat TEXT,
    che_do_gio TEXT NOT NULL DEFAULT 'khung_gio' CHECK (che_do_gio IN ('khung_gio', 'moc_buoc')),
    moc_gio_bat_dau TIME,
    buoc_nhay_phut INTEGER CHECK (buoc_nhay_phut BETWEEN 5 AND 720),
    bang_gia_id UUID REFERENCES v2_bang_gia(id),
    dich_vu_id UUID REFERENCES v2_dich_vu(id),
    loai_xe_id UUID REFERENCES v2_loai_xe(id),
    phu_thu_phong_don BIGINT NOT NULL DEFAULT 0 CHECK (phu_thu_phong_don BETWEEN 0 AND 1000000000000),
    trang_thai TEXT NOT NULL DEFAULT 'nhap' CHECK (trang_thai IN ('nhap', 'da_xuat_ban', 'ngung_ban')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX v2_tour_ten_uq ON v2_tour (lower(ten));
CREATE INDEX v2_tour_diem_idx ON v2_tour (diem_xuat_phat_id);
CREATE INDEX v2_tour_bang_gia_idx ON v2_tour (bang_gia_id);
CREATE INDEX v2_tour_dich_vu_idx ON v2_tour (dich_vu_id);
CREATE INDEX v2_tour_loai_xe_idx ON v2_tour (loai_xe_id);

CREATE TABLE v2_tour_gio (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id UUID NOT NULL REFERENCES v2_tour(id) ON DELETE CASCADE,
    gio TIME NOT NULL,
    thu_tu INTEGER NOT NULL CHECK (thu_tu >= 1),
    CONSTRAINT v2_tour_gio_uq UNIQUE (tour_id, gio) DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE v2_tour_tuyen (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id UUID NOT NULL REFERENCES v2_tour(id) ON DELETE CASCADE,
    tuyen_id UUID NOT NULL REFERENCES v2_tuyen(id),
    thu_tu INTEGER NOT NULL CHECK (thu_tu >= 1),
    CONSTRAINT v2_tour_tuyen_uq UNIQUE (tour_id, tuyen_id) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT v2_tour_tuyen_thu_tu_uq UNIQUE (tour_id, thu_tu) DEFERRABLE INITIALLY DEFERRED
);
CREATE INDEX v2_tour_tuyen_tuyen_idx ON v2_tour_tuyen (tuyen_id);

CREATE TABLE v2_tour_chang (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id UUID NOT NULL REFERENCES v2_tour(id) ON DELETE CASCADE,
    tuyen_chang_id UUID NOT NULL REFERENCES v2_tuyen_chang(id) ON DELETE CASCADE,
    thu TEXT NOT NULL CHECK (thu IN ('t2', 't3', 't4', 't5', 't6', 't7', 'cn')),
    ten_override TEXT,
    anh_bia_url TEXT,
    thu_tu INTEGER NOT NULL CHECK (thu_tu >= 1),
    CONSTRAINT v2_tour_chang_uq UNIQUE (tour_id, tuyen_chang_id) DEFERRABLE INITIALLY DEFERRED
);
CREATE INDEX v2_tour_chang_tc_idx ON v2_tour_chang (tuyen_chang_id);

CREATE TABLE v2_tour_moc_gio (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_chang_id UUID NOT NULL REFERENCES v2_tour_chang(id) ON DELETE CASCADE,
    gio TIME NOT NULL,
    hoat_dong TEXT NOT NULL,
    ghi_chu TEXT,
    thu_tu INTEGER NOT NULL CHECK (thu_tu >= 1)
);

CREATE TABLE v2_tour_diem (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id UUID NOT NULL REFERENCES v2_tour(id) ON DELETE CASCADE,
    diem_id UUID NOT NULL REFERENCES v2_diem(id),
    nhom TEXT NOT NULL CHECK (nhom IN ('du_lich', 'dung')),
    thu_tu INTEGER NOT NULL CHECK (thu_tu >= 1),
    CONSTRAINT v2_tour_diem_uq UNIQUE (tour_id, diem_id, nhom) DEFERRABLE INITIALLY DEFERRED
);
CREATE INDEX v2_tour_diem_diem_idx ON v2_tour_diem (diem_id);

CREATE TABLE v2_tour_bang_gia_nd (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id UUID NOT NULL REFERENCES v2_tour(id) ON DELETE CASCADE,
    tieu_de TEXT NOT NULL,
    mo_ta TEXT,
    noi_dung TEXT NOT NULL,
    thu_tu INTEGER NOT NULL CHECK (thu_tu >= 1)
);

CREATE TABLE v2_tour_addon (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id UUID NOT NULL REFERENCES v2_tour(id) ON DELETE CASCADE,
    dich_vu_id UUID NOT NULL REFERENCES v2_dich_vu(id),
    bang_gia_id UUID NOT NULL REFERENCES v2_bang_gia(id),
    CONSTRAINT v2_tour_addon_uq UNIQUE (tour_id, dich_vu_id) DEFERRABLE INITIALLY DEFERRED
);
CREATE INDEX v2_tour_addon_dv_idx ON v2_tour_addon (dich_vu_id);
CREATE INDEX v2_tour_addon_bg_idx ON v2_tour_addon (bang_gia_id);

-- ══════════════════════════════════════════════════════════════════════════════
-- ⬇ ĐƯỜNG XUỐNG (down) — chạy tay nếu rollback. Bảng mới, chưa ai đọc → DROP an toàn:
--
--   DROP TABLE v2_tour_addon; DROP TABLE v2_tour_bang_gia_nd; DROP TABLE v2_tour_diem;
--   DROP TABLE v2_tour_moc_gio; DROP TABLE v2_tour_chang; DROP TABLE v2_tour_tuyen;
--   DROP TABLE v2_tour_gio; DROP TABLE v2_tour;
-- ══════════════════════════════════════════════════════════════════════════════
