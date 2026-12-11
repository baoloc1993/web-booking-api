# Nhật ký theo vòng và pha — Web Booking

Trích 206/256 dòng từ `git log` của repo gốc (riêng tư). Đã ẩn tên khách hàng và lược các dòng về hạ tầng,
vận hành máy chủ và dữ liệu thật. Repo này chỉ có một commit vì lịch sử gốc chứa thông tin khách hàng.

Mỗi vòng đi qua các pha: **V** (yêu cầu, khoá phạm vi) → **I** (làm, tự dùng thử) → **P1** (sẵn sàng lên production)
→ **P2** (đưa lên, kiểm lại) → **R** (đóng sổ, quyết vòng sau). Vòng nhỏ có thể bỏ pha P.

| Ngày | Commit |
|---|---|
| 2026-08-16 | khởi tạo dự án với Java Spring Boot (apps/api) + React/Vite (apps/web) |
| 2026-08-16 | Dockerize api+web, vá bug LazyInitializationException, hoàn tất dogfood pha I |
| 2026-08-16 | Tách apps/api, apps/web thành 2 repo riêng (web-booking-api, web-booking-fe) |
| 2026-08-16 | Pha P1: production-ready 4 nhóm chốt, gate P1 7/7 qua được |
| 2026-08-16 | Pha R (vòng 1): đóng sổ — không chạy E, hoãn deploy sang sau |
| 2026-08-16 | Vòng 2 pha V+I+P1: Khách tùy chỉnh (đặt tour theo điểm tham gia/ngày/số khách) |
| 2026-08-16 | chốt vòng 2 — pha R: hoãn deploy, mở vòng 3 làm UI khớp Figma |
| 2026-08-16 | vệ sinh tài liệu vòng 2 — gấp 24 dòng (Blocker đã đóng + Phát hiện dogfood đã xử) vào archive/ledger/ |
| 2026-08-16 | vòng 2: sang pha R |
| 2026-08-16 | đóng vòng 2, mở vòng 3 |
| 2026-08-17 | Cập nhật design system + prototype theo export Figma thật (2026-08-17) |
| 2026-08-17 | Lưu export Figma S1 gốc vào repo để tham chiếu |
| 2026-08-17 | Dựng S2 (chi tiết tour) theo export Figma "TTour" thật + lưu export tham chiếu |
| 2026-08-17 | Thêm ảnh cho card lịch trình theo ngày + điểm tham quan trong prototype (S2) |
| 2026-08-17 | Cập nhật ARCHITECTURE.md — anh_url chuyển vào DB (Tour, DiemThamQuan) |
| 2026-08-17 | Ghi lại lỗi banner S2 mất style + cách sửa |
| 2026-08-17 | Sửa header trong prototype: nền đặc thay trong suốt (cùng lý do với web) |
| 2026-08-17 | Header trong prototype: absolute thay fixed, nền trong suốt lại |
| 2026-08-17 | Gộp figma S1/S2 vào figma/, thêm export "lịch trình" + áp bố cục vào S2 |
| 2026-08-17 | Card điểm tham quan: padding đều quanh, ảnh thụt vào bo góc riêng |
| 2026-08-17 | Bảng giá S2: gộp 3 card riêng thành 1 card duy nhất — đúng export Figma |
| 2026-08-17 | Dựng panel "Chuyến đi của bạn" ở S2 — UI tĩnh, placeholder cho phần vòng 2 |
| 2026-08-17 | Merge origin/main — resolve conflicts giữa vòng 2 (booking flow) và cập nhật Figma thật vòng 1 |
| 2026-08-17 | Vòng 3: nav header + banner S2 khớp export Figma thật (figma/header S2/) |
| 2026-08-21 | ROADMAP: cập nhật backlog CRUD tour — Authority đã gửi mockup, sẵn sàng mở vòng 4 |
| 2026-08-21 | Pivot vòng 3 → vòng 4: bỏ dở nav+banner, mở CRUD tour theo mockup Authority |
| 2026-08-21 | Đóng vòng 3, mở vòng 4 (scripts/repeat.py --go) |
| 2026-08-21 | Vòng 4 pha V: khoá scope CRUD tour (trang admin) — gate.py V 21/21 |
| 2026-08-21 | Vòng 4 pha I: cập nhật context sau khi dựng CRUD tour thật + docker-compose |
| 2026-08-21 | Vòng 4: cập nhật context sau dogfood đợt 1+2 — đổi phiên đăng nhập, ghi rủi ro known |
| 2026-08-22 | Vòng 4 pha I: dogfood xong (6 vai, 2 đợt) — 17 phát hiện, 15 đã sửa |
| 2026-08-25 | chốt vòng 4 |
| 2026-08-25 | đóng vòng 4, mở vòng 5 |
| 2026-08-25 | Vòng 5 pha V+I: CRUD slide banner + carousel /open-tour |
| 2026-08-26 | Vòng 5: dogfood CRUD slide banner — 4 bug thật sửa ngay, cập nhật sổ sách |
| 2026-08-26 | Vòng 5: cập nhật tài liệu cho quyết định đảo lại HeroSlide field gốc |
| 2026-08-26 | Vòng 5: ghi sổ dogfood lần 2 (sau đảo field noiDung) |
| 2026-08-27 | Vòng 5: ghi sổ dữ liệu thật + rà backward-compatibility §3 xanh |
| 2026-08-27 | chốt vòng 5 — hoãn P/E gộp vòng 6 |
| 2026-08-27 | Vòng 5: vào pha R |
| 2026-08-27 | đóng vòng 5, mở vòng 6 |
| 2026-08-27 | Vòng 6 pha V: thanh toán khi đặt tour + quản lý đơn hàng — khoá scope |
| 2026-08-27 | Vòng 6 pha I: dogfood đợt 1 (edge/newbie/picky, tuần tự) — 6 bug thật đã sửa |
| 2026-08-28 | Vòng 6 pha I: dogfood đợt 2 (rushed/breaker/mobile, tuần tự) — 2 bug thật đã sửa |
| 2026-08-28 | Vòng 6 pha P1: production-ready xanh — spawn 3 subagent soi + 1 bug sửa ngay |
| 2026-08-28 | Authority bỏ qua dogfood lần 2 trên production (vòng 6) |
| 2026-08-28 | vệ sinh tài liệu vòng 6 — gấp 116 dòng vào archive/ledger/, dọn 4 file EXPERIMENTS cũ |
| 2026-08-28 | Vào pha R vòng 6 — quyết định đóng vòng đã ghi ở DECISIONS.md |
| 2026-08-28 | đóng vòng 6, mở vòng 7 |
| 2026-08-28 | Vòng 7 pha V: khoá scope AC-30..35 (chỉnh hình thức + hoàn thiện luồng thanh toán) |
| 2026-08-28 | Vòng 7 pha I: challenge + dogfood 2 đợt x 3 vai, đóng gate I |
| 2026-08-29 | vệ sinh tài liệu vòng 7 — gấp 27 dòng vào archive/ledger/, dọn 2 sổ EXPERIMENTS cũ |
| 2026-08-29 | Dọn working tree trước khi đóng vòng 7 — chuẩn hoá xuống dòng, chốt 5 sửa còn treo |
| 2026-08-29 | Vào pha R vòng 7 — R chỉ là sổ sách (không chạy pha E, PRD.md §6) |
| 2026-08-29 | đóng vòng 7, mở vòng 8 |
| 2026-08-29 | Vòng 8 pha V: đa ngôn ngữ UI cố định + đa tiền tệ hiển thị giá, khoá scope |
| 2026-08-29 | Vòng 8 pha I: cập nhật STATE.md + DECISIONS.md (tygia + i18n) |
| 2026-08-29 | Vòng 8 pha I: chạy /harness-dogfood — tick gate, ghi phát hiện + backlog |
| 2026-08-29 | Vòng 8 pha P: chạy /harness-polish — gate P1 8/8 |
| 2026-08-29 | Đóng pha P2 vòng 8 — deploy production thành công, sang pha R |
| 2026-08-31 | local dev: docker compose dùng localhost + proxy ảnh tour |
| 2026-08-31 | Authority thả tài liệu kế hoạch Open Tour Nhật Bản (2026-08-31) |
| 2026-08-31 | chốt vòng 8 |
| 2026-08-31 | đóng vòng 8, mở vòng 9 |
| 2026-09-01 | vòng 9 pha I — Hệ Tuyến bake vào web-booking-fe + chốt pha V chưa commit |
| 2026-09-01 | vòng 9 pha I dogfood — 1 người nhiều lăng kính (Playwright MCP chặn) |
| 2026-09-01 | chốt vòng 9 — Hệ Tuyến làm design system mặc định + khoá light mode |
| 2026-09-01 | đóng vòng 9, mở vòng 10 |
| 2026-09-01 | STATE: cập nhật URL production (Hệ Tuyến lên vòng 9) + pha vòng 10 chưa chốt |
| 2026-09-02 | Vòng 10: migrate 32 tour + dogfood production + 2 fix FE |
| 2026-09-02 | Merge vòng 10: migrate 32 tour + dogfood + 2 fix FE |
| 2026-09-02 | ROADMAP §3: Authority chốt ưu tiên (2026-09-02) — 3 loại khách + banner đồng bộ tour |
| 2026-09-02 | Merge: ROADMAP ưu tiên 3 loại khách + banner đồng bộ tour (Authority chốt 2026-09-02) |
| 2026-09-02 | Pha V vòng 10: chốt tài liệu vòng + hoãn 4 feedback Authority sang vòng 11 |
| 2026-09-02 | Pha R: chốt đóng vòng 10 (migrate 32 tour + fix FE, không chạy E) |
| 2026-09-02 | đóng vòng 10, mở vòng 11 |
| 2026-09-02 | Pha V vòng 11: chốt scope (AC-42..AC-46), khoá scope |
| 2026-09-02 | Vòng 11 pha I: chốt gate I — giá 3 loại khách + breakdown + builder mốc giờ |
| 2026-09-02 | chốt vòng 11 (pha R — sổ sách, không chạy E) |
| 2026-09-02 | đóng vòng 11, mở vòng 12 |
| 2026-09-02 | Vòng 12 pha V: chốt scope (AC-47..AC-52), khoá scope |
| 2026-09-02 | Vòng 12: chốt gate I + vệ sinh tài liệu (gấp 42 dòng challenge vào ledger, đồng bộ ROADMAP §2) |
| 2026-09-02 | Vòng 12 pha P: chuẩn bị deploy gộp nợ vòng 10–11 |
| 2026-09-03 | Vòng 12 pha P: banner hero đổi ảnh tour thật + hotfix ảnh mất nền |
| 2026-09-03 | Vệ sinh tài liệu vòng 12 trước khi đóng vòng (/harness-compact) |
| 2026-09-03 | Vòng 12: vào pha R |
| 2026-09-03 | Đóng vòng 12, mở vòng 13 |
| 2026-09-10 | Cập nhật PERSONAS.md khớp code hiện tại (vòng 6 gộp gửi yêu cầu vào thanh toán, form admin 4 tab, đăng nhập 2 ô, CRUD điểm đến) |
| 2026-09-11 | Vòng 13 (ad-hoc qua chat): chuẩn bị deploy banner "Ảnh hành trình" |
| 2026-09-14 | Vòng 13 (AC-53): tài liệu "Tùy chỉnh tour" demo tạm — chọn khoảng ngày |
| 2026-09-15 | Vòng 13 (AC-53) pha P: cập nhật STATE/PRODUCTION-READY/BC-CHECKLIST/ROADMAP |
| 2026-09-15 | Vòng 13 (AC-53): pha P1 xong — 3 subagent, bắt+sửa 1 bug tính tiền, sẵn sàng publish |
| 2026-09-15 | Vòng 13 (AC-53) pha P2: chuẩn bị deploy — runbook + zip, chờ Authority chạy |
| 2026-09-15 | Vòng 13 (AC-53): phát hiện + vá bug giá sau deploy V18 trên production thật |
| 2026-09-15 | Vòng 13 (AC-53): cập nhật runbook hotfix với fix popover lịch tràn màn hình |
| 2026-09-16 | Vòng 13 (AC-53): ghi nhận fix popover lịch tràn màn hình vào STATE.md |
| 2026-09-16 | Vòng 13 (AC-53): xác nhận hotfix đã deploy + verify trên production thật |
| 2026-09-19 | chốt vòng 13 (AC-53) + nhận bản thiết kế CMS Open Tour cho vòng 14 |
| 2026-09-19 | pha R vòng 13: ghi quyết định đóng vòng + chốt nguồn sự thật vòng 14 |
| 2026-09-19 | đóng vòng 13, mở vòng 14 |
| 2026-09-19 | vòng 14: chốt quan hệ v1 - v2 là song song, độc lập |
| 2026-09-19 | vòng 14 pha V: khoá scope CMS Open Tour Manager — vòng A (AC-54..AC-59) |
| 2026-09-19 | vòng 14 pha I: docs bám code (tiền tố v2_), STATE gate I, launch.json, Playwright đổi sang msedge |
| 2026-09-19 | vòng 14 dogfood: STATE, seed-v2, phiên admin cho Playwright, ROADMAP nợ nhẹ |
| 2026-09-19 | gỡ file snapshot tạm của agent dogfood |
| 2026-09-19 | chốt vòng 14 (pha R sổ sách: N/A go/pivot/kill) |
| 2026-09-19 | đóng vòng 14, mở vòng 15 |
| 2026-09-19 | vòng 15 pha I: STATE gate I, DECISIONS, ROADMAP, seed-v2 mở rộng bảng giá + chặng |
| 2026-09-19 | chốt vòng 15 (pha R sổ sách: N/A go/pivot/kill) |
| 2026-09-19 | đóng vòng 15, mở vòng 16 |
| 2026-09-19 | vòng 16 pha V: Tuyến & Nốt — khoá scope AC-65..AC-69 |
| 2026-09-19 | vòng 16 pha I: DECISIONS, seed-v2 Tuyến & Nốt, STATE gate I (chờ dogfood) |
| 2026-09-19 | vòng 16 pha I: dogfood 6 vai xong, gate I 5/5, ROADMAP nợ dogfood |
| 2026-09-19 | chốt vòng 16 (pha R sổ sách: N/A go/pivot/kill) |
| 2026-09-19 | đóng vòng 16, mở vòng 17 |
| 2026-09-19 | vòng 17 pha V: Tour wizard 5 bước — khoá scope AC-70..AC-74 |
| 2026-09-20 | vòng 17 pha I: Tour wizard — dogfood 6 vai xong, gate I 5/5, DECISIONS + ROADMAP nợ dogfood |
| 2026-09-20 | chốt vòng 17 (pha R sổ sách: N/A go/pivot/kill) |
| 2026-09-20 | đóng vòng 17, mở vòng 18 |
| 2026-09-20 | vòng 18 pha V: Khách sạn · Nhà hàng · Khuyến mại — khoá scope AC-75..AC-79 |
| 2026-09-20 | vòng 18 pha I: dựng Khách sạn · Nhà hàng · Khuyến mại, seed-v2 mở rộng, challenge + DECISIONS |
| 2026-09-20 | vòng 18 pha I: xong — dogfood 6 vai, gate I 5/5, nợ ghi ROADMAP §5, chuyển pha R |
| 2026-09-20 | chốt vòng 18 (pha R sổ sách: N/A go/pivot/kill) |
| 2026-09-20 | đóng vòng 18, mở vòng 19 |
| 2026-09-20 | vòng 19 pha V: CMS v2 vòng bền vững — khoá scope AC-80..AC-85 |
| 2026-09-20 | vòng 19 pha I: seed thêm 25 điểm để thử phân trang |
| 2026-09-20 | vòng 19 pha I: ARCHITECTURE khớp code (tuy-chon không lọc, Nốt không đổi version Tuyến) |
| 2026-09-20 | vòng 19 pha I: xong — dogfood 6 vai, gate I 5/5, nợ ghi ROADMAP §5, chuyển pha R |
| 2026-09-20 | chốt vòng 19 (pha R sổ sách: N/A go/pivot/kill) |
| 2026-09-20 | đóng vòng 19, mở vòng 20 |
| 2026-09-20 | vòng 20 pha V: xong — sửa giao diện CMS v2 theo bản thiết kế, scope khoá |
| 2026-09-20 | vòng 20 pha I: xong — khung/bảng/form CMS v2 theo gói otm, 3 phép kiểm không rò xanh, dogfood 6 vai, chuyển pha P |
| 2026-09-20 | vòng 20: đính chính số test backend 135 → 134 (đã truy nguyên) |
| 2026-09-20 | vòng 20 pha P1: xong — 3 subagent soi, test khoá không rò, sửa 2 lỗi hình thức, gate P1 8/8 |
| 2026-09-20 | vòng 20 pha P2: zip + RUNBOOK-vong20 (deploy lũy kế V17→V24), DEPLOY.md §6, chờ Authority chạy trên server |
| 2026-09-20 | vòng 20 pha P2: sửa ký tự thoát hỏng đường dẫn release-vong20 trong STATE/DEPLOY, chuẩn hoá xuống dòng DEPLOY.md |
| 2026-09-20 | vòng 20 pha P2: dogfood production 6 vai — 0 lỗi nặng, sửa 4 lỗi CSS, ghi backlog |
| 2026-09-21 | vòng 20 pha P2: verify production sau deploy lại web (menu không số, 4 sửa CSS, không rò) |
| 2026-09-21 | đóng vòng 20, mở vòng 21 |
| 2026-09-21 | vòng 21 pha V: xong — seed CMS v2 theo tài liệu OPEN TOUR (AC-91..95), scope khoá, chuyển pha I |
| 2026-09-21 | vòng 21 pha I: script seed CMS v2 theo tài liệu OPEN TOUR (44 bản ghi), thử ở local, sửa 3 lỗi thật |
| 2026-09-21 | vòng 21: sửa định dạng ô phán quyết challenge pha I |
| 2026-09-21 | đóng vòng 21, mở vòng 22 |
| 2026-09-22 | chốt pha V vòng 22 (CMS v2 khớp 100% bản thiết kế + upload); mở pha I, challenge PASS |
| 2026-09-22 | Vòng 22 dogfood đợt 1: ghi phát hiện + xử lý vào STATE.md, đẩy 2 mục ngoài scope vào ROADMAP.md backlog |
| 2026-09-22 | Vòng 22 dogfood đợt 2: sửa PERSONAS.md §2 dòng lỗi thời (Tour v2/Khách sạn/Nhà hàng/Khuyến mại đã có UI thật từ vòng 17-18, không còn 'ngoài phạm vi vòng 16'); ghi phát hiện breaker (bảo mật/hình thức nhẹ) + xác minh lại phát hiện rushed (chặn Back PASS, lỗi do phương pháp kiểm thử) vào STATE.md/ROADMAP.md |
| 2026-09-22 | Vòng 22 pha I xong — gate I 5/5: dogfood 2 đợt 6 vai, ba phép kiểm không rò xanh, 140 BE + 166 FE. Chuyển pha P |
| 2026-09-22 | Vòng 22 pha P (nửa đầu): cập nhật PRODUCTION-READY.md (Nhóm 2/3/4 mục 'mỗi vòng') + BACKWARD-COMPATIBILITY-CHECKLIST.md §3 (API nới upload, phá có chốt AC-83+nút Xoá) — spawn 3 subagent soi song song |
| 2026-09-22 | Vòng 22 hotfix: nút Menu hiện ra ở màn rộng do CSS đè nhau — sửa, dựng zip mới, cập nhật DEPLOY.md/STATE.md |
| 2026-09-22 | Vòng 22 pha R: cập nhật ROADMAP.md §1/§2 (trạng thái đóng vòng, đồng bộ AC-96..102), gấp 6 dòng dogfood đã xử vào archive/ledger |
| 2026-09-22 | đóng vòng 22, mở vòng 23 |
| 2026-09-29 | Vòng 23 pha V xong: web khách đọc CMS v2 (v2 thay thế v1) — AC-103..AC-107, 10 quyết định, ca biên + luồng, BC checklist V25, map v1↔v2 ở l23; gate.py V 22/22, scope khoá, Pha hiện tại: I |
| 2026-09-30 | Vòng 23 pha I: challenge pha I (FK chặng → bỏ), 6 quyết định pha I, ARCHITECTURE/BC checklist khớp code, script convert-v1-v2 (đã chạy thử local: 139 tạo, lần 2 0 tạo, verify 0 lệch, gỡ/convert lại sạch), ROADMAP backlog giá ngoại tệ |
| 2026-09-30 | Vòng 23 pha I xong: AC-103..106 chạy thật ở local, AC-107 local xanh (BE 148/148, FE 178/178, không rò otm, CSS web khách/admin-v2 diff 0), dogfood 2 đợt × 3 vai — 7 lỗi sửa ngay, phát hiện có sẵn từ UI/hạ tầng v1 ghi STATE + ROADMAP; 3 quyết định dogfood; gate.py I 5/5; Pha hiện tại: P |
| 2026-11-03 | đóng vòng 23, mở vòng 24 |
| 2026-11-03 | Vòng 24 pha V xong: ba menu mới CMS v2 (Booking · Đại lý · Cấu hình Đại lý) — AC-108..AC-114, 7 quyết định, ca biên + mô hình V26, prototype S31..S35, challenge PASS (1 FAIL vá); gate.py V 22/22, scope khoá, Pha hiện tại: I |
| 2026-11-03 | Vòng 24 pha I xong: Booking · Đại lý · Cấu hình Đại lý chạy thật ở local (BE 157/157, FE 192/192, không rò otm), dogfood 2 đợt × 3 vai — phát hiện đã sửa/ghi STATE + ROADMAP; 6 quyết định pha I/dogfood; prototype S35 tab dọc; gate.py I 5/5; Pha hiện tại: R |
| 2026-11-03 | Vòng 24 pha P1 xong: BC §3 rà đủ, PRODUCTION-READY mỗi vòng, 2 quyết định P1, backlog ROADMAP; gate.py P1 8/8; Pha hiện tại: P1 (chờ Authority xác nhận deploy) |
| 2026-11-03 | chốt vòng 24: pha P2 dời sang lượt deploy gộp 23+24+25 |
| 2026-11-03 | đóng vòng 24, mở vòng 25; vòng 25 pha V: bản đồ xe thay ảnh nền banner — AC-115..117, 3 quyết định, C59, prototype S1, challenge PASS, gate.py V 22/22; chờ Authority chốt prototype |
| 2026-11-03 | Vòng 25 pha I xong: bản đồ xe thay ảnh nền banner chạy thật ở local (FE 211/211, API không đổi, không rò otm), dogfood 2 đợt × 3 vai — 10 chỗ sửa, phát hiện còn lại ở ROADMAP; gate.py V 22/22, I 5/5; Pha hiện tại: R |
| 2026-11-03 | chốt vòng 25: pha P/deploy dời sang lượt gộp 23+24+25 |
| 2026-11-03 | đóng vòng 25, mở vòng 26 |
| 2026-11-05 | Chuẩn bị deploy gộp vòng 23+24+25: RUNBOOK-vong25, tick lại BC §3 + PRODUCTION-READY, gate.py P1 8/8; merge FF api/web vào main (chưa push) |
| 2026-11-09 | convert_v1_v2: tour v1 trùng tên có Bảng giá/Chặng/Tuyến riêng (hậu tố (2),(3)) — trước đây dùng chung của tour đầu nên sai giá + lịch trình |
| 2026-11-09 | Ghi nhận deploy gộp vòng 23+24+25 lên production + bài học convert tour trùng tên |
| 2026-11-09 | Vòng 26 pha V: dọn gọn chữ slide banner — AC-118..120, 3 quyết định, C60, prototype S1 với 5 slide giống production; gate.py V 22/22; chờ Authority duyệt prototype |
| 2026-11-15 | Vòng 26 pha V đổi hướng theo thiết kế BA (trang chu.pdf): banner ảnh nền + chữ gọn, khối bản đồ Hop-on dưới banner; AC-118..121; +16 token --color-map-* (gói hetuyen); prototype S1; gate.py V 22/22; chờ Authority duyệt |
| 2026-11-15 | Vòng 26 pha I xong: trang chủ theo thiết kế BA (banner ảnh nền + chữ gọn, khối bản đồ Hop-on dưới banner) chạy thật ở local, FE 221/221, dogfood 2 đợt × 3 vai — 15 chỗ sửa, phát hiện ngoài phạm vi ở ROADMAP; gate.py V 22/22, I 5/5; Pha hiện tại: R |
| 2026-11-16 | Đóng vòng 26, mở vòng 27: bù ảnh ngày lịch trình + ảnh điểm tham quan v1 → CMS v2 |
| 2026-11-16 | Vòng 27 pha V xong: bù ảnh ngày + ảnh điểm tham quan v1 → CMS v2 (AC-122..AC-126) |
| 2026-11-16 | Vòng 27 pha I xong: script bù ảnh ngày + ảnh điểm v1 → CMS v2 (AC-122..AC-126) |
| 2026-11-16 | Chốt vòng 27 (sổ sách R): ghi nợ chạy script bù ảnh trên production |
| 2026-11-16 | Đóng vòng 27, mở vòng 28 |
| 2026-11-16 | Vòng 28 pha V xong: Quản lý website › Slide banner CMS v2 (AC-127..AC-131) |
| 2026-11-17 | Vòng 28 pha I xong: Slide banner CMS v2 (AC-127..AC-131), gate I 5/5 |
| 2026-11-17 | Vòng 28 pha P1 xong: gate P1 8/8, V27 + đường lùi diễn tập, RUNBOOK + zip phát hành |
| 2026-11-17 | Vòng 28 P2: kiểm CMS v2 slide trên production bằng Chrome (chỉ đọc) |
| 2026-11-17 | Chốt vòng 28 (sổ sách R): đóng vòng khi gate P2 chưa qua, 4 mục (sau deploy) treo |
| 2026-11-17 | Đóng vòng 28, mở vòng 29 |
| 2026-11-21 | Đóng vòng 29, mở vòng 30 |
| 2026-11-21 | Vòng 30 pha V: đo CMS v2 production so bản thiết kế, chốt phạm vi, khoá scope |
| 2026-11-21 | Vòng 30 pha I xong: gate I 5/5, dogfood 2 đợt × 3 vai, chuyển pha P |
| 2026-11-21 | Vòng 30 pha P1 xong: gate P1 8/8, BC §3 + PRODUCTION-READY xanh, RUNBOOK-vong30 |
| 2026-11-21 | Sửa đường dẫn release trong RUNBOOK-vong30 |
| 2026-11-21 | Sửa đường dẫn release trong RUNBOOK-vong30 (nối lại dòng bị chẻ) |
| 2026-11-21 | Vòng 30 P2: deploy production xong (Authority), đo từ ngoài + dogfood chỉ đọc đạt, gate P2 còn mục treo |
| 2026-11-21 | Chốt vòng 30 (sổ sách R): đóng vòng khi gate P2 chưa qua, 4 mục (sau deploy) treo |
| 2026-11-21 | Đóng vòng 30, mở vòng 31: đối chiếu lại UI CMS v2 với bản thiết kế |
| 2026-11-21 | Vòng 31 pha V: ghi chốt phạm vi của Authority |
| 2026-11-21 | Vòng 31 pha V: đo lại CMS v2 so với thiết kế, chốt sửa L1–L13, khoá scope |
| 2026-11-21 | Vòng 31 pha I xong: gate I 5/5, dogfood 2 đợt × 3 vai, ghi phát hiện + backlog |
| 2026-11-22 | Chốt vòng 31 (sổ sách R): đóng vòng khi gate P2 chưa qua, nợ mang sang vòng sau |
| 2026-11-22 | Đóng vòng 31, mở vòng 32: đối chiếu lại UI CMS v2 với bản thiết kế sau deploy vòng 31 |
| 2026-11-22 | Vòng 32 pha V: ghi 4 lựa chọn phạm vi của Authority (tweak-pivot · production chỉ đọc · sửa cho khớp · V+I+P) |
| 2026-11-22 | Vòng 32 pha V: bảng đo UI CMS v2 vs thiết kế (M1–M7: thiếu chi tiết Booking + Đại lý, 5 lệch chữ) + Authority chốt phạm vi sửa |
| 2026-11-22 | Vòng 32 pha V xong: AC-141..AC-145 (chi tiết Booking + sổ thanh toán, chi tiết Đại lý, chữ M3–M7), challenge 5 câu (4 FAIL → vá), khoá scope, gate V 22/22 |
| 2026-11-22 | Vòng 32 pha I: V29 sổ thanh toán + ghi nhận thanh toán, chi tiết Booking + Đại lý, chữ M3–M7, test BE 6 + FE 12 |
| 2026-11-22 | Vòng 32 pha I xong: dogfood 2 đợt + lượt picky có dữ liệu, sửa 11 chỗ, ghi backlog, gate I 5/5 |
| 2026-11-22 | Vòng 32 P1: sửa dòng đường dẫn zip trong STATE |
| 2026-11-22 | Vòng 32 P2: ghi kết quả đo production sau deploy, chuyển STATE sang pha P2 |
| 2026-11-23 | Vòng 32 P2: đo UI production chỉ đọc qua Chrome, ghi phần chưa đo được |
| 2026-11-23 | Vòng 32: Authority bỏ gate P2, ghi nợ, chuyển pha R |
| 2026-11-23 | chốt vòng 32 |
| 2026-11-23 | đóng vòng 32, mở vòng 33 |
| 2026-11-23 | vệ sinh tài liệu vòng 33 — gấp 74 dòng STATE + 11 sổ EXPERIMENTS vào archive/ledger/, sửa ROADMAP §2 và ánh xạ design system |
