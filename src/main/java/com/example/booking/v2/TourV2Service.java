package com.example.booking.v2;

import com.example.booking.v2.TourDto.*;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

// CMS v2 (vòng 17, AC-70..74) — Tour v2. Một request lưu TRỌN wizard. Ô nào đã có dữ liệu thì phải hợp lệ dù đang
// lưu dở; chỉ khi chuyển sang `da_xuat_ban` mới bắt buộc đủ (DECISIONS.md vòng 17). Giá bán KHÔNG lưu — đọc qua bangGia.
@Service
@Transactional
class TourV2Service {

    private static final Pattern GIO = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private static final List<String> THU = List.of("t2", "t3", "t4", "t5", "t6", "t7", "cn");
    private static final Set<String> NHOM_DUNG = Set.of("don_tra", "trung_chuyen", "nghi", "an_uong");

    // Điểm loại `loai` có được đặt ở nhóm `nhom` của Tour không: du_lich chỉ nhận tham_quan; dung chỉ nhận 4 loại (Authority chốt, vòng 17)
    static boolean hopNhom(String nhom, String loai) {
        return "du_lich".equals(nhom) ? "tham_quan".equals(loai) : NHOM_DUNG.contains(loai);
    }
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");
    private static final Map<String, String> NHAN_TT = Map.of("nhap", "Nháp", "da_xuat_ban", "Đã xuất bản", "ngung_ban", "Ngừng bán");

    private final TourV2Repository repo;
    private final TuyenRepository tuyenRepo;
    private final DiemRepository diemRepo;
    private final BangGiaRepository bangGiaRepo;
    private final DichVuRepository dichVuRepo;
    private final LoaiXeRepository loaiXeRepo;
    private final KhachSanRepository khachSanRepo;
    private final NhaHangRepository nhaHangRepo;
    private final KhuyenMaiRepository khuyenMaiRepo;
    private final EntityManager em;

    TourV2Service(TourV2Repository repo, TuyenRepository tuyenRepo, DiemRepository diemRepo,
                  BangGiaRepository bangGiaRepo, DichVuRepository dichVuRepo, LoaiXeRepository loaiXeRepo,
                  KhachSanRepository khachSanRepo, NhaHangRepository nhaHangRepo, KhuyenMaiRepository khuyenMaiRepo,
                  EntityManager em) {
        this.em = em;
        this.khachSanRepo = khachSanRepo;
        this.nhaHangRepo = nhaHangRepo;
        this.khuyenMaiRepo = khuyenMaiRepo;
        this.repo = repo;
        this.tuyenRepo = tuyenRepo;
        this.diemRepo = diemRepo;
        this.bangGiaRepo = bangGiaRepo;
        this.dichVuRepo = dichVuRepo;
        this.loaiXeRepo = loaiXeRepo;
    }

    // ---- đọc ----

    @Transactional(readOnly = true)
    List<TourDong> danhSach() {
        return repo.findAllByOrderByTaoLucDesc().stream()
                .map(t -> new TourDong(t.id, t.ten, t.anhBiaUrl, t.tuyens.size(), t.soNgay, t.soDem, t.trangThai)).toList();
    }

    @Transactional(readOnly = true)
    TourRes chiTiet(UUID id) {
        return res(tim(id));
    }

    // ---- ghi ----

    TourRes themMoi(TourRequest req) {
        var t = new TourV2();
        gan(t, req);
        return luu(t);
    }

    TourRes capNhat(UUID id, TourRequest req) {
        var t = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("tour này"));
        V2Support.khoa(req.version(), t.version);
        // Toàn bộ dòng con bị thay mỗi lần lưu, cha có thể không "dơ" (chỉ đổi một mốc giờ) → ép tăng version
        V2Support.epTangPhienBan(em, t);
        gan(t, req);
        return luu(t);
    }

    // Tour chưa có đơn nào trỏ tới thì xoá được ngay; con đi theo (JPA cascade + FK ON DELETE CASCADE),
    // Tuyến/Chặng/Điểm/Bảng giá gốc không hề hấn. Vòng 18: còn Khuyến mại trỏ tới (chiều phụ thuộc ngược) → 409.
    void xoa(UUID id) {
        var t = repo.timVaKhoa(id).orElseThrow(() -> V2Support.khongTimThay("tour này"));
        // Vòng 23 (AC-105): đơn đặt trên tour này (bảng đơn v1, V25) → 409 thay vì 500 do FK; Ngừng bán vẫn đổi được
        var soDon = ((Number) em.createNativeQuery("select count(*) from yeu_cau_dat_tour_tuy_chinh where tour_v2_id = :id")
                .setParameter("id", id).getSingleResult()).longValue();
        V2Support.chanNeuDangDungKemTen(V2Support.liet(soDon, "đơn hàng"), "tour này", List.of());
        // Vòng 24: booking nhập tay ở CMS trỏ tới tour (booking từ đơn web đã nằm trong số đơn ở trên)
        var soBooking = ((Number) em.createNativeQuery("select count(*) from v2_booking where tour_v2_id = :id and don_hang_id is null")
                .setParameter("id", id).getSingleResult()).longValue();
        V2Support.chanNeuDangDungKemTen(V2Support.liet(soBooking, "booking"), "tour này", List.of());
        var khuyenMai = khuyenMaiRepo.dungTour(id);
        V2Support.chanNeuDangDungKemTen(V2Support.liet((long) khuyenMai.size(), "chương trình khuyến mại"), "tour này",
                KhuyenMaiService.tenGon(khuyenMai));
        V2Support.xoaCoFk(repo, t);
    }

    TourV2 tim(UUID id) {
        return repo.findById(id).orElseThrow(() -> V2Support.khongTimThay("tour này"));
    }

    private TourRes luu(TourV2 t) {
        try {
            return res(repo.saveAndFlush(t));
        } catch (DataIntegrityViolationException e) {
            var goc = String.valueOf(e.getMostSpecificCause().getMessage());
            if (goc.contains("v2_tour_ten_uq")) throw tenTrung(t.ten);
            throw V2Support.loi(HttpStatus.CONFLICT, "tuyenIds",
                    "Dữ liệu vừa được người khác sửa hoặc xoá (tuyến, điểm, bảng giá hay dịch vụ), tải lại trang rồi thử lại");
        } catch (ObjectOptimisticLockingFailureException e) {
            throw V2Support.lechPhienBan();
        }
    }

    private static ResponseStatusException tenTrung(String ten) {
        return V2Support.loi(HttpStatus.CONFLICT, "ten", "Tên tour \"" + ten + "\" đã có, hãy chọn tên khác");
    }

    // ---- kiểm + gán ----

    private record ChangDaKiem(TuyenChang tc, int idxTuyen, String thu, String ten, String anh, List<MocGioReq> moc, List<LocalTime> gios) {}

    private record AddonDaKiem(DichVu dv, BangGia bg) {}

    // Một dòng bảng nối add-on lưu trú đã kiểm: (khách sạn, phòng) hoặc (nhà hàng, món)
    private record LuuTruDaKiem(KhachSan ks, KhachSanPhong phong, NhaHang nh, NhaHangMon mon) {}

    private void gan(TourV2 t, TourRequest req) {
        // Toàn bộ kiểm tra chạy TRƯỚC khi gán field: query tự flush entity đang dirty (bài học dogfood vòng 15).
        V2Support.sach("ten", req.ten());
        var ten = req.ten().trim();
        if (ten.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "ten", "Tên tour là bắt buộc");
        boolean trung = t.id == null ? repo.existsByTenIgnoreCase(ten) : repo.existsByTenIgnoreCaseAndIdNot(ten, t.id);
        if (trung) throw tenTrung(ten);

        var trangThai = req.trangThai() == null ? "nhap" : req.trangThai();
        var xuatBan = "da_xuat_ban".equals(trangThai);

        var diemThamGia = chuoi("diemThamGia", req.diemThamGia());
        var moTa = chuoi("moTa", req.moTa());
        var anhHanhTrinh = anh("anhHanhTrinhUrl", req.anhHanhTrinhUrl());
        var anhBia = anh("anhBiaUrl", req.anhBiaUrl());
        var anhBanner = anh("anhBannerUrl", req.anhBannerUrl());
        var linkYoutube = url("linkYoutube", req.linkYoutube());
        var tanSuat = chuoi("tanSuat", req.tanSuat());

        var soNgay = nguyen("soNgay", req.soNgay(), 1, 60, "Số ngày");
        var soDem = nguyen("soDem", req.soDem(), 0, 60, "Số đêm");

        var cheDo = req.cheDoGio() == null ? "khung_gio" : req.cheDoGio();
        var gios = new ArrayList<LocalTime>();
        V2Support.khongNull("gios", req.gios());
        V2Support.khongNull("tuyenIds", req.tuyenIds());
        V2Support.khongNull("diemDuLichIds", req.diemDuLichIds());
        V2Support.khongNull("diemDungIds", req.diemDungIds());
        for (var g : req.gios() == null ? List.<String>of() : req.gios()) {
            var lt = gio("gios", g);
            if (gios.contains(lt)) throw V2Support.loi(HttpStatus.BAD_REQUEST, "gios", "Giờ " + lt.format(HHMM) + " đã có, không thêm hai lần");
            gios.add(lt);
        }
        gios.sort(Comparator.naturalOrder());
        var mocBatDau = V2Support.trimHoacNull(req.mocGioBatDau()) == null ? null : gio("mocGioBatDau", req.mocGioBatDau());
        var buoc = nguyen("buocNhayPhut", req.buocNhayPhut(), 5, 720, "Bước nhảy");
        if (mocBatDau == null && buoc != null && "moc_buoc".equals(cheDo)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "mocGioBatDau", "Nhập mốc giờ bắt đầu");
        }
        if (mocBatDau != null && buoc == null && "moc_buoc".equals(cheDo)) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, "buocNhayPhut", "Nhập bước nhảy (phút)");
        }

        Diem diemXuatPhat = null;
        if (req.diemXuatPhatId() != null) {
            diemXuatPhat = diemRepo.findById(req.diemXuatPhatId())
                    .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "diemXuatPhatId", "Điểm xuất phát không tồn tại, tải lại trang rồi thử lại"));
            if ("ngung".equals(diemXuatPhat.trangThai) && (t.diemXuatPhat == null || !t.diemXuatPhat.id.equals(diemXuatPhat.id))) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "diemXuatPhatId", "Điểm \"" + diemXuatPhat.ten + "\" đang ngừng hoạt động, hãy chọn điểm khác");
            }
        }

        // Ba ô dịch vụ → loại xe → bảng giá ràng nhau đúng lối vòng 15 (kiểm lại ở đây, không tin frontend)
        DichVu dichVu = null;
        LoaiXe loaiXe = null;
        BangGia bangGia = null;
        if (req.dichVuId() != null) {
            dichVu = dichVuRepo.findById(req.dichVuId())
                    .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "dichVuId", "Dịch vụ không tồn tại, tải lại trang rồi thử lại"));
            if ("ngung".equals(dichVu.trangThai) && (t.dichVu == null || !t.dichVu.id.equals(dichVu.id))) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "dichVuId", "Dịch vụ \"" + dichVu.ten + "\" đang ngừng hoạt động, hãy chọn dịch vụ khác");
            }
        }
        if (req.loaiXeId() != null) {
            if (dichVu == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "loaiXeId", "Chọn loại dịch vụ trước");
            loaiXe = loaiXeRepo.findById(req.loaiXeId())
                    .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "loaiXeId", "Loại xe không tồn tại, tải lại trang rồi thử lại"));
            if (!loaiXe.dichVu.id.equals(dichVu.id)) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "loaiXeId", "Loại xe \"" + loaiXe.ten + "\" không thuộc dịch vụ đã chọn");
            }
            if ("ngung".equals(loaiXe.trangThai) && (t.loaiXe == null || !t.loaiXe.id.equals(loaiXe.id))) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "loaiXeId", "Loại xe \"" + loaiXe.ten + "\" đang ngừng hoạt động, hãy chọn loại xe khác");
            }
        }
        if (req.bangGiaId() != null) {
            if (dichVu == null || loaiXe == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "bangGiaId", "Chọn loại dịch vụ và loại xe trước");
            bangGia = bangGiaRepo.findById(req.bangGiaId())
                    .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "bangGiaId", "Bảng giá không tồn tại, tải lại trang rồi thử lại"));
            if (!bangGia.dichVu.id.equals(dichVu.id) || !bangGia.loaiXe.id.equals(loaiXe.id)) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "bangGiaId", "Bảng giá \"" + bangGia.ten + "\" không khớp dịch vụ và loại xe đã chọn");
            }
            if ("ngung".equals(bangGia.trangThai) && (t.bangGia == null || !t.bangGia.id.equals(bangGia.id))) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "bangGiaId", "Bảng giá \"" + bangGia.ten + "\" đang ngừng hoạt động, hãy chọn bảng giá khác");
            }
        }

        long phuThu = req.phuThuPhongDon() == null ? 0 : V2Support.giaHopLe("phuThuPhongDon", req.phuThuPhongDon(), 0);

        // Tuyến: thứ tự trong danh sách = thứ tự trong tour. Tuyến ngừng chỉ bị chặn khi THÊM mới.
        var dangCoTuyen = new HashSet<UUID>();
        for (var tt : t.tuyens) dangCoTuyen.add(tt.tuyen.id);
        var tuyens = new ArrayList<Tuyen>();
        var tuyenTheoId = new HashMap<UUID, Tuyen>();
        for (var tid : req.tuyenIds() == null ? List.<UUID>of() : req.tuyenIds()) {
            if (tid == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "tuyenIds", "Tuyến không hợp lệ");
            if (tuyenTheoId.containsKey(tid)) throw V2Support.loi(HttpStatus.BAD_REQUEST, "tuyenIds", "Một tuyến không được vào cùng một tour hai lần");
            var tuyen = tuyenRepo.findById(tid)
                    .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, "tuyenIds", "Có tuyến không tồn tại, tải lại trang rồi thử lại"));
            if ("ngung".equals(tuyen.trangThai) && !dangCoTuyen.contains(tid)) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, "tuyenIds", "Tuyến \"" + tuyen.ten + "\" đang ngừng hoạt động, hãy chọn tuyến khác");
            }
            tuyens.add(tuyen);
            tuyenTheoId.put(tid, tuyen);
        }

        // Chặng trong lịch trình: phân giải (tuyến, chặng) → dòng TuyenChang; xếp theo tuyến trong tour rồi chặng trong tuyến
        V2Support.khongNull("changs", req.changs());
        V2Support.khongNull("bangGiaNoiDung", req.bangGiaNoiDung());
        V2Support.khongNull("addons", req.addons());
        for (int i0 = 0; req.changs() != null && i0 < req.changs().size(); i0++) V2Support.khongNull("changs[" + i0 + "].mocGios", req.changs().get(i0).mocGios());
        var changReq = req.changs() == null ? List.<ChangReq>of() : req.changs();
        var daCoChang = new HashSet<String>();
        var changKiem = new ArrayList<ChangDaKiem>();
        for (int i = 0; i < changReq.size(); i++) {
            var c = changReq.get(i);
            var p = "changs[" + i + "].";
            var tuyen = tuyenTheoId.get(c.tuyenId());
            if (tuyen == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "tuyenId", "Chặng thuộc một tuyến chưa được chọn vào tour");
            if (!daCoChang.add(c.tuyenId() + "/" + c.changId())) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "changId", "Chặng này đã có trong lịch trình của tuyến, không thêm hai lần");
            }
            var tc = tuyen.changs.stream().filter(x -> x.chang.id.equals(c.changId())).findFirst()
                    .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, p + "changId", "Chặng không thuộc tuyến \"" + tuyen.ten + "\", tải lại trang rồi thử lại"));
            var thu = c.thu().trim().toLowerCase();
            if (!THU.contains(thu)) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "thu", "Thứ không hợp lệ (T2 đến CN)");
            V2Support.sach(p + "tenOverride", c.tenOverride());
            var mocs = new ArrayList<MocGioReq>();
            var mocGio = new ArrayList<LocalTime>();
            var dsMoc = c.mocGios() == null ? List.<MocGioReq>of() : c.mocGios();
            for (int j = 0; j < dsMoc.size(); j++) {
                var m = dsMoc.get(j);
                var pm = p + "mocGios[" + j + "].";
                mocGio.add(gio(pm + "gio", m.gio()));
                V2Support.sach(pm + "hoatDong", m.hoatDong());
                V2Support.sach(pm + "ghiChu", m.ghiChu());
                if (m.hoatDong().isBlank()) throw V2Support.loi(HttpStatus.BAD_REQUEST, pm + "hoatDong", "Nội dung hoạt động là bắt buộc");
                mocs.add(m);
            }
            changKiem.add(new ChangDaKiem(tc, tuyens.indexOf(tuyen), thu, V2Support.trimHoacNull(c.tenOverride()),
                    anh(p + "anhBiaUrl", c.anhBiaUrl()), mocs, mocGio));
        }
        changKiem.sort(Comparator.<ChangDaKiem>comparingInt(x -> x.idxTuyen()).thenComparingInt(x -> x.tc().thuTu));

        var diemDuLich = diemChon("diemDuLichIds", req.diemDuLichIds(), "du_lich", t);
        var diemDung = diemChon("diemDungIds", req.diemDungIds(), "dung", t);

        var noiDung = new ArrayList<BangGiaNDReq>();
        var dsNd = req.bangGiaNoiDung() == null ? List.<BangGiaNDReq>of() : req.bangGiaNoiDung();
        for (int i = 0; i < dsNd.size(); i++) {
            var n = dsNd.get(i);
            var p = "bangGiaNoiDung[" + i + "].";
            V2Support.sach(p + "tieuDe", n.tieuDe());
            V2Support.sach(p + "moTa", n.moTa());
            V2Support.sach(p + "noiDung", n.noiDung());
            if (n.tieuDe().isBlank()) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "tieuDe", "Tiêu đề là bắt buộc");
            if (n.noiDung().isBlank()) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "noiDung", "Nội dung là bắt buộc");
            noiDung.add(n);
        }

        var addons = new ArrayList<AddonDaKiem>();
        var daCoAddon = new HashSet<UUID>();
        var dsAddon = req.addons() == null ? List.<AddonReq>of() : req.addons();
        for (int i = 0; i < dsAddon.size(); i++) {
            var a = dsAddon.get(i);
            var p = "addons[" + i + "].";
            if (!daCoAddon.add(a.dichVuId())) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "dichVuId", "Một dịch vụ chỉ làm add-on một lần");
            var dv = dichVuRepo.findById(a.dichVuId())
                    .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, p + "dichVuId", "Dịch vụ không tồn tại, tải lại trang rồi thử lại"));
            if (a.bangGiaId() == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "bangGiaId", "Chọn bảng giá cho dịch vụ \"" + dv.ten + "\"");
            var bg = bangGiaRepo.findById(a.bangGiaId())
                    .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, p + "bangGiaId", "Bảng giá không tồn tại, tải lại trang rồi thử lại"));
            if ("ngung".equals(bg.trangThai) && t.addons.stream().noneMatch(x -> x.bangGia.id.equals(bg.id))) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "bangGiaId", "Bảng giá \"" + bg.ten + "\" đang ngừng hoạt động, hãy chọn bảng giá khác");
            }
            if (!bg.dichVu.id.equals(dv.id)) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "bangGiaId", "Bảng giá \"" + bg.ten + "\" không thuộc dịch vụ \"" + dv.ten + "\"");
            }
            addons.add(new AddonDaKiem(dv, bg));
        }

        // Vòng 18: add-on khách sạn/nhà hàng. null = giữ nguyên (client cũ không gửi mảng này không làm mất dữ liệu)
        var luuTrus = luuTruDaKiem(t, req.addonLuuTru());

        if (xuatBan) {
            if (diemXuatPhat == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "diemXuatPhatId", "Chọn điểm xuất phát trước khi xuất bản");
            if (soNgay == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "soNgay", "Nhập số ngày trước khi xuất bản");
            if (soDem == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "soDem", "Nhập số đêm trước khi xuất bản");
            if (tanSuat == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "tanSuat", "Nhập tần suất khởi hành trước khi xuất bản");
            if ("khung_gio".equals(cheDo) && gios.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "gios", "Thêm ít nhất một khung giờ trước khi xuất bản");
            if ("moc_buoc".equals(cheDo) && (mocBatDau == null || buoc == null)) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, mocBatDau == null ? "mocGioBatDau" : "buocNhayPhut", "Nhập mốc giờ và bước nhảy trước khi xuất bản");
            }
            if (tuyens.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, "tuyenIds", "Chọn ít nhất một tuyến trước khi xuất bản");
            if (dichVu == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "dichVuId", "Chọn loại dịch vụ trước khi xuất bản");
            if (loaiXe == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "loaiXeId", "Chọn loại xe trước khi xuất bản");
            if (bangGia == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, "bangGiaId", "Chọn bảng giá trước khi xuất bản");
        }

        // ---- gán (mọi kiểm tra đã qua) ----
        t.ten = ten;
        t.diemXuatPhat = diemXuatPhat;
        t.diemThamGia = diemThamGia;
        t.moTa = moTa;
        t.anhHanhTrinhUrl = anhHanhTrinh;
        t.anhBiaUrl = anhBia;
        t.anhBannerUrl = anhBanner;
        t.linkYoutube = linkYoutube;
        t.soNgay = soNgay;
        t.soDem = soDem;
        t.tanSuat = tanSuat;
        t.cheDoGio = cheDo;
        t.mocGioBatDau = mocBatDau;
        t.buocNhayPhut = buoc;
        t.dichVu = dichVu;
        t.loaiXe = loaiXe;
        t.bangGia = bangGia;
        t.phuThuPhongDon = phuThu;
        t.trangThai = trangThai;

        // Thay toàn bộ dòng con. UNIQUE của bảng con hoãn tới commit nên INSERT-trước-DELETE của Hibernate không vướng.
        t.gios.clear();
        for (int i = 0; i < gios.size(); i++) {
            var g = new TourV2Gio();
            g.tour = t; g.gio = gios.get(i); g.thuTu = i + 1;
            t.gios.add(g);
        }
        t.tuyens.clear();
        for (int i = 0; i < tuyens.size(); i++) {
            var x = new TourV2Tuyen();
            x.tour = t; x.tuyen = tuyens.get(i); x.thuTu = i + 1;
            t.tuyens.add(x);
        }
        t.changs.clear();
        for (int i = 0; i < changKiem.size(); i++) {
            var k = changKiem.get(i);
            var c = new TourV2Chang();
            c.tour = t; c.tuyenChang = k.tc(); c.thu = k.thu(); c.tenOverride = k.ten(); c.anhBiaUrl = k.anh(); c.thuTu = i + 1;
            for (int j = 0; j < k.moc().size(); j++) {
                var m = new TourV2MocGio();
                m.tourChang = c; m.gio = k.gios().get(j); m.hoatDong = k.moc().get(j).hoatDong().trim();
                m.ghiChu = V2Support.trimHoacNull(k.moc().get(j).ghiChu()); m.thuTu = j + 1;
                c.mocGios.add(m);
            }
            t.changs.add(c);
        }
        t.diems.clear();
        int td = 0;
        for (var d : diemDuLich) t.diems.add(dongDiem(t, d, "du_lich", ++td));
        for (var d : diemDung) t.diems.add(dongDiem(t, d, "dung", ++td));
        t.bangGiaNds.clear();
        for (int i = 0; i < noiDung.size(); i++) {
            var x = new TourV2BangGiaND();
            x.tour = t; x.tieuDe = noiDung.get(i).tieuDe().trim(); x.moTa = V2Support.trimHoacNull(noiDung.get(i).moTa());
            x.noiDung = noiDung.get(i).noiDung().trim(); x.thuTu = i + 1;
            t.bangGiaNds.add(x);
        }
        t.addons.clear();
        for (var a : addons) {
            var x = new TourV2Addon();
            x.tour = t; x.dichVu = a.dv(); x.bangGia = a.bg();
            t.addons.add(x);
        }
        if (luuTrus != null) {
            t.luuTrus.clear();
            for (var l : luuTrus) {
                var x = new TourV2LuuTru();
                x.tour = t; x.khachSan = l.ks(); x.khachSanPhong = l.phong(); x.nhaHang = l.nh(); x.nhaHangMon = l.mon();
                t.luuTrus.add(x);
            }
        }
    }

    // Trả null khi request không gửi mảng (giữ nguyên). Ngược lại kiểm từng dòng: đúng một loại, dòng con thuộc đúng cha,
    // bản ghi phải tồn tại và không Ngừng (trừ khi tour ĐÃ chọn nó từ trước — sửa tour cũ vẫn giữ được giá trị hiện tại).
    private List<LuuTruDaKiem> luuTruDaKiem(TourV2 t, List<KhoDto.AddonLuuTruReq> ds) {
        if (ds == null) return null;
        V2Support.khongNull("addonLuuTru", ds);
        var kq = new ArrayList<LuuTruDaKiem>();
        var daCoKs = new HashSet<UUID>();
        var daCoNh = new HashSet<UUID>();
        for (int i = 0; i < ds.size(); i++) {
            var a = ds.get(i);
            var p = "addonLuuTru[" + i + "].";
            boolean laKs = a.khachSanId() != null, laNh = a.nhaHangId() != null;
            if (laKs == laNh) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "khachSanId", "Mỗi add-on là một khách sạn hoặc một nhà hàng");
            if (laKs) {
                if (a.phongId() == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "phongId", "Chọn loại phòng của khách sạn");
                if (!daCoKs.add(a.khachSanId())) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "khachSanId", "Một khách sạn chỉ làm add-on một lần");
                var ks = khachSanRepo.findById(a.khachSanId())
                        .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, p + "khachSanId", "Khách sạn không tồn tại, tải lại trang rồi thử lại"));
                var phong = ks.phongs.stream().filter(x -> x.id.equals(a.phongId())).findFirst()
                        .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, p + "phongId", "Loại phòng không thuộc khách sạn \"" + ks.ten + "\""));
                boolean daChon = t.luuTrus.stream().anyMatch(x -> x.khachSan != null && x.khachSan.id.equals(ks.id));
                if ("ngung".equals(ks.trangThai) && !daChon) {
                    throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "khachSanId", "Khách sạn \"" + ks.ten + "\" đang ngừng hoạt động, hãy chọn khách sạn khác");
                }
                kq.add(new LuuTruDaKiem(ks, phong, null, null));
            } else {
                var monIds = a.monIds() == null ? List.<UUID>of() : a.monIds();
                V2Support.khongNull(p + "monIds", monIds);
                if (monIds.isEmpty()) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "monIds", "Chọn ít nhất một món/set");
                if (!daCoNh.add(a.nhaHangId())) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "nhaHangId", "Một nhà hàng chỉ làm add-on một lần");
                var nh = nhaHangRepo.findById(a.nhaHangId())
                        .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, p + "nhaHangId", "Nhà hàng không tồn tại, tải lại trang rồi thử lại"));
                boolean daChon = t.luuTrus.stream().anyMatch(x -> x.nhaHang != null && x.nhaHang.id.equals(nh.id));
                if ("ngung".equals(nh.trangThai) && !daChon) {
                    throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "nhaHangId", "Nhà hàng \"" + nh.ten + "\" đang ngừng hoạt động, hãy chọn nhà hàng khác");
                }
                if (new HashSet<>(monIds).size() != monIds.size()) throw V2Support.loi(HttpStatus.BAD_REQUEST, p + "monIds", "Một món không được chọn hai lần");
                for (var mid : monIds) {
                    var mon = nh.mons.stream().filter(x -> x.id.equals(mid)).findFirst()
                            .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, p + "monIds", "Món không thuộc nhà hàng \"" + nh.ten + "\""));
                    kq.add(new LuuTruDaKiem(null, null, nh, mon));
                }
            }
        }
        return kq;
    }

    private static TourV2Diem dongDiem(TourV2 t, Diem d, String nhom, int thuTu) {
        var x = new TourV2Diem();
        x.tour = t; x.diem = d; x.nhom = nhom; x.thuTu = thuTu;
        return x;
    }

    // Điểm người nhập chọn THÊM bằng tay. Nhóm du_lich chỉ nhận tham_quan; nhóm dung chỉ nhận 4 loại (Authority chốt).
    private List<Diem> diemChon(String truong, List<UUID> ids, String nhom, TourV2 t) {
        var kq = new ArrayList<Diem>();
        var thay = new HashSet<UUID>();
        for (var did : ids == null ? List.<UUID>of() : ids) {
            if (did == null) throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, "Điểm không hợp lệ");
            if (!thay.add(did)) throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, "Một điểm không được chọn hai lần");
            var d = diemRepo.findById(did)
                    .orElseThrow(() -> V2Support.loi(HttpStatus.BAD_REQUEST, truong, "Có điểm không tồn tại, tải lại trang rồi thử lại"));
            boolean dungNhom = hopNhom(nhom, d.loaiDiem);
            if (!dungNhom) throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, "Điểm \"" + d.ten + "\" không thuộc nhóm này");
            boolean daCo = t.diems.stream().anyMatch(x -> x.diem.id.equals(did) && x.nhom.equals(nhom));
            if ("ngung".equals(d.trangThai) && !daCo) {
                throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, "Điểm \"" + d.ten + "\" đang ngừng hoạt động, hãy chọn điểm khác");
            }
            kq.add(d);
        }
        return kq;
    }

    private static String chuoi(String truong, String v) {
        V2Support.sach(truong, v);
        return V2Support.trimHoacNull(v);
    }

    // Ảnh của Tour: URL http(s) ngoài hoặc đường dẫn nội bộ /uploads/... phải trỏ file đã upload thật (vòng 19, AC-82d)
    private static String anh(String truong, String v) {
        return V2Support.anhHopLe(truong, v, true);
    }

    // Chỉ nhận http(s):// (AC-71). Không kiểm file có tồn tại thật (cùng quyết định vòng 14).
    private static String url(String truong, String v) {
        V2Support.sach(truong, v);
        var u = V2Support.trimHoacNull(v);
        if (u == null) return null;
        try {
            var uri = new URI(u);
            var scheme = uri.getScheme();
            if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https")) || uri.getHost() == null) {
                throw new IllegalArgumentException();
            }
        } catch (Exception e) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, "Đường dẫn phải bắt đầu bằng http:// hoặc https://");
        }
        return u;
    }

    private static Integer nguyen(String truong, BigDecimal v, int min, int max, String nhan) {
        if (v == null) return null;
        if (v.stripTrailingZeros().scale() > 0) throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, nhan + " phải là số nguyên");
        if (v.compareTo(BigDecimal.valueOf(min)) < 0 || v.compareTo(BigDecimal.valueOf(max)) > 0) {
            throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, nhan + " phải từ " + min + " đến " + max);
        }
        return v.intValueExact();
    }

    private static LocalTime gio(String truong, String v) {
        V2Support.sach(truong, v);
        var s = v == null ? "" : v.trim();
        if (!GIO.matcher(s).matches()) throw V2Support.loi(HttpStatus.BAD_REQUEST, truong, "Giờ phải có dạng HH:MM (00:00 đến 23:59)");
        return LocalTime.parse(s);
    }

    // ---- ánh xạ ra response ----

    // Chế độ Mốc + Bước nhảy: tự sinh danh sách giờ từ mốc cho tới hết ngày, trần 24 giờ (AC-73a)
    static List<String> gioKhoiHanh(TourV2 t) {
        var kq = new ArrayList<String>();
        if ("moc_buoc".equals(t.cheDoGio)) {
            if (t.mocGioBatDau == null || t.buocNhayPhut == null) return kq;
            var g = t.mocGioBatDau;
            while (kq.size() < 24) {
                kq.add(g.format(HHMM));
                var tiep = g.plusMinutes(t.buocNhayPhut);
                if (tiep.isBefore(g)) break;   // qua nửa đêm: cắt ở 23:59
                g = tiep;
            }
        } else {
            t.gios.stream().map(x -> x.gio).sorted().forEach(x -> kq.add(x.format(HHMM)));
        }
        return kq;
    }

    // Gộp nhiều nguồn tour (khử trùng), nêu tối đa 5 tên kèm trạng thái, phần còn lại rút thành "và N tour khác"
    @SafeVarargs
    static List<String> tenGon(List<TourV2>... nguon) {
        var gop = new LinkedHashMap<UUID, TourV2>();
        for (var ds : nguon) for (var t : ds) gop.putIfAbsent(t.id, t);
        var ten = new ArrayList<>(tenKemTrangThai(new ArrayList<>(gop.values())));
        if (ten.size() <= 5) return ten;
        var kq = new ArrayList<>(ten.subList(0, 5));
        kq.add("và " + (ten.size() - 5) + " tour khác");
        return kq;
    }

    static List<String> tenKemTrangThai(List<TourV2> ds) {
        return ds.stream().map(x -> x.ten + " · " + NHAN_TT.getOrDefault(x.trangThai, x.trangThai)).toList();
    }

    private TourRes res(TourV2 t) {
        var tuyens = new ArrayList<TuyenTrongTour>();
        var idxTuyen = new HashMap<UUID, Integer>();
        long tongNl = 0, tongTe = 0, tongEb = 0;
        for (var tt : t.tuyens) {
            var ty = tt.tuyen;
            long nl = ty.dieuChinhGia, te = ty.dieuChinhGia, eb = ty.dieuChinhGia;
            for (var tc : ty.changs) {
                nl += tc.chang.bangGia.giaNl;
                te += tc.chang.bangGia.giaTe;
                eb += tc.chang.bangGia.giaEb;
            }
            tuyens.add(new TuyenTrongTour(ty.id, ty.ten, ty.mau, ty.trangThai, ty.changs.size(), nl, te, eb));
            idxTuyen.put(ty.id, tuyens.size() - 1);
            tongNl += nl; tongTe += te; tongEb += eb;
        }

        // thứ tự đọc theo tuyến-trong-tour rồi chặng-trong-tuyến: đổi thứ tự chặng ở Tuyến thì tour đổi theo
        var changSapXep = new ArrayList<>(t.changs);
        changSapXep.sort(Comparator.<TourV2Chang>comparingInt(c -> idxTuyen.getOrDefault(c.tuyenChang.tuyen.id, 999))
                .thenComparingInt(c -> c.tuyenChang.thuTu));
        var changs = new ArrayList<ChangTrongTour>();
        var tuDong = new LinkedHashMap<UUID, Diem>();
        for (var c : changSapXep) {
            var g = c.tuyenChang.chang;
            var ty = c.tuyenChang.tuyen;
            changs.add(new ChangTrongTour(ty.id, ty.ten, ty.mau, g.id, g.ten, g.trangThai, c.thu, c.tenOverride, c.anhBiaUrl,
                    g.diemDi.id, g.diemDi.ten, g.diemDen.id, g.diemDen.ten,
                    c.mocGios.stream().map(m -> new MocGioRes(m.gio.format(HHMM), m.hoatDong, m.ghiChu)).toList()));
            tuDong.putIfAbsent(g.diemDi.id, g.diemDi);
            tuDong.putIfAbsent(g.diemDen.id, g.diemDen);
        }

        var duLich = new ArrayList<DiemTrongTour>();
        var dung = new ArrayList<DiemTrongTour>();
        var daCo = new HashSet<UUID>();
        for (var d : tuDong.values()) {   // điểm "tự động từ Lịch trình" — không lưu, khử trùng theo id, ưu tiên nhãn tự động
            if ("tham_quan".equals(d.loaiDiem)) { duLich.add(diem(d, true)); daCo.add(d.id); }
            else if (NHOM_DUNG.contains(d.loaiDiem)) { dung.add(diem(d, true)); daCo.add(d.id); }
        }
        for (var x : t.diems) {
            if (daCo.contains(x.diem.id)) continue;
            ("du_lich".equals(x.nhom) ? duLich : dung).add(diem(x.diem, false));
        }

        var addons = t.addons.stream().map(a -> new AddonRes(a.dichVu.id, a.dichVu.ten, a.dichVu.trangThai, a.bangGia.id,
                a.bangGia.ten, a.bangGia.trangThai, a.bangGia.giaNl, a.bangGia.giaTe, a.bangGia.giaEb))
                .sorted(Comparator.comparing(AddonRes::dichVuTen)).toList();
        var b = t.bangGia;
        return new TourRes(t.id, t.ten, t.diemXuatPhat == null ? null : new ThamChieu(t.diemXuatPhat.id, t.diemXuatPhat.ten, t.diemXuatPhat.trangThai),
                t.diemThamGia, t.moTa, t.anhHanhTrinhUrl, t.anhBiaUrl, t.anhBannerUrl, t.linkYoutube, t.soNgay, t.soDem, t.tanSuat,
                t.cheDoGio, t.mocGioBatDau == null ? null : t.mocGioBatDau.format(HHMM), t.buocNhayPhut,
                t.gios.stream().map(x -> x.gio).sorted().map(x -> x.format(HHMM)).toList(), gioKhoiHanh(t),
                b == null ? null : new GiaBan(b.id, b.ten, b.trangThai, b.giaNl, b.giaTe, b.giaEb),
                t.dichVu == null ? null : new ThamChieu(t.dichVu.id, t.dichVu.ten, t.dichVu.trangThai),
                t.loaiXe == null ? null : new ThamChieu(t.loaiXe.id, t.loaiXe.ten, t.loaiXe.trangThai),
                t.phuThuPhongDon, t.trangThai, tuyens, tongNl, tongTe, tongEb, changs, duLich, dung,
                t.bangGiaNds.stream().map(x -> new BangGiaNDRes(x.tieuDe, x.moTa, x.noiDung)).toList(), addons, addonLuuTru(t), t.version);
    }

    // Gom dòng bảng nối thành từng khách sạn (một phòng) / từng nhà hàng (nhiều món), khách sạn trước, cùng loại xếp theo tên.
    // Giá đọc thẳng từ dòng phòng/món — không lưu bản sao ở bảng nối (giá sống ở một nơi).
    private static List<KhoDto.AddonLuuTruRes> addonLuuTru(TourV2 t) {
        var kq = new ArrayList<KhoDto.AddonLuuTruRes>();
        t.luuTrus.stream().filter(l -> l.khachSan != null)
                .sorted(Comparator.comparing((TourV2LuuTru l) -> l.khachSan.ten.toLowerCase()))
                .forEach(l -> kq.add(new KhoDto.AddonLuuTruRes("khach_san", l.khachSan.id, l.khachSan.ten, l.khachSan.trangThai,
                        l.khachSanPhong.id, l.khachSanPhong.ten, l.khachSanPhong.sucChua, l.khachSanPhong.giaDem, List.of())));
        var theoNh = new LinkedHashMap<UUID, List<TourV2LuuTru>>();
        t.luuTrus.stream().filter(l -> l.nhaHang != null)
                .sorted(Comparator.comparing((TourV2LuuTru l) -> l.nhaHang.ten.toLowerCase()))
                .forEach(l -> theoNh.computeIfAbsent(l.nhaHang.id, k -> new ArrayList<>()).add(l));
        theoNh.values().forEach(ls -> {
            var nh = ls.get(0).nhaHang;
            kq.add(new KhoDto.AddonLuuTruRes("nha_hang", nh.id, nh.ten, nh.trangThai, null, null, null, null,
                    ls.stream().map(l -> new KhoDto.MonAddonRes(l.nhaHangMon.id, l.nhaHangMon.ten, l.nhaHangMon.gia))
                            .sorted(Comparator.comparing(KhoDto.MonAddonRes::ten)).toList()));
        });
        return kq;
    }

    private static DiemTrongTour diem(Diem d, boolean tuDong) {
        return new DiemTrongTour(d.id, d.ten, d.loaiDiem, d.trangThai, tuDong);
    }
}
