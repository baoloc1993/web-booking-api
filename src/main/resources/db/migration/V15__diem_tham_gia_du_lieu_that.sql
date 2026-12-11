-- "Điểm tham gia" (dropdown "TẠO TOUR" trang công khai, AC-7) chưa từng được seed từ
-- lúc thêm cột (V11, "bug fix") — cột diem_tham_gia luôn NULL ở cả 9 tour, khiến
-- toDiemThamGiaOptions() (OpenTourDetailPage.tsx) rơi vào nhánh fallback chỉ 1 điểm
-- (điểm khởi hành), nên danh sách "điểm khác" trong dropdown luôn rỗng — bấm mở ra
-- không thấy gì (phát hiện dogfood, click thật vào dropdown). Điền danh sách điểm dừng
-- thật của từng tour (suy từ hanh_trinh, bỏ điểm cuối trùng điểm khởi hành vì đó là
-- điểm quay về, không phải điểm đón khách mới) — không bịa địa danh mới.

UPDATE tour SET diem_tham_gia = 'Nagoya, Hakone, Yamanashi, Matsumoto, Toyama, Gifu' WHERE ten_tuyen = 'Tuyến Đỏ';
UPDATE tour SET diem_tham_gia = 'Tokyo, Kamakura, Yokohama, Hakone' WHERE ten_tuyen = 'Tuyến Xanh Biển';
UPDATE tour SET diem_tham_gia = 'Osaka, Kyoto, Nara, Kobe' WHERE ten_tuyen = 'Tuyến Xanh Lá';
UPDATE tour SET diem_tham_gia = 'Sapporo, Otaru, Furano, Biei' WHERE ten_tuyen = 'Tuyến Vàng';
UPDATE tour SET diem_tham_gia = 'Fukuoka, Beppu, Yufuin, Kumamoto' WHERE ten_tuyen = 'Tuyến Tím';
UPDATE tour SET diem_tham_gia = 'Nagano, Karuizawa, Kanazawa' WHERE ten_tuyen = 'Tuyến Bạc';
UPDATE tour SET diem_tham_gia = 'Naha, Churaumi' WHERE ten_tuyen = 'Tuyến Hồng';
UPDATE tour SET diem_tham_gia = 'Hiroshima, Miyajima, Okayama' WHERE ten_tuyen = 'Tuyến Cam';
UPDATE tour SET diem_tham_gia = 'Nikko, Utsunomiya' WHERE ten_tuyen = 'Tuyến Nâu';
