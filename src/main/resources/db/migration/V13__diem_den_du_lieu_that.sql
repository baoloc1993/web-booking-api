-- Thay dữ liệu tạm (PARIS/ROMA/AMSTERDAM, seed V8, không khớp sản phẩm — DemoTravel chỉ
-- bán tour Nhật Bản) bằng 9 thành phố khởi hành thật của 9 tuyến màu đang bán, tái dùng
-- đúng ảnh Wikimedia Commons đã dùng cho card tuyến (context/DECISIONS.md 2026-08-17),
-- viết nội dung giới thiệu thật cho từng nơi. Quyết định đường hướng: context/DECISIONS.md
-- (vòng 5, "9 thành phố Nhật Bản").

DELETE FROM diem_den;

INSERT INTO diem_den (thu_tu, thanh_pho, so_tour, vung, anh_url, slug, noi_dung) VALUES
(1, 'NAGOYA', 'HIỆN CÓ 1 TOUR', 'Châu Á', '/images/tours/do.jpg', 'nagoya',
 'Nagoya là thành phố lớn thứ tư Nhật Bản, cửa ngõ của vùng Chubu — nơi khởi hành của Tuyến Đỏ, hành trình 4 ngày 3 đêm đi Nagoya - Hakone - Yamanashi - Matsumoto - Toyama - Gifu.
Điểm nhấn là lâu đài Nagoya, làng cổ Shirakawa-go mái tranh dốc đứng, và núi Phú Sĩ nhìn từ hồ Kawaguchiko trên đường tới Hakone.'),
(2, 'TOKYO', 'HIỆN CÓ 1 TOUR', 'Châu Á', '/images/tours/xanhbien.jpg', 'tokyo',
 'Tokyo là thủ đô Nhật Bản, nơi khởi hành của Tuyến Xanh Biển, hành trình 3 ngày 2 đêm đi Tokyo - Kamakura - Yokohama - Hakone.
Khách sẽ ghé tượng Phật lớn Kamakura, khu cảng Yokohama, và ngâm mình ở suối nước nóng Hakone dưới bóng núi Phú Sĩ.'),
(3, 'OSAKA', 'HIỆN CÓ 1 TOUR', 'Châu Á', '/images/tours/xanhla.jpg', 'osaka',
 'Osaka là trung tâm ẩm thực và thương mại vùng Kansai, nơi khởi hành của Tuyến Xanh Lá, hành trình 4 ngày 3 đêm đi Osaka - Kyoto - Nara - Kobe.
Lịch trình đưa khách qua đền Fushimi Inari nghìn cổng torii ở Kyoto và công viên Nara với đàn hươu hoang dã nổi tiếng.'),
(4, 'SAPPORO', 'HIỆN CÓ 1 TOUR', 'Châu Á', '/images/tours/vang.jpg', 'sapporo',
 'Sapporo là thành phố lớn nhất đảo Hokkaido, nơi khởi hành của Tuyến Vàng, hành trình 5 ngày 4 đêm đi Sapporo - Otaru - Furano - Biei.
Nổi bật là kênh đào cổ Otaru và cánh đồng hoa oải hương Farm Tomita ở Furano vào mùa hè.'),
(5, 'FUKUOKA', 'HIỆN CÓ 1 TOUR', 'Châu Á', '/images/tours/tim.jpg', 'fukuoka',
 'Fukuoka là cửa ngõ đảo Kyushu, nơi khởi hành của Tuyến Tím, hành trình 4 ngày 3 đêm đi Fukuoka - Beppu - Yufuin - Kumamoto.
Điểm đến chính là thung lũng địa nhiệt Beppu Jigoku với các "hồ địa ngục" màu sắc kỳ lạ và thị trấn suối nước nóng Yufuin.'),
(6, 'NAGANO', 'HIỆN CÓ 1 TOUR', 'Châu Á', '/images/tours/bac.jpg', 'nagano',
 'Nagano là thành phố núi từng đăng cai Olympic mùa đông, nơi khởi hành của Tuyến Bạc, hành trình 3 ngày 2 đêm đi Nagano - Karuizawa - Kanazawa.
Hành trình ghé qua thị trấn nghỉ dưỡng Karuizawa và lâu đài Matsumoto cổ kính còn nguyên vẹn từ thế kỷ 16.'),
(7, 'NAHA', 'HIỆN CÓ 1 TOUR', 'Châu Á', '/images/tours/hong.jpg', 'naha',
 'Naha là thủ phủ quần đảo Okinawa cận nhiệt đới, nơi khởi hành của Tuyến Hồng, hành trình 3 ngày 2 đêm đi Naha - Churaumi.
Điểm nhấn là thuỷ cung Churaumi với bể cá mập voi khổng lồ và những bãi biển cát trắng đặc trưng của Okinawa.'),
(8, 'HIROSHIMA', 'HIỆN CÓ 1 TOUR', 'Châu Á', '/images/tours/cam.jpg', 'hiroshima',
 'Hiroshima là thành phố lịch sử bên bờ biển Seto, nơi khởi hành của Tuyến Cam, hành trình 3 ngày 2 đêm đi Hiroshima - Miyajima - Okayama.
Khách sẽ ghé đảo Miyajima với cổng torii nổi trên biển và Công viên Tưởng niệm Hoà bình Hiroshima.'),
(9, 'NIKKO', 'HIỆN CÓ 1 TOUR', 'Châu Á', '/images/tours/nau.jpg', 'nikko',
 'Nikko là thị trấn núi rừng phía bắc Tokyo, nơi khởi hành của Tuyến Nâu, hành trình ngắn 2 ngày 1 đêm đi Nikko - Utsunomiya.
Điểm nhấn là đền Toshogu với cổng Yomeimon chạm khắc lộng lẫy, di sản văn hoá thế giới UNESCO.');
