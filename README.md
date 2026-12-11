# Web Booking — API

Backend cho web đặt tour và CMS quản trị: tour, bảng giá theo loại khách, lịch trình, điểm đến, đơn hàng, booking đại lý, upload ảnh. Java 21, Spring Boot, PostgreSQL, Flyway.

Frontend đi kèm: [web-booking-fe](https://github.com/baoloc1993/web-booking-fe). Tài liệu endpoint: [API.md](API.md) và Swagger UI khi chạy.

Làm qua 33 vòng với agent harness của mình (Yêu cầu → Phát triển → Kiểm chứng → Đo → Quyết). Schema thay đổi qua 28 migration theo kiểu cộng thêm, để trang công khai vẫn chạy đúng khi CMS chuyển từ v1 sang v2.

> **Bản công khai đã làm sạch.** Đây là code của một dự án làm cho khách hàng. Tên thương hiệu, domain, liên hệ và ảnh đã được thay bằng dữ liệu demo (`DemoTravel`, `example.com`, ảnh `DEMO`). Repo không kèm lịch sử commit gốc, file dữ liệu gốc của khách hay ảnh khách tải lên.

## Quy trình làm việc

Mỗi vòng đi qua các pha sau. Muốn sang pha kế phải qua **gate**: script tự đếm các mục bắt buộc, thiếu mục nào thì chặn.

| Pha | Làm gì |
|---|---|
| V: Yêu cầu | chốt tiêu chí nghiệm thu (`AC-…`), thiết kế, ca biên, rồi khoá phạm vi. Sau đó agent không được hỏi ngược, chỗ mơ hồ thì tự chọn và ghi vào sổ quyết định |
| I: Phát triển | làm, viết test, rồi **dogfood**: agent tự dùng app theo từng vai (`newbie`, `picky`, `edge`, `rushed`, `breaker`, `mobile`) và sửa lỗi tìm được |
| P: Kiểm chứng | soi lỗi, soi code, bổ sung test, rà tương thích ngược, đưa lên production và kiểm lại |
| R: Quyết | đóng sổ, ghi nợ còn lại, chọn việc cho vòng sau |

`Authority` trong tài liệu và comment là người duyệt (mình và phía khách hàng). Agent đề xuất, người chốt.

Xem dấu vết quy trình ở đâu (dùng chung cho cả API và frontend):

- [docs/DECISIONS.md](docs/DECISIONS.md): bản trích sổ quyết định. Mỗi dòng có lý do, giả định đang mang và cách đảo ngược.
- [docs/PHASE-LOG.md](docs/PHASE-LOG.md): nhật ký 33 vòng theo ngày, gồm các đợt dogfood và lần qua gate.
- Comment trong code trỏ về vòng, tiêu chí hoặc quyết định liên quan. Tìm bằng `git grep -nE "dogfood|DECISIONS|AC-[0-9]+"`.

## Chạy

Cần JDK 21 và PostgreSQL.

```bash
export DATABASE_URL=jdbc:postgresql://localhost:5432/booking?user=postgres&password=postgres
./gradlew bootRun          # http://localhost:8080
./gradlew test             # test tích hợp cần Docker (Testcontainers)
```

Biến môi trường: `DATABASE_URL`, `APP_URL`, `ADMIN_USERNAME`, `ADMIN_PASSWORD`, `UPLOAD_DIR`.
