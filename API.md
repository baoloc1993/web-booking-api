# API Docs cho FE — DemoTravel

Backend cũng expose OpenAPI/Swagger tự động (springdoc-openapi) nếu cần xem trực quan hoặc gen client:

| Nội dung | URL |
|---|---|
| Swagger UI | `http://localhost:8080/swagger-ui/index.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |

Base URL local: `http://localhost:8080`. Tất cả request/response đều là JSON (trừ upload dùng `multipart/form-data`).

---

## Quy ước chung

### Lỗi

Mọi lỗi trả về cùng một dạng:

```json
{ "message": "Nội dung lỗi bằng tiếng Việt" }
```

| HTTP status | Khi nào |
|---|---|
| `400 Bad Request` | Thiếu/sai field bắt buộc, body JSON sai định dạng, validate business (vd số khách > 20, ngày trong quá khứ) |
| `404 Not Found` | Không tìm thấy tour / ngày lịch trình theo id |
| `409 Conflict` | Xoá/sửa tour hoặc chặng đang có yêu cầu đặt tour tham chiếu |
| `429 Too Many Requests` | Vượt rate limit (xem dưới) |
| `500 Internal Server Error` | Lỗi không lường trước |

### Rate limit

Tất cả path `/api/**` giới hạn **120 request/phút/IP** (đếm theo cửa sổ phút, reset đầu mỗi phút). Vượt quá trả `429` với body `{ "message": "Quá nhiều yêu cầu, vui lòng thử lại sau" }`.

### Request-Id

Mọi response đều có header `X-Request-Id` (UUID) — gửi kèm khi báo lỗi cho BE để tra log.

### Auth

Các endpoint dưới `/api/admin/**` yêu cầu **HTTP Basic Auth** (1 tài khoản chung, không phân theo user). Local: `admin` / `admin123` (xem `deployment/local/docker-compose.yml`). Các endpoint còn lại public, không cần auth.

### CORS

Chỉ origin khai ở `APP_URL` (local mặc định `http://localhost:5173`) được phép gọi `/api/**` — method `GET, POST, PUT, DELETE`.

---

## 1. `GET /api/tours` — Danh sách tour (public)

Không tham số.

**200 OK** — mảng `TourSummary`:

```json
[
  {
    "id": "c3f1e2a0-...-uuid",
    "tenTuyen": "Hà Nội - Sapa - Fansipan",
    "hanhTrinh": "Hà Nội → Sapa → Fansipan → Hà Nội",
    "soNgay": 3,
    "soDem": 2,
    "diemKhoiHanh": "Hà Nội",
    "tanSuatKhoiHanh": "Hàng ngày",
    "ngonNguHdv": "Tiếng Việt, Tiếng Anh",
    "anhUrl": "/uploads/abc.jpg",
    "bannerUrl": "/uploads/banner-abc.jpg",
    "youtubeUrl": "https://youtube.com/watch?v=..."
  }
]
```

| Field | Kiểu | Ghi chú |
|---|---|---|
| `id` | UUID | |
| `tenTuyen` | string | |
| `hanhTrinh` | string | mô tả tuyến ngắn gọn |
| `soNgay` / `soDem` | int | |
| `diemKhoiHanh` | string | |
| `tanSuatKhoiHanh` | string | text tự do (vd `"Hàng ngày"`, `"Thứ 4 hàng tuần từ 28/3 đến 2/10/2026"`) — **không có** field ngày bắt đầu/kết thúc dạng date riêng, xem ghi chú cuối mục |
| `ngonNguHdv` | string | ngôn ngữ hướng dẫn viên |
| `anhUrl` | string, nullable | ảnh poster tour (dùng ở trang chi tiết tour), đường dẫn tương đối `/uploads/...` — ghép với base URL của API |
| `bannerUrl` | string, nullable | ảnh banner tour (dùng ở card/list) — tách riêng khỏi `anhUrl` từ 2026-08-24, trước đó 2 vai trò dùng chung `anhUrl` |
| `youtubeUrl` | string, nullable | link video giới thiệu tour (trước 2026-08-24 field này chỉ có ở admin API, list công khai thiếu) |

> **Về `tanSuatKhoiHanh`:** hiện là text tự do do người tạo tour nhập, không có cấu trúc ngày bắt đầu/kết thúc riêng. Nếu cần lọc/tính toán theo khoảng ngày khởi hành thực (vd hiển thị lịch), cần thêm field mới dạng date (`ngayBatDauKhoiHanh`/`ngayKetThucKhoiHanh`) — chưa làm, đang chờ xác nhận từ QA/product có thực sự cần không trước khi đổi schema.

---

## 2. `GET /api/tours/{id}` — Chi tiết tour (public)

**Path param:** `id` (UUID)

**200 OK** — `TourDetail`:

```json
{
  "id": "c3f1e2a0-...-uuid",
  "tenTuyen": "Hà Nội - Sapa - Fansipan",
  "hanhTrinh": "Hà Nội → Sapa → Fansipan → Hà Nội",
  "soNgay": 3,
  "soDem": 2,
  "diemKhoiHanh": "Hà Nội",
  "tanSuatKhoiHanh": "Hàng ngày",
  "ngonNguHdv": "Tiếng Việt, Tiếng Anh",
  "giaCoBanPerKhach": 2500000,
  "anhUrl": "/uploads/abc.jpg",
  "bannerUrl": "/uploads/banner-abc.jpg",
  "youtubeUrl": "https://youtube.com/watch?v=...",
  "lichTrinh": [
    {
      "id": "d4a2...-uuid",
      "thuTuNgay": 1,
      "tieuDe": "Hà Nội - Sapa",
      "anhUrl": "/uploads/ngay1.jpg",
      "mocGio": [
        { "gio": "06:00", "hoatDong": "Khởi hành từ Hà Nội", "ghiChu": "Đón khách tại điểm hẹn" }
      ]
    }
  ],
  "diemThamQuan": [
    { "ten": "Bản Cát Cát", "moTa": "Làng dân tộc H'Mông", "gia": "Miễn phí", "anhUrl": "/uploads/catcat.jpg" }
  ],
  "diemDung": [
    { "ten": "Hà Nội", "maQuocGia": "vn" },
    { "ten": "Sapa", "maQuocGia": "vn" }
  ],
  "bangGia": [
    {
      "tieuDe": "Chi tiết giá",
      "noiDungTieuDe": "Giá trọn gói cho 3 ngày, tính trên mỗi khách",
      "noiDungDoanVan": ["Khách ghép phòng đôi: 2.500.000đ/khách."]
    },
    {
      "tieuDe": "Giá bao gồm",
      "noiDungTieuDe": "Những khoản đã nằm trong giá",
      "noiDungDoanVan": ["Xe đưa đón, khách sạn 3 sao, ăn uống theo chương trình"]
    },
    {
      "tieuDe": "Giá không bao gồm",
      "noiDungTieuDe": "Các khoản khách tự chi trả",
      "noiDungDoanVan": ["Chi phí cá nhân, vé tham quan ngoài chương trình"]
    }
  ]
}
```

Field khác biệt so với `TourSummary`: `giaCoBanPerKhach` (số, đơn vị VNĐ), `lichTrinh[]`, `diemThamQuan[]`, `diemDung[]`, `bangGia[]`.

- `diemDung[]` — điểm dừng theo thứ tự hành trình, mỗi điểm có `ten` và `maQuocGia` (mã ISO-2 viết thường, vd `"vn"`, `"jp"` — khớp `CountryCode`/`FlagIcon` phía FE). Mảng rỗng nếu tour chưa khai điểm dừng.
- `bangGia[]` — danh sách mục bảng giá theo thứ tự, mỗi mục có `tieuDe` (tên tab con, vd "Giá bao gồm"), `noiDungTieuDe` (tiêu đề mô tả) và `noiDungDoanVan` (mảng đoạn văn). Đổi từ object 3 field cố định (`giaBaoGom`/`giaKhongBaoGom`/`ghiChu`) sang danh sách từ 2026-08-24 để hỗ trợ mô tả tự do cho từng mục — xem migration `V7__qa_bug_fixes.sql`. Mảng rỗng nếu tour chưa khai bảng giá (không còn `null` như field object cũ).

Mỗi phần tử `lichTrinh[]` có `id` (UUID của `NgayLichTrinh` — dùng làm `ngayLichTrinhId` khi gửi API đặt tour tuỳ chỉnh ở mục 3).

**404** — `{ "message": "Không tìm thấy tour" }` nếu id không tồn tại.

---

## 3. `POST /api/dat-tour-tuy-chinh` — Gửi yêu cầu đặt tour tuỳ chỉnh (public)

**Request body** — `DatTourTuyChinhRequest`:

```json
{
  "tourId": "c3f1e2a0-...-uuid",
  "ngayLichTrinhId": "d4a2...-uuid",
  "ngayKhoiHanh": "2026-09-15",
  "soKhach": 4
}
```

| Field | Kiểu | Bắt buộc | Ràng buộc |
|---|---|---|---|
| `tourId` | UUID | có | phải tồn tại trong hệ thống |
| `ngayLichTrinhId` | UUID | có | phải thuộc đúng `tourId` đã gửi (lấy từ `lichTrinh[].id` ở API chi tiết tour) |
| `ngayKhoiHanh` | date `YYYY-MM-DD` | có | không được ở quá khứ (so với ngày hiện tại) |
| `soKhach` | int | có | 1 ≤ x ≤ 20 (nhóm lớn hơn liên hệ trực tiếp) |

**201 Created** — `DatTourTuyChinhResponse`:

```json
{
  "id": "e5b3...-uuid",
  "tourId": "c3f1e2a0-...-uuid",
  "ngayLichTrinhId": "d4a2...-uuid",
  "ngayKhoiHanh": "2026-09-15",
  "soKhach": 4,
  "tongGia": 10000000
}
```

`tongGia = giaCoBanPerKhach × soKhach`, tính ở server.

**Lỗi có thể gặp:**
- `400` — thiếu field, `soKhach` ngoài khoảng 1–20, `ngayKhoiHanh` trong quá khứ, hoặc `ngayLichTrinhId` không thuộc `tourId`
- `404` — `tourId` hoặc `ngayLichTrinhId` không tồn tại

**Chống gửi trùng:** nếu gửi lại y hệt (cùng `tourId`/`ngayLichTrinhId`/`ngayKhoiHanh`/`soKhach`) trong vòng 10 giây, server trả về **bản ghi đã tạo trước đó** thay vì tạo mới — FE không cần tự chặn double-submit ở tầng logic nghiệp vụ, nhưng vẫn nên disable nút khi đang gửi để tránh double-click gây khó chịu UX.

---

## 4. Admin — `/api/admin/tours` (cần Basic Auth)

### 4.1 `GET /api/admin/tours` — Danh sách tour

Giống hệt response mục 1 (`TourSummary[]`).

### 4.2 `GET /api/admin/tours/{id}` — Chi tiết tour (đủ field để đổ vào form sửa)

**200 OK** — `AdminTourDetail`: giống `TourDetail` (mục 2) **nhưng KHÔNG có** `id` trong từng `lichTrinh[]`, và có thêm `anhHanhTrinhUrl`:

```json
{
  "id": "...",
  "tenTuyen": "...",
  ...
  "anhUrl": "/uploads/abc.jpg",
  "bannerUrl": "/uploads/banner-abc.jpg",
  "anhHanhTrinhUrl": "/uploads/hanhtrinh.jpg",
  "youtubeUrl": "https://youtube.com/watch?v=...",
  "lichTrinh": [
    { "thuTuNgay": 1, "tieuDe": "...", "anhUrl": "...", "mocGio": [
      { "thuTuMoc": 1, "gio": "06:00", "hoatDong": "...", "ghiChu": "..." }
    ]}
  ],
  "diemThamQuan": [...],
  "diemDung": [{ "ten": "Hà Nội", "maQuocGia": "vn" }],
  "bangGia": [{ "tieuDe": "...", "noiDungTieuDe": "...", "noiDungDoanVan": ["..."] }]
}
```

**404** nếu id không tồn tại.

### 4.3 `POST /api/admin/tours` — Tạo tour mới

### 4.4 `PUT /api/admin/tours/{id}` — Cập nhật tour

Cả 2 dùng chung request body `AdminTourRequest`:

```json
{
  "tenTuyen": "Hà Nội - Sapa - Fansipan",
  "hanhTrinh": "Hà Nội → Sapa → Fansipan → Hà Nội",
  "soNgay": 3,
  "soDem": 2,
  "diemKhoiHanh": "Hà Nội",
  "tanSuatKhoiHanh": "Hàng ngày",
  "ngonNguHdv": "Tiếng Việt, Tiếng Anh",
  "giaCoBanPerKhach": 2500000,
  "anhUrl": "/uploads/abc.jpg",
  "bannerUrl": "/uploads/banner-abc.jpg",
  "anhHanhTrinhUrl": "/uploads/hanhtrinh.jpg",
  "youtubeUrl": "https://youtube.com/watch?v=...",
  "lichTrinh": [
    {
      "thuTuNgay": 1,
      "tieuDe": "Hà Nội - Sapa",
      "anhUrl": "/uploads/ngay1.jpg",
      "mocGio": [
        { "thuTuMoc": 1, "gio": "06:00", "hoatDong": "Khởi hành từ Hà Nội", "ghiChu": "" }
      ]
    }
  ],
  "diemThamQuan": [
    { "ten": "Bản Cát Cát", "moTa": "...", "gia": "Miễn phí", "anhUrl": "..." }
  ],
  "diemDung": [
    { "ten": "Hà Nội", "maQuocGia": "vn" },
    { "ten": "Sapa", "maQuocGia": "vn" }
  ],
  "bangGia": [
    { "tieuDe": "Giá bao gồm", "noiDungTieuDe": "...", "noiDungDoanVan": ["..."] },
    { "tieuDe": "Giá không bao gồm", "noiDungTieuDe": "...", "noiDungDoanVan": ["..."] }
  ]
}
```

**Validate (400 nếu vi phạm):**

| Field | Ràng buộc |
|---|---|
| `tenTuyen` | bắt buộc, ≤ 200 ký tự |
| `hanhTrinh` | bắt buộc, ≤ 500 ký tự |
| `soNgay` | bắt buộc, ≥ 1 |
| `soDem` | bắt buộc, ≥ 0 |
| `diemKhoiHanh`, `tanSuatKhoiHanh`, `ngonNguHdv` | bắt buộc, ≤ 200 ký tự |
| `giaCoBanPerKhach` | bắt buộc, 0 ≤ x ≤ 100.000.000 |
| `anhUrl`, `bannerUrl`, `anhHanhTrinhUrl`, `youtubeUrl` | tuỳ chọn, không giới hạn |
| `lichTrinh[].thuTuNgay` | bắt buộc, ≥ 1 |
| `lichTrinh[].tieuDe` | bắt buộc, ≤ 300 ký tự |
| `lichTrinh[].mocGio[].thuTuMoc` | bắt buộc, ≥ 1 |
| `lichTrinh[].mocGio[].gio` | bắt buộc, ≤ 20 ký tự |
| `lichTrinh[].mocGio[].hoatDong` | bắt buộc, ≤ 2000 ký tự |
| `lichTrinh[].mocGio[].ghiChu` | tuỳ chọn, ≤ 2000 ký tự |
| `diemThamQuan[].ten` | bắt buộc, ≤ 200 ký tự |
| `diemThamQuan[].moTa` | tuỳ chọn, ≤ 2000 ký tự |
| `diemThamQuan[].gia` | tuỳ chọn, ≤ 100 ký tự (chuỗi tự do, vd `"Miễn phí"`, `"50.000đ"`) |
| `diemDung[].ten` | bắt buộc, ≤ 200 ký tự |
| `diemDung[].maQuocGia` | bắt buộc, ≤ 2 ký tự (mã ISO-2, vd `"vn"`) |
| `bangGia[].tieuDe` | bắt buộc, ≤ 200 ký tự |
| `bangGia[].noiDungTieuDe` | bắt buộc, ≤ 300 ký tự |
| `bangGia[].noiDungDoanVan[]` | bắt buộc, mỗi đoạn ≤ 2000 ký tự, mảng không được rỗng |

`diemDung` và `bangGia` không gửi (hoặc gửi `[]`) nếu tour chưa khai — khác `diemThamQuan`/`lichTrinh` đã có từ trước, 2 field này không bắt buộc phải có dữ liệu.

Lỗi validate trả `400` với message dạng `"<tênField>: <lý do>"`, ví dụ:
```json
{ "message": "tenTuyen: must not be blank" }
```

**Payload KHÔNG có `id` trong từng `lichTrinh[]`** — server tự khớp lại chặng cũ theo `thuTuNgay` khi PUT để giữ nguyên id thật (tránh vỡ liên kết với các yêu cầu đặt tour tuỳ chỉnh đã trỏ vào ngày lịch trình đó). Vì vậy khi sửa tour, **luôn gửi lại toàn bộ mảng `lichTrinh`/`diemThamQuan`** (không phải diff) — phần tử nào không có trong payload coi như bị xoá.

**201 Created** (POST) / **200 OK** (PUT) — trả về `AdminTourDetail` (như mục 4.2).

**409 Conflict** khi PUT: nếu payload bỏ một `thuTuNgay` mà chặng đó đang có yêu cầu đặt tour tuỳ chỉnh tham chiếu:
```json
{ "message": "Không thể lưu: chặng \"Hà Nội - Sapa\" đang có yêu cầu đặt tour tùy chỉnh tham chiếu, không thể xoá" }
```

### 4.5 `DELETE /api/admin/tours/{id}` — Xoá tour

**204 No Content** khi thành công (body rỗng).

**409 Conflict** nếu tour đang có yêu cầu đặt tour tuỳ chỉnh tham chiếu:
```json
{ "message": "Không thể xoá: tour đang có 3 yêu cầu đặt tour tùy chỉnh đã gửi" }
```

**404** nếu id không tồn tại.

---

## 5. `POST /api/admin/uploads` — Upload ảnh (cần Basic Auth)

**Request:** `multipart/form-data`, field tên `file`.

**Giới hạn:**
- Tối đa 5MB
- Chỉ nhận `image/jpeg`, `image/png`, `image/webp`, `image/gif` — server đọc byte đầu file để xác nhận đúng định dạng thật (không chỉ tin `Content-Type` client khai)

**200 OK:**
```json
{ "url": "/uploads/3f9a2b1c-....jpg" }
```

Dùng thẳng `url` trả về (đường dẫn tương đối) làm `anhUrl` khi tạo/sửa tour ở mục 4 — ghép với base URL của API để hiển thị ảnh (`http://localhost:8080/uploads/....jpg`).

**400 Bad Request** — các trường hợp:
- `{ "message": "Chưa chọn file" }`
- `{ "message": "File quá lớn (tối đa 5MB)" }`
- `{ "message": "Chỉ nhận ảnh JPEG/PNG/WebP/GIF" }`
- `{ "message": "Không đọc được file" }`
- `{ "message": "File không đúng định dạng ảnh đã khai (kiểm tra nội dung thật, không chỉ đuôi file)" }` — nội dung file không khớp `Content-Type` khai báo (vd đổi đuôi `.pdf` thành `.jpg`)

---

## 6. `GET /api/open-tour/banners` — Hero banner trang open-tour (public)

Nội dung chung của trang, không gắn với 1 tour cụ thể (carousel đầu trang). Chưa có màn hình admin quản lý riêng — sửa trực tiếp qua migration/DB cho tới khi có (theo dõi ở `context/DECISIONS.md` 2026-08-24).

**200 OK** — mảng `HeroSlideSummary`, theo thứ tự hiển thị:

```json
[
  {
    "id": "...",
    "ten": "DemoTravel",
    "moTa": "Hành trình các tuyến cố định, khởi hành hằng tuần",
    "lichKhoiHanh": "Xem lịch khởi hành theo từng tuyến",
    "giaCapDoi": "$658",
    "giaCaNhan": "$298",
    "giaTreEm": "$120",
    "ghiChu": "Liên hệ 1900 0000 để được tư vấn lộ trình riêng",
    "anhUrl": "/uploads/hero-1.jpg"
  }
]
```

## 7. `GET /api/open-tour/destinations` — Điểm đến được yêu thích nhất (public)

Danh sách điểm đến hiển thị theo vùng ở trang open-tour, không lọc theo `vung` phía server — client tự lọc theo field `vung` trả về. Chưa có màn hình admin quản lý riêng, tương tự mục 6.

**200 OK** — mảng `DestinationSummary`, theo thứ tự hiển thị:

```json
[
  { "id": "...", "thanhPho": "PARIS", "soTour": "HIỆN CÓ 6 TOUR", "vung": "Châu Âu", "anhUrl": "/uploads/paris.jpg" }
]
```

`vung` là 1 trong 5 giá trị: `"Hoa Kỳ"`, `"Châu Âu"`, `"Châu Á"`, `"Châu Úc"`, `"Châu Phi"`.

---

## Tóm tắt endpoint

| Method | Path | Auth | Mô tả |
|---|---|---|---|
| GET | `/api/tours` | không | Danh sách tour |
| GET | `/api/tours/{id}` | không | Chi tiết tour |
| POST | `/api/dat-tour-tuy-chinh` | không | Gửi yêu cầu đặt tour tuỳ chỉnh |
| GET | `/api/open-tour/banners` | không | Hero banner trang open-tour |
| GET | `/api/open-tour/destinations` | không | Điểm đến được yêu thích nhất |
| GET | `/api/admin/tours` | Basic Auth | Danh sách tour (admin) |
| GET | `/api/admin/tours/{id}` | Basic Auth | Chi tiết tour (đủ field cho form sửa) |
| POST | `/api/admin/tours` | Basic Auth | Tạo tour |
| PUT | `/api/admin/tours/{id}` | Basic Auth | Cập nhật tour |
| DELETE | `/api/admin/tours/{id}` | Basic Auth | Xoá tour |
| POST | `/api/admin/uploads` | Basic Auth | Upload ảnh |
