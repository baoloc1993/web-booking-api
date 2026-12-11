-- Vòng 15 — CMS "Open Tour Manager" (v2), vòng B: Bảng giá + Chặng (context/PRD.md AC-60..AC-64,
-- ARCHITECTURE.md §6 khối "v2" — BangGia (v2), Chang).
--
-- HOÀN TOÀN ADDITIVE: 2 bảng MỚI tiền tố v2_, KHÔNG ALTER/DROP bất kỳ bảng nào đang có (5 bảng v2_
-- của vòng 14 và mọi bảng v1 giữ nguyên). Bảng sinh ra RỖNG.
-- Mọi FK khai trần (KHÔNG ON DELETE CASCADE): FK là chốt chặn cuối của ca "A xoá trong lúc B vừa tạo
-- bản ghi trỏ tới" — service bắt DataIntegrityViolationException và trả 409.

CREATE TABLE v2_bang_gia (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ten TEXT NOT NULL,
    dich_vu_id UUID NOT NULL REFERENCES v2_dich_vu(id),
    loai_xe_id UUID NOT NULL REFERENCES v2_loai_xe(id),
    gia_nl BIGINT NOT NULL CHECK (gia_nl >= 1),
    gia_te BIGINT NOT NULL CHECK (gia_te >= 0),
    gia_eb BIGINT NOT NULL CHECK (gia_eb >= 0),
    mua_ap_dung TEXT NOT NULL CHECK (mua_ap_dung IN ('ca_nam', 'cao_diem', 'thap_diem')),
    tu_ngay DATE NOT NULL,
    den_ngay DATE NOT NULL,
    trang_thai TEXT NOT NULL DEFAULT 'hoat_dong' CHECK (trang_thai IN ('hoat_dong', 'ngung')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT v2_bang_gia_ngay CHECK (den_ngay >= tu_ngay)
);

-- tên không trùng, không phân biệt hoa thường (service đã trim trước khi lưu)
CREATE UNIQUE INDEX v2_bang_gia_ten_uq ON v2_bang_gia (lower(ten));
CREATE INDEX v2_bang_gia_dich_vu_idx ON v2_bang_gia (dich_vu_id);
CREATE INDEX v2_bang_gia_loai_xe_idx ON v2_bang_gia (loai_xe_id);

CREATE TABLE v2_chang (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ten TEXT NOT NULL,
    ten_sua_tay BOOLEAN NOT NULL DEFAULT FALSE,
    diem_di_id UUID NOT NULL REFERENCES v2_diem(id),
    diem_den_id UUID NOT NULL REFERENCES v2_diem(id),
    dich_vu_id UUID NOT NULL REFERENCES v2_dich_vu(id),
    loai_xe_id UUID NOT NULL REFERENCES v2_loai_xe(id),
    so_ghe INTEGER NOT NULL CHECK (so_ghe >= 1),
    bang_gia_id UUID NOT NULL REFERENCES v2_bang_gia(id),
    trang_thai TEXT NOT NULL DEFAULT 'hoat_dong' CHECK (trang_thai IN ('hoat_dong', 'ngung')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT v2_chang_khac_diem CHECK (diem_di_id <> diem_den_id),
    CONSTRAINT v2_chang_bo_5 UNIQUE (diem_di_id, diem_den_id, dich_vu_id, loai_xe_id, bang_gia_id)
);

-- chỉ mục trên từng FK để đếm nhanh cho chặn xoá (UNIQUE ở trên đã phủ diem_di_id đứng đầu)
CREATE INDEX v2_chang_diem_den_idx ON v2_chang (diem_den_id);
CREATE INDEX v2_chang_dich_vu_idx ON v2_chang (dich_vu_id);
CREATE INDEX v2_chang_loai_xe_idx ON v2_chang (loai_xe_id);
CREATE INDEX v2_chang_bang_gia_idx ON v2_chang (bang_gia_id);

-- ══════════════════════════════════════════════════════════════════════════════
-- ⬇ ĐƯỜNG XUỐNG (down) — chạy tay nếu rollback. Bảng mới, chưa ai đọc → DROP an toàn:
--
--   DROP TABLE v2_chang; DROP TABLE v2_bang_gia;
-- ══════════════════════════════════════════════════════════════════════════════
