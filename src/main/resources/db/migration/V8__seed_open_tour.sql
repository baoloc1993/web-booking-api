-- Seed tối thiểu cho hero_slide/diem_den (V7) để GET /api/open-tour/* không trả rỗng
-- trước khi có màn hình admin quản lý riêng (theo dõi ở DECISIONS.md 2026-08-24).
-- anh_url để trống, chờ admin/asset thật — FE đã xử lý ảnh rỗng an toàn (imageUrl()).

INSERT INTO hero_slide (thu_tu, ten, mo_ta, lich_khoi_hanh, gia_cap_doi, gia_ca_nhan, gia_tre_em, ghi_chu, anh_url) VALUES
    (1, 'DemoTravel', 'Hành trình các tuyến cố định, khởi hành hằng tuần', 'Xem lịch khởi hành theo từng tuyến', 'Liên hệ', 'Liên hệ', 'Liên hệ', 'Liên hệ 1900 0000 để được tư vấn lộ trình riêng', '');

INSERT INTO diem_den (thu_tu, thanh_pho, so_tour, vung, anh_url) VALUES
    (1, 'PARIS', 'HIỆN CÓ 6 TOUR', 'Châu Âu', ''),
    (2, 'ROMA', 'HIỆN CÓ 5 TOUR', 'Châu Âu', ''),
    (3, 'AMSTERDAM', 'HIỆN CÓ 3 TOUR', 'Châu Âu', '');
