-- Dữ liệu mẫu vòng 1 — Tuyến Đỏ theo dữ liệu thật Authority cung cấp (context/INTERVIEW.md
-- mục 8); các tuyến còn lại là dữ liệu minh hoạ chờ Authority bổ sung nội dung thật.

DO $$
DECLARE
    v_tour_id UUID;
    v_day_id UUID;
BEGIN
    -- ===== Tuyến Đỏ =====
    INSERT INTO tour (ten_tuyen, hanh_trinh, so_ngay, so_dem, diem_khoi_hanh, tan_suat_khoi_hanh, ngon_ngu_hdv)
    VALUES ('Tuyến Đỏ', 'Nagoya - Hakone - Yamanashi - Matsumoto - Toyama - Gifu - Nagoya', 4, 3, 'Nagoya', 'Chủ nhật hàng tuần', 'Tiếng Việt')
    RETURNING id INTO v_tour_id;

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 1, 'CN — NAGOYA - SHIZUOKA - HAKONE - YAMANASHI') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '8g00', 'Khởi hành từ trung tâm Nagoya', NULL),
        (v_day_id, 2, '10g30', 'Nihondaira Yume Terrace', NULL),
        (v_day_id, 3, '12g00', 'Ăn trưa tự túc tại trạm dừng chân / nhà hàng địa phương', NULL),
        (v_day_id, 4, '15g00', 'Thung lũng Owakudani', 'Option cáp treo một chiều: 2.000 yên (tự túc)'),
        (v_day_id, 5, '18g00', 'Check-in khách sạn Yamanashi', 'Tự túc ăn tối. Có thể đăng ký đổi sang tuyến Xanh tại đây');

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 2, 'Thứ 2 — YAMANASHI - MATSUMOTO') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '8g30', 'Khởi hành từ khách sạn Yamanashi', NULL),
        (v_day_id, 2, '9g00', 'Tham quan lầu 5 núi Phú Sĩ', 'Nếu thời tiết thuận lợi'),
        (v_day_id, 3, '11g00', 'Làng cổ Oshino Hakkai', NULL),
        (v_day_id, 4, '12g30', 'Ăn trưa tự túc', NULL),
        (v_day_id, 5, '14g00', 'Hồ Yamanaka hoặc hồ Kawaguchi', NULL),
        (v_day_id, 6, '15g30', 'Trải nghiệm trà đạo tại Shikido', NULL),
        (v_day_id, 7, '16g30', 'Di chuyển về Matsumoto', NULL),
        (v_day_id, 8, '18g00', 'Check-in khách sạn Matsumoto', 'Tự túc ăn tối');

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 3, 'Thứ 3 — MATSUMOTO - HAKUBA - TOYAMA') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '8g30', 'Khởi hành từ khách sạn Matsumoto', NULL),
        (v_day_id, 2, '9g00', 'Thành Matsumoto', 'Option vé vào: 1.300 yên'),
        (v_day_id, 3, '10g30', 'Khu phố Nawate', NULL),
        (v_day_id, 4, '12g00', 'Ăn trưa tự túc', NULL),
        (v_day_id, 5, '13g00', 'Di chuyển đến Hakuba', NULL),
        (v_day_id, 6, '15g00', 'Tham quan làng Hakuba', 'Option cáp treo Iwatake: 2.900 yên (tự túc)'),
        (v_day_id, 7, '16g30', 'Di chuyển đến Toyama', NULL),
        (v_day_id, 8, '18g30', 'Check-in khách sạn Toyama', 'Tự túc ăn tối');

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 4, 'Thứ 4 — TOYAMA - GIFU - NAGOYA') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '8g30', 'Khởi hành từ khách sạn Toyama', NULL),
        (v_day_id, 2, '10g00', 'Tham quan làng cổ Shirakawago', NULL),
        (v_day_id, 3, '12g00', 'Ăn trưa tự túc', NULL),
        (v_day_id, 4, '14g00', 'Thị trấn Takayama', NULL),
        (v_day_id, 5, '15g00', 'Di chuyển về lại Nagoya', NULL),
        (v_day_id, 6, '18g00', 'Check-in khách sạn Nagoya', 'Kết thúc chương trình. Tự túc ăn tối');

    INSERT INTO diem_tham_quan (tour_id, ten, mo_ta, gia) VALUES
        (v_tour_id, 'Thung lũng Owakudani', 'Thung lũng núi lửa nổi tiếng với trứng đen onsen', NULL),
        (v_tour_id, 'Làng cổ Shirakawago', 'Di sản UNESCO, nhà mái gassho-zukuri', NULL),
        (v_tour_id, 'Thành Matsumoto', 'Một trong những thành cổ nguyên bản còn lại của Nhật', '1.300 yên'),
        (v_tour_id, 'Cáp treo Iwatake', 'Ngắm toàn cảnh dãy núi Hakuba từ trên cao', '2.900 yên');

    INSERT INTO bang_gia (tour_id, gia_bao_gom, gia_khong_bao_gom, ghi_chu) VALUES (
        v_tour_id,
        E'Xe đưa đón theo lịch trình\nKhách sạn 3 đêm (phòng đôi)\nHướng dẫn viên tiếng Việt suốt tuyến\nVé tham quan các điểm chính trong lịch trình',
        E'Vé máy bay quốc tế\nCác bữa ăn tự túc\nCác option tham quan/hoạt động ghi chú trong lịch trình\nChi tiêu cá nhân',
        'Giá có thể thay đổi vào mùa cao điểm (hoa anh đào, lá đỏ). Trẻ em dưới 2 tuổi miễn phí, không có ghế riêng.'
    );

    -- ===== Tuyến Xanh Biển =====
    INSERT INTO tour (ten_tuyen, hanh_trinh, so_ngay, so_dem, diem_khoi_hanh, tan_suat_khoi_hanh, ngon_ngu_hdv)
    VALUES ('Tuyến Xanh Biển', 'Tokyo - Kamakura - Yokohama - Hakone - Tokyo', 3, 2, 'Tokyo', 'Thứ 6 hàng tuần', 'Tiếng Việt')
    RETURNING id INTO v_tour_id;

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 1, 'Ngày 1 — TOKYO - KAMAKURA') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '8g00', 'Khởi hành từ trung tâm Tokyo', NULL),
        (v_day_id, 2, '10g00', 'Tượng Phật lớn Kamakura (Daibutsu)', NULL),
        (v_day_id, 3, '12g00', 'Ăn trưa tự túc', NULL),
        (v_day_id, 4, '14g00', 'Đền Tsurugaoka Hachimangu', NULL),
        (v_day_id, 5, '18g00', 'Check-in khách sạn Yokohama', 'Tự túc ăn tối');

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 2, 'Ngày 2 — YOKOHAMA - HAKONE') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '8g30', 'Khởi hành từ khách sạn', NULL),
        (v_day_id, 2, '10g00', 'Cảng Minato Mirai', 'Option vòng quay Cosmo Clock 21: 900 yên'),
        (v_day_id, 3, '13g00', 'Di chuyển đến Hakone', NULL),
        (v_day_id, 4, '15g00', 'Hồ Ashi, du thuyền hải tặc', NULL),
        (v_day_id, 5, '18g00', 'Check-in khách sạn Hakone', 'Tự túc ăn tối');

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 3, 'Ngày 3 — HAKONE - TOKYO') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '9g00', 'Bảo tàng ngoài trời Hakone', NULL),
        (v_day_id, 2, '12g00', 'Ăn trưa tự túc', NULL),
        (v_day_id, 3, '14g00', 'Di chuyển về Tokyo, kết thúc chương trình', NULL);

    INSERT INTO diem_tham_quan (tour_id, ten, mo_ta, gia) VALUES
        (v_tour_id, 'Tượng Phật lớn Kamakura', 'Tượng đồng cao 13m, biểu tượng của Kamakura', NULL),
        (v_tour_id, 'Hồ Ashi', 'Ngắm núi Phú Sĩ từ du thuyền hải tặc', NULL);

    INSERT INTO bang_gia (tour_id, gia_bao_gom, gia_khong_bao_gom, ghi_chu) VALUES (
        v_tour_id,
        E'Xe đưa đón theo lịch trình\nKhách sạn 2 đêm (phòng đôi)\nHướng dẫn viên tiếng Việt',
        E'Vé máy bay quốc tế\nCác bữa ăn tự túc\nOption tham quan ghi chú trong lịch trình',
        'Lịch trình có thể thay đổi thứ tự tuỳ tình hình thời tiết.'
    );

    -- ===== Tuyến Xanh Lá =====
    INSERT INTO tour (ten_tuyen, hanh_trinh, so_ngay, so_dem, diem_khoi_hanh, tan_suat_khoi_hanh, ngon_ngu_hdv)
    VALUES ('Tuyến Xanh Lá', 'Osaka - Kyoto - Nara - Kobe - Osaka', 4, 3, 'Osaka', 'Thứ 3 hàng tuần', 'Tiếng Việt')
    RETURNING id INTO v_tour_id;

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 1, 'Ngày 1 — OSAKA - KYOTO') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '8g00', 'Khởi hành từ Osaka', NULL),
        (v_day_id, 2, '10g00', 'Đền Fushimi Inari', NULL),
        (v_day_id, 3, '14g00', 'Chùa Kinkaku-ji (Chùa Vàng)', NULL),
        (v_day_id, 4, '18g00', 'Check-in khách sạn Kyoto', 'Tự túc ăn tối');

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 2, 'Ngày 2 — KYOTO - NARA') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '9g00', 'Công viên Nara — cho hươu ăn', 'Option mua bánh senbei: 200 yên'),
        (v_day_id, 2, '12g00', 'Ăn trưa tự túc', NULL),
        (v_day_id, 3, '14g00', 'Chùa Todai-ji', NULL),
        (v_day_id, 4, '18g00', 'Quay lại khách sạn Kyoto', 'Tự túc ăn tối');

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 3, 'Ngày 3 — KYOTO - KOBE') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '9g00', 'Rừng tre Arashiyama', NULL),
        (v_day_id, 2, '13g00', 'Di chuyển đến Kobe', NULL),
        (v_day_id, 3, '15g00', 'Cảng Kobe', NULL),
        (v_day_id, 4, '18g00', 'Check-in khách sạn Kobe', 'Tự túc ăn tối');

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 4, 'Ngày 4 — KOBE - OSAKA') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '9g00', 'Lâu đài Osaka', NULL),
        (v_day_id, 2, '12g00', 'Kết thúc chương trình tại Osaka', NULL);

    INSERT INTO diem_tham_quan (tour_id, ten, mo_ta, gia) VALUES
        (v_tour_id, 'Đền Fushimi Inari', 'Hàng ngàn cổng torii đỏ nổi tiếng', NULL),
        (v_tour_id, 'Công viên Nara', 'Hươu tự do đi lại giữa công viên', NULL),
        (v_tour_id, 'Rừng tre Arashiyama', 'Con đường tre xanh mát nổi tiếng Kyoto', NULL);

    INSERT INTO bang_gia (tour_id, gia_bao_gom, gia_khong_bao_gom, ghi_chu) VALUES (
        v_tour_id,
        E'Xe đưa đón theo lịch trình\nKhách sạn 3 đêm (phòng đôi)\nHướng dẫn viên tiếng Việt',
        E'Vé máy bay quốc tế\nCác bữa ăn tự túc\nOption tham quan ghi chú trong lịch trình',
        'Mùa hoa anh đào/lá đỏ giá có thể tăng.'
    );

    -- ===== Tuyến Vàng =====
    INSERT INTO tour (ten_tuyen, hanh_trinh, so_ngay, so_dem, diem_khoi_hanh, tan_suat_khoi_hanh, ngon_ngu_hdv)
    VALUES ('Tuyến Vàng', 'Sapporo - Otaru - Furano - Biei - Sapporo', 5, 4, 'Sapporo', 'Thứ 5 hàng tuần', 'Tiếng Việt')
    RETURNING id INTO v_tour_id;

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 1, 'Ngày 1 — SAPPORO - OTARU') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '8g00', 'Khởi hành từ Sapporo', NULL),
        (v_day_id, 2, '10g00', 'Kênh đào Otaru', NULL),
        (v_day_id, 3, '18g00', 'Check-in khách sạn Otaru', 'Tự túc ăn tối');

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 2, 'Ngày 2 — OTARU - FURANO') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '9g00', 'Di chuyển đến Furano', NULL),
        (v_day_id, 2, '13g00', 'Cánh đồng hoa oải hương Farm Tomita', NULL),
        (v_day_id, 3, '18g00', 'Check-in khách sạn Furano', 'Tự túc ăn tối');

    INSERT INTO diem_tham_quan (tour_id, ten, mo_ta, gia) VALUES
        (v_tour_id, 'Farm Tomita', 'Cánh đồng hoa oải hương nổi tiếng Hokkaido', NULL);

    INSERT INTO bang_gia (tour_id, gia_bao_gom, gia_khong_bao_gom, ghi_chu) VALUES (
        v_tour_id,
        E'Xe đưa đón theo lịch trình\nKhách sạn 4 đêm (phòng đôi)\nHướng dẫn viên tiếng Việt',
        E'Vé máy bay quốc tế\nCác bữa ăn tự túc',
        'Mùa hoa oải hương (tháng 6-8) giá cao điểm.'
    );

    -- ===== Tuyến Tím =====
    INSERT INTO tour (ten_tuyen, hanh_trinh, so_ngay, so_dem, diem_khoi_hanh, tan_suat_khoi_hanh, ngon_ngu_hdv)
    VALUES ('Tuyến Tím', 'Fukuoka - Beppu - Yufuin - Kumamoto - Fukuoka', 4, 3, 'Fukuoka', 'Thứ 4 hàng tuần', 'Tiếng Việt')
    RETURNING id INTO v_tour_id;

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 1, 'Ngày 1 — FUKUOKA - BEPPU') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '8g00', 'Khởi hành từ Fukuoka', NULL),
        (v_day_id, 2, '11g00', 'Tham quan ''địa ngục'' suối nước nóng Beppu Jigoku', NULL),
        (v_day_id, 3, '18g00', 'Check-in khách sạn Beppu, tắm onsen', 'Tự túc ăn tối');

    INSERT INTO diem_tham_quan (tour_id, ten, mo_ta, gia) VALUES
        (v_tour_id, 'Beppu Jigoku', 'Chuỗi suối nước nóng màu sắc đặc biệt', NULL);

    INSERT INTO bang_gia (tour_id, gia_bao_gom, gia_khong_bao_gom, ghi_chu) VALUES (
        v_tour_id,
        E'Xe đưa đón theo lịch trình\nKhách sạn 3 đêm (phòng đôi, có onsen)\nHướng dẫn viên tiếng Việt',
        E'Vé máy bay quốc tế\nCác bữa ăn tự túc',
        '—'
    );

    -- ===== Tuyến Bạc =====
    INSERT INTO tour (ten_tuyen, hanh_trinh, so_ngay, so_dem, diem_khoi_hanh, tan_suat_khoi_hanh, ngon_ngu_hdv)
    VALUES ('Tuyến Bạc', 'Nagano - Karuizawa - Kanazawa - Nagano', 3, 2, 'Nagano', 'Thứ 7 hàng tuần', 'Tiếng Việt')
    RETURNING id INTO v_tour_id;

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 1, 'Ngày 1 — NAGANO - KARUIZAWA') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '8g00', 'Khởi hành từ Nagano', NULL),
        (v_day_id, 2, '11g00', 'Phố cổ Karuizawa', NULL),
        (v_day_id, 3, '18g00', 'Check-in khách sạn Karuizawa', 'Tự túc ăn tối');

    INSERT INTO diem_tham_quan (tour_id, ten, mo_ta, gia) VALUES
        (v_tour_id, 'Phố cổ Karuizawa', 'Khu nghỉ dưỡng núi nổi tiếng, nhiều outlet', NULL);

    INSERT INTO bang_gia (tour_id, gia_bao_gom, gia_khong_bao_gom, ghi_chu) VALUES (
        v_tour_id,
        E'Xe đưa đón theo lịch trình\nKhách sạn 2 đêm (phòng đôi)\nHướng dẫn viên tiếng Việt',
        E'Vé máy bay quốc tế\nCác bữa ăn tự túc',
        '—'
    );

    -- ===== Tuyến Hồng =====
    INSERT INTO tour (ten_tuyen, hanh_trinh, so_ngay, so_dem, diem_khoi_hanh, tan_suat_khoi_hanh, ngon_ngu_hdv)
    VALUES ('Tuyến Hồng', 'Naha - Churaumi - Naha', 3, 2, 'Naha', 'Chủ nhật hàng tuần', 'Tiếng Việt')
    RETURNING id INTO v_tour_id;

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 1, 'Ngày 1 — NAHA - CHURAUMI') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '8g00', 'Khởi hành từ Naha', NULL),
        (v_day_id, 2, '11g00', 'Thuỷ cung Churaumi', NULL),
        (v_day_id, 3, '18g00', 'Check-in khách sạn Naha', 'Tự túc ăn tối');

    INSERT INTO diem_tham_quan (tour_id, ten, mo_ta, gia) VALUES
        (v_tour_id, 'Thuỷ cung Churaumi', 'Một trong những thuỷ cung lớn nhất thế giới', '2.180 yên');

    INSERT INTO bang_gia (tour_id, gia_bao_gom, gia_khong_bao_gom, ghi_chu) VALUES (
        v_tour_id,
        E'Xe đưa đón theo lịch trình\nKhách sạn 2 đêm (phòng đôi)\nHướng dẫn viên tiếng Việt',
        E'Vé máy bay quốc tế\nCác bữa ăn tự túc',
        '—'
    );

    -- ===== Tuyến Cam =====
    INSERT INTO tour (ten_tuyen, hanh_trinh, so_ngay, so_dem, diem_khoi_hanh, tan_suat_khoi_hanh, ngon_ngu_hdv)
    VALUES ('Tuyến Cam', 'Hiroshima - Miyajima - Okayama - Hiroshima', 3, 2, 'Hiroshima', 'Thứ 2 hàng tuần', 'Tiếng Việt')
    RETURNING id INTO v_tour_id;

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 1, 'Ngày 1 — HIROSHIMA - MIYAJIMA') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '8g00', 'Khởi hành từ Hiroshima', NULL),
        (v_day_id, 2, '10g00', 'Đảo Miyajima, cổng torii nổi trên biển', NULL),
        (v_day_id, 3, '18g00', 'Check-in khách sạn Hiroshima', 'Tự túc ăn tối');

    INSERT INTO diem_tham_quan (tour_id, ten, mo_ta, gia) VALUES
        (v_tour_id, 'Cổng torii Miyajima', 'Biểu tượng nổi tiếng trên mặt biển', NULL);

    INSERT INTO bang_gia (tour_id, gia_bao_gom, gia_khong_bao_gom, ghi_chu) VALUES (
        v_tour_id,
        E'Xe đưa đón theo lịch trình\nKhách sạn 2 đêm (phòng đôi)\nHướng dẫn viên tiếng Việt',
        E'Vé máy bay quốc tế\nCác bữa ăn tự túc',
        '—'
    );

    -- ===== Tuyến Nâu =====
    INSERT INTO tour (ten_tuyen, hanh_trinh, so_ngay, so_dem, diem_khoi_hanh, tan_suat_khoi_hanh, ngon_ngu_hdv)
    VALUES ('Tuyến Nâu', 'Nikko - Utsunomiya - Nikko', 2, 1, 'Nikko', 'Thứ 6 hàng tuần', 'Tiếng Việt')
    RETURNING id INTO v_tour_id;

    INSERT INTO ngay_lich_trinh (tour_id, thu_tu_ngay, tieu_de) VALUES (v_tour_id, 1, 'Ngày 1 — NIKKO') RETURNING id INTO v_day_id;
    INSERT INTO moc_gio (ngay_lich_trinh_id, thu_tu_moc, gio, hoat_dong, ghi_chu) VALUES
        (v_day_id, 1, '9g00', 'Khởi hành từ Utsunomiya', NULL),
        (v_day_id, 2, '10g30', 'Đền Toshogu', NULL),
        (v_day_id, 3, '18g00', 'Check-in khách sạn Nikko', 'Tự túc ăn tối');

    INSERT INTO diem_tham_quan (tour_id, ten, mo_ta, gia) VALUES
        (v_tour_id, 'Đền Toshogu', 'Di sản UNESCO, kiến trúc chạm khắc tinh xảo', '1.300 yên');

    INSERT INTO bang_gia (tour_id, gia_bao_gom, gia_khong_bao_gom, ghi_chu) VALUES (
        v_tour_id,
        E'Xe đưa đón theo lịch trình\nKhách sạn 1 đêm (phòng đôi)\nHướng dẫn viên tiếng Việt',
        E'Vé máy bay quốc tế\nCác bữa ăn tự túc',
        '—'
    );
END $$;
