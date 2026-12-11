-- Ảnh minh hoạ cho tour + điểm tham quan — trước đó gắn cứng trong frontend theo
-- tên (routePhotos.ts/attractionPhotos.ts), nay chuyển vào DB làm nguồn sự thật
-- (context/DECISIONS.md 2026-08-17). Ảnh vẫn là minh hoạ (Wikimedia Commons,
-- CC BY/BY-SA) chờ Authority cung cấp ảnh thật của DemoTravel — không phải secret,
-- chỉ là đường dẫn tĩnh phục vụ qua demotravel-api (src/main/resources/static/images/).

ALTER TABLE tour ADD COLUMN anh_url TEXT;
ALTER TABLE diem_tham_quan ADD COLUMN anh_url TEXT;

UPDATE tour SET anh_url = '/images/tours/do.jpg' WHERE ten_tuyen = 'Tuyến Đỏ';
UPDATE tour SET anh_url = '/images/tours/xanhbien.jpg' WHERE ten_tuyen = 'Tuyến Xanh Biển';
UPDATE tour SET anh_url = '/images/tours/xanhla.jpg' WHERE ten_tuyen = 'Tuyến Xanh Lá';
UPDATE tour SET anh_url = '/images/tours/vang.jpg' WHERE ten_tuyen = 'Tuyến Vàng';
UPDATE tour SET anh_url = '/images/tours/tim.jpg' WHERE ten_tuyen = 'Tuyến Tím';
UPDATE tour SET anh_url = '/images/tours/bac.jpg' WHERE ten_tuyen = 'Tuyến Bạc';
UPDATE tour SET anh_url = '/images/tours/hong.jpg' WHERE ten_tuyen = 'Tuyến Hồng';
UPDATE tour SET anh_url = '/images/tours/cam.jpg' WHERE ten_tuyen = 'Tuyến Cam';
UPDATE tour SET anh_url = '/images/tours/nau.jpg' WHERE ten_tuyen = 'Tuyến Nâu';

UPDATE diem_tham_quan SET anh_url = '/images/attractions/owakudani.jpg' WHERE ten = 'Thung lũng Owakudani';
UPDATE diem_tham_quan SET anh_url = '/images/attractions/shirakawago.jpg' WHERE ten = 'Làng cổ Shirakawago';
UPDATE diem_tham_quan SET anh_url = '/images/attractions/matsumoto-castle.jpg' WHERE ten = 'Thành Matsumoto';
UPDATE diem_tham_quan SET anh_url = '/images/attractions/iwatake.jpg' WHERE ten = 'Cáp treo Iwatake';
UPDATE diem_tham_quan SET anh_url = '/images/attractions/kamakura-buddha.jpg' WHERE ten = 'Tượng Phật lớn Kamakura';
UPDATE diem_tham_quan SET anh_url = '/images/attractions/lake-ashi.jpg' WHERE ten = 'Hồ Ashi';
UPDATE diem_tham_quan SET anh_url = '/images/attractions/fushimi-inari.jpg' WHERE ten = 'Đền Fushimi Inari';
UPDATE diem_tham_quan SET anh_url = '/images/attractions/nara-park.jpg' WHERE ten = 'Công viên Nara';
UPDATE diem_tham_quan SET anh_url = '/images/attractions/arashiyama.jpg' WHERE ten = 'Rừng tre Arashiyama';
UPDATE diem_tham_quan SET anh_url = '/images/attractions/farm-tomita.jpg' WHERE ten = 'Farm Tomita';
UPDATE diem_tham_quan SET anh_url = '/images/attractions/beppu-jigoku.jpg' WHERE ten = 'Beppu Jigoku';
UPDATE diem_tham_quan SET anh_url = '/images/attractions/karuizawa.jpg' WHERE ten = 'Phố cổ Karuizawa';
UPDATE diem_tham_quan SET anh_url = '/images/attractions/churaumi.jpg' WHERE ten = 'Thuỷ cung Churaumi';
UPDATE diem_tham_quan SET anh_url = '/images/tours/cam.jpg' WHERE ten = 'Cổng torii Miyajima';
UPDATE diem_tham_quan SET anh_url = '/images/tours/nau.jpg' WHERE ten = 'Đền Toshogu';
