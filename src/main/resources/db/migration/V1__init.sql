CREATE TABLE tour (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ten_tuyen           TEXT NOT NULL,
    hanh_trinh          TEXT NOT NULL,
    so_ngay             INTEGER NOT NULL CHECK (so_ngay >= 1),
    so_dem              INTEGER NOT NULL,
    diem_khoi_hanh      TEXT NOT NULL,
    tan_suat_khoi_hanh  TEXT NOT NULL,
    ngon_ngu_hdv        TEXT NOT NULL
);

CREATE TABLE ngay_lich_trinh (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id         UUID NOT NULL REFERENCES tour(id) ON DELETE CASCADE,
    thu_tu_ngay     INTEGER NOT NULL,
    tieu_de         TEXT NOT NULL,
    UNIQUE (tour_id, thu_tu_ngay)
);

CREATE TABLE moc_gio (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ngay_lich_trinh_id  UUID NOT NULL REFERENCES ngay_lich_trinh(id) ON DELETE CASCADE,
    thu_tu_moc          INTEGER NOT NULL,
    gio                 TEXT NOT NULL,
    hoat_dong           TEXT NOT NULL,
    ghi_chu             TEXT
);

CREATE TABLE diem_tham_quan (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id     UUID NOT NULL REFERENCES tour(id) ON DELETE CASCADE,
    ten         TEXT NOT NULL,
    mo_ta       TEXT,
    gia         TEXT
);

CREATE TABLE bang_gia (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tour_id             UUID NOT NULL UNIQUE REFERENCES tour(id) ON DELETE CASCADE,
    gia_bao_gom         TEXT NOT NULL,
    gia_khong_bao_gom   TEXT NOT NULL,
    ghi_chu             TEXT
);

CREATE INDEX idx_ngay_lich_trinh_tour ON ngay_lich_trinh(tour_id);
CREATE INDEX idx_moc_gio_ngay ON moc_gio(ngay_lich_trinh_id);
CREATE INDEX idx_diem_tham_quan_tour ON diem_tham_quan(tour_id);
