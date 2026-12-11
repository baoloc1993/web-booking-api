-- Vòng 18 — CMS "Open Tour Manager" (v2), vòng E: Khách sạn · Nhà hàng · Khuyến mại
-- (context/PRD.md AC-75..AC-79, ARCHITECTURE.md §6 khối "v2" vòng 18).
--
-- HOÀN TOÀN ADDITIVE: 9 bảng MỚI, chỉ CREATE TABLE/INDEX — KHÔNG ALTER/DROP bất kỳ bảng nào đang có
-- (kể cả v2_tour_addon của vòng 17: add-on lưu trú đi qua bảng nối riêng v2_tour_addon_luu_tru).
-- Bảng sinh ra RỖNG. Không endpoint công khai nào đọc chúng.
--
-- FK trỏ tới thứ cần được BẢO VỆ (khách sạn/phòng/nhà hàng/món được Tour chọn; dịch vụ/tour/tuyến được Khuyến mại
-- trỏ) khai trần, KHÔNG ON DELETE CASCADE: đó là chốt chặn cuối của ca "A xoá X trong lúc B vừa lưu thứ trỏ tới X"
-- → service bắt lỗi trả 409. FK từ bảng con lên cha trực tiếp (phòng→khách sạn, món→nhà hàng, đối tượng/dịch vụ→
-- khuyến mại, bảng nối→tour) thì CASCADE.
-- UNIQUE của bảng con DEFERRABLE INITIALLY DEFERRED: lưu = đối chiếu dòng con trong một transaction, Hibernate chạy
-- INSERT trước DELETE nên UNIQUE tức thời sẽ nổ ở bước giữa (bài học vòng 17). Việc "không phân biệt hoa thường" của
-- tên phòng/món do service kiểm; UNIQUE ở DB là chốt chặn cho trùng đúng từng ký tự.

CREATE TABLE v2_khach_san (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ten TEXT NOT NULL,
    thanh_pho TEXT NOT NULL,
    dia_chi TEXT,
    hang_sao INTEGER NOT NULL DEFAULT 3 CHECK (hang_sao BETWEEN 1 AND 5),
    phu_phi_tre_em BIGINT NOT NULL DEFAULT 0 CHECK (phu_phi_tre_em BETWEEN 0 AND 1000000000000),
    phu_thu_phong_don BIGINT NOT NULL DEFAULT 0 CHECK (phu_thu_phong_don BETWEEN 0 AND 1000000000000),
    nguon_ota TEXT NOT NULL DEFAULT 'khong_ket_noi' CHECK (nguon_ota IN ('khong_ket_noi', 'agoda', 'booking', 'truc_tiep')),
    ma_ota TEXT,
    anh_bia_url TEXT,
    mo_ta TEXT,
    trang_thai TEXT NOT NULL DEFAULT 'hoat_dong' CHECK (trang_thai IN ('hoat_dong', 'ngung')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX v2_khach_san_ten_uq ON v2_khach_san (lower(ten));

CREATE TABLE v2_khach_san_phong (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    khach_san_id UUID NOT NULL REFERENCES v2_khach_san(id) ON DELETE CASCADE,
    ten TEXT NOT NULL,
    suc_chua INTEGER NOT NULL DEFAULT 2 CHECK (suc_chua BETWEEN 1 AND 20),
    gia_dem BIGINT NOT NULL CHECK (gia_dem BETWEEN 0 AND 1000000000000),
    thu_tu INTEGER NOT NULL CHECK (thu_tu >= 1),
    CONSTRAINT v2_khach_san_phong_uq UNIQUE (khach_san_id, ten) DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE v2_khach_san_anh (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    khach_san_id UUID NOT NULL REFERENCES v2_khach_san(id) ON DELETE CASCADE,
    url TEXT NOT NULL,
    thu_tu INTEGER NOT NULL CHECK (thu_tu >= 0)
);
CREATE INDEX v2_khach_san_anh_ks_idx ON v2_khach_san_anh (khach_san_id);

CREATE TABLE v2_nha_hang (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ten TEXT NOT NULL,
    thanh_pho TEXT NOT NULL,
    loai_hinh TEXT NOT NULL DEFAULT 'nha_hang' CHECK (loai_hinh IN ('nha_hang', 'quan_ca_phe')),
    anh_bia_url TEXT,
    mo_ta TEXT,
    trang_thai TEXT NOT NULL DEFAULT 'hoat_dong' CHECK (trang_thai IN ('hoat_dong', 'ngung')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX v2_nha_hang_ten_uq ON v2_nha_hang (lower(ten));

CREATE TABLE v2_nha_hang_mon (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nha_hang_id UUID NOT NULL REFERENCES v2_nha_hang(id) ON DELETE CASCADE,
    ten TEXT NOT NULL,
    gia BIGINT NOT NULL CHECK (gia BETWEEN 0 AND 1000000000000),
    thu_tu INTEGER NOT NULL CHECK (thu_tu >= 1),
    CONSTRAINT v2_nha_hang_mon_uq UNIQUE (nha_hang_id, ten) DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE v2_khuyen_mai (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ten TEXT NOT NULL,
    ma TEXT,
    loai TEXT NOT NULL CHECK (loai IN ('phan_tram', 'so_tien_co_dinh', 'tang_dich_vu')),
    gia_tri BIGINT CHECK (gia_tri BETWEEN 1 AND 1000000000000),
    doi_tuong TEXT NOT NULL DEFAULT 'toan_he_thong' CHECK (doi_tuong IN ('toan_he_thong', 'tour_cu_the', 'tuyen_cu_the')),
    gioi_han_luot INTEGER CHECK (gioi_han_luot >= 1),
    dieu_kien TEXT,
    tu_ngay DATE NOT NULL,
    den_ngay DATE NOT NULL,
    trang_thai TEXT NOT NULL DEFAULT 'hoat_dong' CHECK (trang_thai IN ('hoat_dong', 'ngung')),
    tao_luc TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT v2_khuyen_mai_ngay_ck CHECK (den_ngay >= tu_ngay)
);
-- Chỉ mục MỘT PHẦN: bỏ qua mã trống → nhiều chương trình "Tự động" cùng tồn tại được
CREATE UNIQUE INDEX v2_khuyen_mai_ma_uq ON v2_khuyen_mai (lower(ma)) WHERE ma IS NOT NULL;

CREATE TABLE v2_khuyen_mai_doi_tuong (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    khuyen_mai_id UUID NOT NULL REFERENCES v2_khuyen_mai(id) ON DELETE CASCADE,
    tour_id UUID REFERENCES v2_tour(id),
    tuyen_id UUID REFERENCES v2_tuyen(id),
    CONSTRAINT v2_km_doi_tuong_mot_ck CHECK ((tour_id IS NULL) <> (tuyen_id IS NULL)),
    CONSTRAINT v2_km_doi_tuong_tour_uq UNIQUE (khuyen_mai_id, tour_id) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT v2_km_doi_tuong_tuyen_uq UNIQUE (khuyen_mai_id, tuyen_id) DEFERRABLE INITIALLY DEFERRED
);
CREATE INDEX v2_km_doi_tuong_tour_idx ON v2_khuyen_mai_doi_tuong (tour_id);
CREATE INDEX v2_km_doi_tuong_tuyen_idx ON v2_khuyen_mai_doi_tuong (tuyen_id);

CREATE TABLE v2_khuyen_mai_dich_vu (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    khuyen_mai_id UUID NOT NULL REFERENCES v2_khuyen_mai(id) ON DELETE CASCADE,
    dich_vu_id UUID NOT NULL REFERENCES v2_dich_vu(id),
    CONSTRAINT v2_km_dich_vu_uq UNIQUE (khuyen_mai_id, dich_vu_id) DEFERRABLE INITIALLY DEFERRED
);
CREATE INDEX v2_km_dich_vu_dv_idx ON v2_khuyen_mai_dich_vu (dich_vu_id);

CREATE TABLE v2_tour_addon_luu_tru (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id UUID NOT NULL REFERENCES v2_tour(id) ON DELETE CASCADE,
    khach_san_id UUID REFERENCES v2_khach_san(id),
    khach_san_phong_id UUID REFERENCES v2_khach_san_phong(id),
    nha_hang_id UUID REFERENCES v2_nha_hang(id),
    nha_hang_mon_id UUID REFERENCES v2_nha_hang_mon(id),
    -- đúng MỘT cặp (khách sạn+phòng) HOẶC (nhà hàng+món)
    CONSTRAINT v2_tour_addon_lt_cap_ck CHECK (
        (khach_san_id IS NOT NULL AND khach_san_phong_id IS NOT NULL AND nha_hang_id IS NULL AND nha_hang_mon_id IS NULL)
        OR (nha_hang_id IS NOT NULL AND nha_hang_mon_id IS NOT NULL AND khach_san_id IS NULL AND khach_san_phong_id IS NULL)),
    CONSTRAINT v2_tour_addon_lt_phong_uq UNIQUE (tour_id, khach_san_phong_id) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT v2_tour_addon_lt_mon_uq UNIQUE (tour_id, nha_hang_mon_id) DEFERRABLE INITIALLY DEFERRED
);
CREATE INDEX v2_tour_addon_lt_ks_idx ON v2_tour_addon_luu_tru (khach_san_id);
CREATE INDEX v2_tour_addon_lt_phong_idx ON v2_tour_addon_luu_tru (khach_san_phong_id);
CREATE INDEX v2_tour_addon_lt_nh_idx ON v2_tour_addon_luu_tru (nha_hang_id);
CREATE INDEX v2_tour_addon_lt_mon_idx ON v2_tour_addon_luu_tru (nha_hang_mon_id);

-- ══════════════════════════════════════════════════════════════════════════════
-- ⬇ ĐƯỜNG XUỐNG (down) — chạy tay nếu rollback. Bảng mới, chưa ai đọc → DROP an toàn:
--
--   DROP TABLE v2_tour_addon_luu_tru; DROP TABLE v2_khuyen_mai_dich_vu; DROP TABLE v2_khuyen_mai_doi_tuong;
--   DROP TABLE v2_khuyen_mai; DROP TABLE v2_nha_hang_mon; DROP TABLE v2_nha_hang;
--   DROP TABLE v2_khach_san_anh; DROP TABLE v2_khach_san_phong; DROP TABLE v2_khach_san;
-- ══════════════════════════════════════════════════════════════════════════════
