-- "Điểm dừng" (thanh sidebar S2 + cặp cờ đầu/cuối "TUYẾN ĐƯỜNG") chưa từng được seed —
-- bảng diem_dung (V7) rỗng ở mọi tour từ lúc tạo, trang công khai luôn hiện "Chưa có
-- điểm dừng". Suy trực tiếp từ hanh_trinh thật đã có của từng tour (không bịa địa danh
-- mới) — tách theo đúng thứ tự " - ", ma_quoc_gia = 'JP' cho toàn bộ vì cả 9 tuyến đều
-- là hành trình nội địa Nhật Bản, không có chặng nước ngoài nào (context/DECISIONS.md).
-- Join theo ten_tuyen (ổn định, không đổi giữa các môi trường) thay vì hardcode UUID —
-- UUID tour sinh ra khác nhau giữa local/production.

DELETE FROM diem_dung;

INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 1, 'Nagoya', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Đỏ';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 2, 'Hakone', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Đỏ';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 3, 'Yamanashi', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Đỏ';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 4, 'Matsumoto', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Đỏ';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 5, 'Toyama', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Đỏ';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 6, 'Gifu', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Đỏ';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 7, 'Nagoya', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Đỏ';

INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 1, 'Tokyo', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Xanh Biển';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 2, 'Kamakura', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Xanh Biển';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 3, 'Yokohama', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Xanh Biển';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 4, 'Hakone', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Xanh Biển';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 5, 'Tokyo', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Xanh Biển';

INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 1, 'Osaka', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Xanh Lá';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 2, 'Kyoto', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Xanh Lá';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 3, 'Nara', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Xanh Lá';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 4, 'Kobe', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Xanh Lá';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 5, 'Osaka', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Xanh Lá';

INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 1, 'Sapporo', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Vàng';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 2, 'Otaru', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Vàng';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 3, 'Furano', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Vàng';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 4, 'Biei', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Vàng';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 5, 'Sapporo', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Vàng';

INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 1, 'Fukuoka', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Tím';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 2, 'Beppu', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Tím';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 3, 'Yufuin', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Tím';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 4, 'Kumamoto', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Tím';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 5, 'Fukuoka', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Tím';

INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 1, 'Nagano', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Bạc';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 2, 'Karuizawa', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Bạc';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 3, 'Kanazawa', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Bạc';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 4, 'Nagano', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Bạc';

INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 1, 'Naha', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Hồng';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 2, 'Churaumi', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Hồng';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 3, 'Naha', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Hồng';

INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 1, 'Hiroshima', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Cam';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 2, 'Miyajima', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Cam';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 3, 'Okayama', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Cam';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 4, 'Hiroshima', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Cam';

INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 1, 'Nikko', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Nâu';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 2, 'Utsunomiya', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Nâu';
INSERT INTO diem_dung (tour_id, thu_tu, ten, ma_quoc_gia) SELECT id, 3, 'Nikko', 'JP' FROM tour WHERE ten_tuyen = 'Tuyến Nâu';
