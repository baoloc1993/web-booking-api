-- Vòng 16 — CMS "Open Tour Manager" (v2), vòng C: Tuyến & Nốt (context/PRD.md AC-65..AC-69,
-- ARCHITECTURE.md §6 khối "v2" — Tuyen, TuyenChang, Not).
--
-- HOÀN TOÀN ADDITIVE: 3 bảng MỚI tiền tố v2_, KHÔNG ALTER/DROP bất kỳ bảng nào đang có (7 bảng v2_
-- của vòng 14–15 và mọi bảng v1 giữ nguyên). Bảng sinh ra RỖNG.
-- FK trỏ tới thứ cần được BẢO VỆ (chang_id, xe_id) khai trần, KHÔNG ON DELETE CASCADE: đó là chốt chặn
-- cuối của ca "A xoá Chặng/Xe trong lúc B vừa thêm vào Tuyến/Nốt" → service bắt lỗi trả 409.
-- FK từ bảng con lên Tuyến thì CASCADE: xoá Tuyến kéo theo dòng nối + Nốt của nó (AC-66/67).

CREATE TABLE v2_tuyen (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ten TEXT NOT NULL,
    mau TEXT NOT NULL CHECK (mau IN ('do', 'vang', 'hong', 'xanh_bien', 'tim', 'cam', 'xanh_la', 'bac', 'nau')),
    dieu_chinh_gia BIGINT NOT NULL DEFAULT 0 CHECK (dieu_chinh_gia BETWEEN -1000000000000 AND 1000000000000),
    trang_thai TEXT NOT NULL DEFAULT 'hoat_dong' CHECK (trang_thai IN ('hoat_dong', 'ngung')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX v2_tuyen_ten_uq ON v2_tuyen (lower(ten));

CREATE TABLE v2_tuyen_chang (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tuyen_id UUID NOT NULL REFERENCES v2_tuyen(id) ON DELETE CASCADE,
    chang_id UUID NOT NULL REFERENCES v2_chang(id),
    thu_tu INTEGER NOT NULL CHECK (thu_tu >= 1),
    CONSTRAINT v2_tuyen_chang_uq UNIQUE (tuyen_id, chang_id),
    -- hoãn tới commit: đổi chỗ hai chặng (swap thu_tu) trong một transaction không vướng ở bước giữa
    CONSTRAINT v2_tuyen_chang_thu_tu_uq UNIQUE (tuyen_id, thu_tu) DEFERRABLE INITIALLY DEFERRED
);
CREATE INDEX v2_tuyen_chang_chang_idx ON v2_tuyen_chang (chang_id);

CREATE TABLE v2_not (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tuyen_id UUID NOT NULL REFERENCES v2_tuyen(id) ON DELETE CASCADE,
    ten TEXT NOT NULL,
    gio_xuat_phat TIME NOT NULL,
    xe_id UUID NOT NULL REFERENCES v2_xe(id),
    cac_thu TEXT NOT NULL,
    trang_thai TEXT NOT NULL DEFAULT 'hoat_dong' CHECK (trang_thai IN ('hoat_dong', 'ngung')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- tên nốt không trùng TRONG CÙNG tuyến, không phân biệt hoa thường (service đã trim)
CREATE UNIQUE INDEX v2_not_ten_uq ON v2_not (tuyen_id, lower(ten));
CREATE INDEX v2_not_xe_gio_idx ON v2_not (xe_id, gio_xuat_phat);

-- ══════════════════════════════════════════════════════════════════════════════
-- ⬇ ĐƯỜNG XUỐNG (down) — chạy tay nếu rollback. Bảng mới, chưa ai đọc → DROP an toàn:
--
--   DROP TABLE v2_not; DROP TABLE v2_tuyen_chang; DROP TABLE v2_tuyen;
-- ══════════════════════════════════════════════════════════════════════════════
