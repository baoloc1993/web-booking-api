-- Vòng 14 — CMS "Open Tour Manager" (v2), vòng A: bốn danh mục nền (Dịch vụ · Loại xe · Xe · Điểm)
-- + gallery ảnh của Điểm (context/PRD.md AC-54..AC-59, ARCHITECTURE.md §6 khối "v2").
--
-- HOÀN TOÀN ADDITIVE, SONG SONG với v1: 5 bảng MỚI tiền tố v2_, KHÔNG FK nào sang bảng v1,
-- KHÔNG ALTER/DROP bảng v1 (Authority chốt: v2 thay mới hoàn toàn nhưng v1 vẫn phải giữ vì
-- còn người dùng — intake/loops/l14/tu-chat-2026-09-19.md §3). Bảng sinh ra RỖNG.

CREATE TABLE v2_dich_vu (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ma TEXT NOT NULL UNIQUE,
    ten TEXT NOT NULL,
    trang_thai TEXT NOT NULL DEFAULT 'hoat_dong' CHECK (trang_thai IN ('hoat_dong', 'ngung')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE v2_loai_xe (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ten TEXT NOT NULL,
    so_cho INTEGER NOT NULL CHECK (so_cho >= 1),
    dich_vu_id UUID NOT NULL REFERENCES v2_dich_vu(id),
    trang_thai TEXT NOT NULL DEFAULT 'hoat_dong' CHECK (trang_thai IN ('hoat_dong', 'ngung')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE v2_xe (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    bien_kiem_soat TEXT NOT NULL UNIQUE,
    hang_xe TEXT,
    loai_xe_id UUID NOT NULL REFERENCES v2_loai_xe(id),
    so_ghe INTEGER NOT NULL CHECK (so_ghe >= 1),
    so_dang_kiem TEXT,
    han_dang_kiem DATE,
    trang_thai TEXT NOT NULL DEFAULT 'dang_chay' CHECK (trang_thai IN ('dang_chay', 'bao_tri', 'ngung')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE v2_diem (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ma TEXT NOT NULL UNIQUE,
    ten TEXT NOT NULL,
    loai_diem TEXT NOT NULL CHECK (loai_diem IN ('don_tra', 'tham_quan', 'nghi', 'an_uong', 'trung_chuyen', 'chung')),
    quoc_gia TEXT NOT NULL,
    thanh_pho TEXT NOT NULL,
    dia_chi TEXT,
    vi_do NUMERIC(9, 6) CHECK (vi_do BETWEEN -90 AND 90),
    kinh_do NUMERIC(9, 6) CHECK (kinh_do BETWEEN -180 AND 180),
    mo_ta TEXT,
    anh_bia_url TEXT,
    gia_tu NUMERIC,
    gia_den NUMERIC,
    trang_thai TEXT NOT NULL DEFAULT 'hoat_dong' CHECK (trang_thai IN ('hoat_dong', 'ngung')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- nửa toạ độ là rác: cả hai cùng có hoặc cùng NULL
    CONSTRAINT v2_diem_toa_do_du_cap CHECK ((vi_do IS NULL) = (kinh_do IS NULL)),
    CONSTRAINT v2_diem_khoang_gia CHECK (gia_tu IS NULL OR gia_den IS NULL OR gia_tu <= gia_den)
);

CREATE TABLE v2_diem_anh (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    diem_id UUID NOT NULL REFERENCES v2_diem(id) ON DELETE CASCADE,
    url TEXT NOT NULL,
    thu_tu INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX v2_loai_xe_dich_vu_idx ON v2_loai_xe (dich_vu_id);
CREATE INDEX v2_xe_loai_xe_idx ON v2_xe (loai_xe_id);
CREATE INDEX v2_diem_thanh_pho_idx ON v2_diem (thanh_pho);
CREATE INDEX v2_diem_anh_diem_idx ON v2_diem_anh (diem_id, thu_tu);

-- ══════════════════════════════════════════════════════════════════════════════
-- ⬇ ĐƯỜNG XUỐNG (down) — chạy tay nếu rollback. Bảng mới, v1 không đọc → DROP an toàn:
--
--   DROP TABLE v2_diem_anh; DROP TABLE v2_diem; DROP TABLE v2_xe;
--   DROP TABLE v2_loai_xe; DROP TABLE v2_dich_vu;
-- ══════════════════════════════════════════════════════════════════════════════
