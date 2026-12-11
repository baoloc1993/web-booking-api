-- Vòng 13 — "Tùy chỉnh tour" (bản demo tạm, chỉ chọn khoảng ngày): khách chọn "điểm kết
-- thúc" (ngày cuối cùng tham gia) trong lịch trình N-ngày của tour, không bắt buộc đi hết
-- cả tour. Giá tính lại theo tỷ lệ số ngày thực đi (context/PRD.md AC-53,
-- context/ARCHITECTURE.md §6, DECISIONS.md 2026-09-14).
--
-- ADDITIVE-FIRST: chỉ THÊM 1 cột nullable. KHÔNG backfill — NULL nghĩa là "đi hết tour"
-- (giữ hành vi CŨ cho mọi bản ghi cũ và client cũ chưa gửi field mới, không cần UPDATE
-- dữ liệu hiện có). DonHang đọc field này QUA FK sang YeuCauDatTourTuyChinh (cùng pattern
-- breakdown 3 loại khách vòng 11) — không cần đụng bảng don_hang.

ALTER TABLE yeu_cau_dat_tour_tuy_chinh ADD COLUMN ngay_ket_thuc_id UUID REFERENCES ngay_lich_trinh(id);

-- ══════════════════════════════════════════════════════════════════════════════
-- ⬇ ĐƯỜNG XUỐNG (down) — chạy tay nếu rollback (DEPLOY.md §5). Cột thêm mới an toàn để
--   lại (code cũ bỏ qua field lạ, NULL = hành vi cũ):
--
--   ALTER TABLE yeu_cau_dat_tour_tuy_chinh DROP COLUMN ngay_ket_thuc_id;
-- ══════════════════════════════════════════════════════════════════════════════
