-- Vòng 6 — thanh toán khi đặt tour + quản lý đơn hàng (context/PRD.md AC-24..AC-29,
-- context/ARCHITECTURE.md §6). Bảng mới hoàn toàn, không đụng dữ liệu/cột nào đang
-- dùng — additive thuần tuý.

-- Sequence riêng cho mã đơn hàng (DH473301 = seed đúng số trong mockup Authority gửi,
-- xem intake/loops/l6/tu-chat-2026-08-27.md) — sinh từ số nguyên tăng dần, không phải
-- token ngẫu nhiên, nên không thể trùng và không cần retry (STATE.md §Challenge log
-- 2026-08-27).
CREATE SEQUENCE don_hang_seq START WITH 473301;

CREATE TABLE don_hang (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ma_don TEXT NOT NULL UNIQUE,
    yeu_cau_dat_tour_tuy_chinh_id UUID NOT NULL UNIQUE
        REFERENCES yeu_cau_dat_tour_tuy_chinh(id),
    phuong_thuc TEXT NOT NULL CHECK (phuong_thuc IN ('CHUYEN_KHOAN', 'VAN_PHONG', 'THE_QUOC_TE', 'QR_MB')),
    loai_the TEXT CHECK (loai_the IN ('VISA_MC_JCB_UNIONPAY', 'AMEX')),
    noi_phat_hanh TEXT CHECK (noi_phat_hanh IN ('VIET_NAM', 'QUOC_TE')),
    phi NUMERIC NOT NULL DEFAULT 0,
    tong_tien NUMERIC NOT NULL,
    ho_ten TEXT NOT NULL,
    so_dien_thoai TEXT NOT NULL,
    email TEXT NOT NULL,
    trang_thai TEXT NOT NULL DEFAULT 'CHO_XAC_NHAN'
        CHECK (trang_thai IN ('CHO_XAC_NHAN', 'DA_THANH_TOAN', 'DA_HUY')),
    tao_luc TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_don_hang_tao_luc ON don_hang (tao_luc DESC);
