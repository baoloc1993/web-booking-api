package com.example.booking.v2;

import com.example.booking.opentour.dto.DestinationSummary;
import com.example.booking.opentour.dto.HeroSlideSummary;
import com.example.booking.tour.dto.TourDetail;
import com.example.booking.tour.dto.TourSummary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

// Vòng 23 (AC-103) — web khách đọc CMS v2. Lớp QUY ĐỔI v2 → đúng hình dạng DTO v1 (TourSummary/TourDetail/
// HeroSlideSummary/Destination*) để FE chỉ đổi đường dẫn gọi, giao diện không đổi (DECISIONS.md vòng 23).
// Chỉ Tour `da_xuat_ban`; Nháp/Ngừng bán → 404 như tour v1 bị xoá.
@Service
@Transactional(readOnly = true)
public class PublicTourV2Service {

    static final String XUAT_BAN = "da_xuat_ban";
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");
    // Dòng khoá lặp của script convert (`[V1:<uuid>]`) — dấu vết nội bộ, không cho khách thấy
    private static final Pattern KHOA_V1 = Pattern.compile("(?m)^\\s*\\[V1:[^\\]]*\\]\\s*$\\R?");
    private static final Pattern DAU = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    // Cờ điểm dừng: `quoc_gia` v2 là chữ, UI v1 cần mã ISO; không khớp → null (UI không vẽ cờ)
    private static final Map<String, String> MA_QUOC_GIA = Map.ofEntries(
            Map.entry("nhat ban", "JP"), Map.entry("japan", "JP"),
            Map.entry("viet nam", "VN"), Map.entry("vietnam", "VN"),
            Map.entry("han quoc", "KR"), Map.entry("korea", "KR"),
            Map.entry("trung quoc", "CN"), Map.entry("dai loan", "TW"),
            Map.entry("thai lan", "TH"), Map.entry("singapore", "SG"),
            Map.entry("my", "US"), Map.entry("hoa ky", "US"),
            Map.entry("phap", "FR"), Map.entry("uc", "AU"));

    // Tab vùng ở trang chủ là CAC_VUNG cố định của FE ("Châu Á"...) — gom quốc gia về châu lục, không khớp → "Châu Á"
    private static final Map<String, String> VUNG = Map.of("US", "Hoa Kỳ", "FR", "Châu Âu", "AU", "Châu Úc");

    private final TourV2Repository repo;
    private final SlideBannerService slideBanner;

    PublicTourV2Service(TourV2Repository repo, SlideBannerService slideBanner) {
        this.repo = repo;
        this.slideBanner = slideBanner;
    }

    // ---- danh sách / chi tiết ----

    // Cũ trước, mới sau — đúng thứ tự trang chủ v1 (thứ tự nhập); convert tạo theo thứ tự /api/tours nên lưới giữ nguyên
    public List<TourSummary> danhSach() {
        return xuatBan().reversed().stream().map(PublicTourV2Service::tomTat).toList();
    }

    public TourDetail chiTiet(UUID id) {
        var t = timXuatBan(id);
        var b = t.bangGia;
        var diemDung = diemDung(t).stream()
                .map(d -> new TourDetail.DiemDung(d.ten, maQuocGia(d.quocGia))).toList();
        var diemThamQuan = diemThamQuan(t).stream()
                .map(d -> new TourDetail.DiemThamQuan(d.ten, d.moTa, giaDiem(d.giaTu, d.giaDen), d.anhBiaUrl)).toList();
        var bangGia = t.bangGiaNds.stream()
                .map(x -> new TourDetail.MucBangGia(x.tieuDe, x.moTa == null ? "" : x.moTa, List.of(x.noiDung.split("\n"))))
                .toList();
        return new TourDetail(t.id, t.ten, t.ten, t.soNgay, t.soDem, diemKhoiHanh(t), t.diemThamGia, t.tanSuat, null,
                b == null ? null : BigDecimal.valueOf(b.giaNl), b == null ? null : BigDecimal.valueOf(b.giaTe),
                b == null ? null : BigDecimal.valueOf(b.giaEb),
                t.anhBiaUrl, t.anhBannerUrl, t.anhHanhTrinhUrl, t.linkYoutube, lichTrinh(t), diemThamQuan, diemDung, bangGia);
    }

    // ---- slide (vòng 28: đọc màn Slide banner, KHÔNG còn suy từ tour) + điểm đến (suy ra — v2 không có diem_den) ----

    public List<HeroSlideSummary> slides() {
        return slideBanner.congKhai();
    }

    public List<DestinationSummary> diemDen() {
        return gomDiemDen().values().stream().map(DiemDenGom::tomTat).toList();
    }

    public DiemDenV2Detail diemDenChiTiet(String slug) {
        var g = gomDiemDen().get(slug);
        if (g == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy điểm đến");
        var s = g.tomTat();
        return new DiemDenV2Detail(s.id(), s.thanhPho(), s.soTour(), s.vung(), s.anhUrl(), s.slug(), List.of(),
                g.tours.stream().map(PublicTourV2Service::tomTat).toList());
    }

    public record DiemDenV2Detail(UUID id, String thanhPho, String soTour, String vung, String anhUrl, String slug,
                                  List<String> noiDung, List<TourSummary> tours) {}

    // ---- dùng chung với đặt tour ----

    // Một "ngày" của UI v1 = nhóm chặng cùng `thu`, theo lần gặp `thu` đầu tiên trong thứ tự chặng của tour
    record Ngay(int thuTu, List<TourV2Chang> changs) {
        UUID id() { return changs.get(0).id; }
    }

    TourV2 timXuatBan(UUID id) {
        return repo.findById(id).filter(t -> XUAT_BAN.equals(t.trangThai))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy tour"));
    }

    static List<Ngay> nhomNgay(TourV2 t) {
        var theoThu = new LinkedHashMap<String, List<TourV2Chang>>();
        for (var c : changSapXep(t)) theoThu.computeIfAbsent(c.thu, k -> new ArrayList<>()).add(c);
        var kq = new ArrayList<Ngay>();
        for (var ds : theoThu.values()) kq.add(new Ngay(kq.size() + 1, ds));
        return kq;
    }

    // ---- nội bộ ----

    private List<TourV2> xuatBan() {
        return repo.findAllByOrderByTaoLucDesc().stream().filter(t -> XUAT_BAN.equals(t.trangThai)).toList();
    }

    private static TourSummary tomTat(TourV2 t) {
        return new TourSummary(t.id, t.ten, t.ten, t.soNgay, t.soDem, diemKhoiHanh(t), t.tanSuat, null,
                t.anhBiaUrl, t.anhBannerUrl, t.linkYoutube);
    }

    private static String diemKhoiHanh(TourV2 t) {
        return t.diemXuatPhat == null ? null : t.diemXuatPhat.ten;
    }

    // Cùng thứ tự với màn chi tiết CMS (TourV2Service.res): tuyến-trong-tour rồi chặng-trong-tuyến
    private static List<TourV2Chang> changSapXep(TourV2 t) {
        var idxTuyen = new HashMap<UUID, Integer>();
        for (int i = 0; i < t.tuyens.size(); i++) idxTuyen.put(t.tuyens.get(i).tuyen.id, i);
        var ds = new ArrayList<>(t.changs);
        ds.sort(Comparator.<TourV2Chang>comparingInt(c -> idxTuyen.getOrDefault(c.tuyenChang.tuyen.id, 999))
                .thenComparingInt(c -> c.tuyenChang.thuTu));
        return ds;
    }

    private static List<TourDetail.NgayLichTrinh> lichTrinh(TourV2 t) {
        return nhomNgay(t).stream().map(n -> {
            var dau = n.changs().get(0);
            var tieuDe = dau.tenOverride != null ? dau.tenOverride
                    : dau.tuyenChang.chang.diemDi.ten + " – " + dau.tuyenChang.chang.diemDen.ten;
            var anh = n.changs().stream().map(c -> c.anhBiaUrl).filter(Objects::nonNull).findFirst().orElse(null);
            var moc = n.changs().stream().flatMap(c -> c.mocGios.stream())
                    .map(m -> new TourDetail.MocGio(m.gio.format(HHMM), m.hoatDong, m.ghiChu)).toList();
            return new TourDetail.NgayLichTrinh(n.id(), n.thuTu(), tieuDe, anh, moc);
        }).toList();
    }

    // Điểm "tự suy từ lịch trình" + điểm thêm tay, khử trùng theo id — đúng cách màn CMS gom (TourV2Service.res)
    private static List<Diem> diemTuSuy(TourV2 t) {
        var kq = new LinkedHashMap<UUID, Diem>();
        for (var c : changSapXep(t)) {
            kq.putIfAbsent(c.tuyenChang.chang.diemDi.id, c.tuyenChang.chang.diemDi);
            kq.putIfAbsent(c.tuyenChang.chang.diemDen.id, c.tuyenChang.chang.diemDen);
        }
        return new ArrayList<>(kq.values());
    }

    private static List<Diem> diemThamQuan(TourV2 t) {
        return diemNhom(t, "du_lich");
    }

    private static List<Diem> diemDung(TourV2 t) {
        return diemNhom(t, "dung");
    }

    private static List<Diem> diemNhom(TourV2 t, String nhom) {
        var kq = new LinkedHashMap<UUID, Diem>();
        for (var d : diemTuSuy(t)) if (TourV2Service.hopNhom(nhom, d.loaiDiem)) kq.putIfAbsent(d.id, d);
        for (var x : t.diems) if (nhom.equals(x.nhom)) kq.putIfAbsent(x.diem.id, x.diem);
        return new ArrayList<>(kq.values());
    }

    // 0–0 KHÔNG hiện "Miễn phí": giá ngoại tệ của v1 ("1.300 yên") không quy được sang VND nên convert để 0–0;
    // hiện "Miễn phí" sẽ nói sai với khách (DECISIONS.md vòng 23 pha I)
    static String giaDiem(BigDecimal tu, BigDecimal den) {
        if (tu == null || den == null || (tu.signum() == 0 && den.signum() == 0)) return null;
        if (tu.compareTo(den) == 0) return tien(tu.longValue());
        return so(tu.longValue()) + " – " + tien(den.longValue());
    }

    static String tien(long vnd) {
        return so(vnd) + "đ";
    }

    private static String so(long v) {
        return String.format(Locale.ROOT, "%,d", v).replace(',', '.');
    }

    static String maQuocGia(String quocGia) {
        return quocGia == null ? null : MA_QUOC_GIA.get(boDau(quocGia));
    }

    static String moTaKhach(String moTa) {
        if (moTa == null) return "";
        return KHOA_V1.matcher(moTa).replaceAll("").strip();
    }

    static String slug(String s) {
        return boDau(s).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }

    private static String boDau(String s) {
        var n = Normalizer.normalize(s.trim().toLowerCase(Locale.ROOT).replace('đ', 'd'), Normalizer.Form.NFD);
        return DAU.matcher(n).replaceAll("");
    }

    private static final class DiemDenGom {
        final String slug;
        final String thanhPho;
        final String quocGia;
        String anh;
        String anhThamQuan;
        final LinkedHashSet<TourV2> tours = new LinkedHashSet<>();

        DiemDenGom(String slug, String thanhPho, String quocGia) {
            this.slug = slug; this.thanhPho = thanhPho; this.quocGia = quocGia;
        }

        DestinationSummary tomTat() {
            var ma = maQuocGia(quocGia);
            var vung = ma == null ? "Châu Á" : VUNG.getOrDefault(ma, "Châu Á");
            return new DestinationSummary(UUID.nameUUIDFromBytes(("v2-diem-den:" + slug).getBytes(StandardCharsets.UTF_8)),
                    thanhPho.toUpperCase(Locale.ROOT), "HIỆN CÓ " + tours.size() + " TOUR", vung, anh, slug);
        }
    }

    // Gom Điểm (mọi nhóm, cả tự suy) của tour đã xuất bản theo `thanh_pho`; nhiều tour nhất trước
    private LinkedHashMap<String, DiemDenGom> gomDiemDen() {
        var theoSlug = new LinkedHashMap<String, DiemDenGom>();
        for (var t : xuatBan()) {
            var diems = new ArrayList<>(diemTuSuy(t));
            for (var x : t.diems) diems.add(x.diem);
            if (t.diemXuatPhat != null) diems.add(t.diemXuatPhat);
            for (var d : diems) {
                var s = slug(d.thanhPho);
                if (s.isEmpty()) continue;
                var g = theoSlug.computeIfAbsent(s, k -> new DiemDenGom(k, d.thanhPho.trim(), d.quocGia));
                g.tours.add(t);
                if (d.anhBiaUrl == null) continue;
                if (!"tham_quan".equals(d.loaiDiem)) { if (g.anh == null) g.anh = d.anhBiaUrl; }
                else if (g.anhThamQuan == null) g.anhThamQuan = d.anhBiaUrl;
            }
        }
        // Ảnh điểm đến (dogfood vòng 23): ảnh Điểm kiểu thành phố → ảnh bìa tour đầu tiên đi qua → ảnh điểm tham quan.
        // Điểm tham quan xếp sau cùng: Điểm convert từ v1 mang thành phố = điểm khởi hành nên ảnh có thể là nơi khác.
        for (var g : theoSlug.values()) {
            if (g.anh == null) g.anh = g.tours.stream().map(t -> t.anhBiaUrl != null ? t.anhBiaUrl : t.anhBannerUrl)
                    .filter(Objects::nonNull).findFirst().orElse(g.anhThamQuan);
        }
        var ds = new ArrayList<>(theoSlug.values());
        ds.sort(Comparator.comparingInt((DiemDenGom g) -> -g.tours.size()));
        var kq = new LinkedHashMap<String, DiemDenGom>();
        for (var g : ds) kq.put(g.slug, g);
        return kq;
    }
}
