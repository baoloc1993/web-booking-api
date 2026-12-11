package com.example.booking.v2;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * CMS v2 vòng 16 (AC-65..AC-69) — Tuyến & Nốt, Postgres thật, Basic Auth thật.
 * Trọng tâm: thứ tự + tổng giá tính khi đọc, chặn xoá có đếm/tên, chặn trùng xe theo giờ + thứ (loại trừ chính nó).
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class CmsV2TuyenNotIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired private MockMvc mvc;

    // RateLimitFilter đếm 120 request/phút/IP và bộ đếm dùng chung giữa các lớp test — mỗi lớp một IP riêng
    private static final String IP = "10." + (int) (Math.random() * 250) + "." + (int) (Math.random() * 250);

    private static int dem = 0;   // đổi IP sau mỗi 60 request để không chạm trần 120/phút

    private final ObjectMapper json = new ObjectMapper();

    private static String auth() {
        return "Basic " + java.util.Base64.getEncoder().encodeToString("admin:CHANGE_ME_IN_PROD".getBytes());
    }

    private ResultActions gui(MockHttpServletRequestBuilder rb, Object body) throws Exception {
        body = V2TestPhienBan.them(mvc, rb, body, auth());   // vòng 19: PUT cần version — helper chỉ nhét version hiện tại
        rb.header("Authorization", auth()).header("X-Forwarded-For", IP + "." + (dem++ / 60));
        if (body != null) rb.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(rb);
    }

    private JsonNode doc(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private JsonNode tao(String path, Map<String, Object> body) throws Exception {
        return doc(gui(post("/api/v2/admin/" + path), body).andExpect(status().isCreated()));
    }

    private static String uniq() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    // ---- dựng dữ liệu nền ----

    private record Nen(String dv, String lx) {}

    private Nen nen(int soCho) throws Exception {
        var dv = tao("dich-vu", Map.of("ten", "DV " + uniq(), "trangThai", "hoat_dong")).get("id").asText();
        var lx = tao("loai-xe", Map.of("ten", "LX " + uniq(), "soCho", soCho, "dichVuId", dv, "trangThai", "hoat_dong")).get("id").asText();
        return new Nen(dv, lx);
    }

    private String diem() throws Exception {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", "Điểm " + uniq());
        m.put("loaiDiem", "chung");
        m.put("quocGia", "Nhật Bản");
        m.put("thanhPho", "Osaka");
        m.put("trangThai", "hoat_dong");
        return tao("diem", m).get("id").asText();
    }

    private String bangGia(Nen n, long nl, long te, long eb) throws Exception {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", "BG " + uniq());
        m.put("dichVuId", n.dv());
        m.put("loaiXeId", n.lx());
        m.put("giaNl", nl);
        m.put("giaTe", te);
        m.put("giaEb", eb);
        m.put("muaApDung", "ca_nam");
        m.put("tuNgay", "2026-01-01");
        m.put("denNgay", "2026-12-31");
        m.put("trangThai", "hoat_dong");
        return tao("bang-gia", m).get("id").asText();
    }

    private String chang(Nen n, String bg) throws Exception {
        var m = new LinkedHashMap<String, Object>();
        m.put("diemDiId", diem());
        m.put("diemDenId", diem());
        m.put("dichVuId", n.dv());
        m.put("loaiXeId", n.lx());
        m.put("bangGiaId", bg);
        m.put("trangThai", "hoat_dong");
        return tao("chang", m).get("id").asText();
    }

    private String xe(Nen n, int soGhe, String trangThai) throws Exception {
        var m = new LinkedHashMap<String, Object>();
        m.put("bienKiemSoat", "51X-" + uniq());
        m.put("hangXe", "Toyota");
        m.put("loaiXeId", n.lx());
        m.put("soGhe", soGhe);
        m.put("trangThai", trangThai);
        return tao("xe", m).get("id").asText();
    }

    private Map<String, Object> tuyenBody(String ten, List<String> changIds) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("mau", "do");
        m.put("dieuChinhGia", 0);
        m.put("changIds", changIds);
        m.put("trangThai", "hoat_dong");
        return m;
    }

    private String tuyen(String ten, List<String> changIds) throws Exception {
        return tao("tuyen", tuyenBody(ten, changIds)).get("id").asText();
    }

    private Map<String, Object> notBody(String ten, String gio, String xeId, List<String> thu, String trangThai) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ten", ten);
        m.put("gioXuatPhat", gio);
        m.put("xeId", xeId);
        m.put("cacThu", thu);
        m.put("trangThai", trangThai);
        return m;
    }

    private JsonNode themNot(String tuyenId, Map<String, Object> body) throws Exception {
        return doc(gui(post("/api/v2/admin/tuyen/" + tuyenId + "/not"), body).andExpect(status().isCreated()));
    }

    // ---- AC-66: thứ tự + tổng giá ----

    @Test
    void tuyen_thuTuLienTuc_tongGiaTinhKhiDoc_tuyenRongVanLuu() throws Exception {
        var n = nen(45);
        var bg1 = bangGia(n, 1_500_000, 1_000_000, 0);
        var bg2 = bangGia(n, 4_800_000, 3_600_000, 100_000);
        var bg3 = bangGia(n, 3_800_000, 2_000_000, 0);
        var c1 = chang(n, bg1);
        var c2 = chang(n, bg2);
        var c3 = chang(n, bg3);

        // tuyến rỗng vẫn lưu, tổng = điều chỉnh (0)
        var rong = tuyen("Rỗng " + uniq(), List.of());
        gui(get("/api/v2/admin/tuyen/" + rong), null).andExpect(jsonPath("$.soChang", is(0))).andExpect(jsonPath("$.tongNl", is(0)));

        var t = tuyen("Osaka – Kyoto " + uniq(), List.of(c1, c2, c3));
        gui(get("/api/v2/admin/tuyen/" + t), null)
                .andExpect(jsonPath("$.soChang", is(3)))
                .andExpect(jsonPath("$.tongNl", is(10_100_000)))   // khớp con số bản thiết kế
                .andExpect(jsonPath("$.tongTe", is(6_600_000)))
                .andExpect(jsonPath("$.tongEb", is(100_000)))
                .andExpect(jsonPath("$.changs[0].thuTu", is(1)))
                .andExpect(jsonPath("$.changs[2].thuTu", is(3)));

        // đổi thứ tự + điều chỉnh âm
        var body = tuyenBody("Osaka – Kyoto " + uniq(), List.of(c3, c1, c2));
        body.put("dieuChinhGia", -100_000);
        gui(put("/api/v2/admin/tuyen/" + t), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.changs[0].id", is(c3)))
                .andExpect(jsonPath("$.changs[1].id", is(c1)))
                .andExpect(jsonPath("$.changs[2].id", is(c2)))
                .andExpect(jsonPath("$.changs[2].thuTu", is(3)))
                .andExpect(jsonPath("$.tongNl", is(10_000_000)));

        // gỡ chặng giữa → đánh số lại liên tục từ 1
        gui(put("/api/v2/admin/tuyen/" + t), tuyenBody(body.get("ten").toString(), List.of(c3, c2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.changs.length()", is(2)))
                .andExpect(jsonPath("$.changs[0].thuTu", is(1)))
                .andExpect(jsonPath("$.changs[1].thuTu", is(2)))
                .andExpect(jsonPath("$.changs[1].id", is(c2)));

        // sửa giá bảng giá → tổng tuyến đổi theo ngay, không snapshot
        var bgBody = new LinkedHashMap<String, Object>();
        var bgDoc = doc(gui(get("/api/v2/admin/bang-gia/" + bg2), null));
        bgBody.put("ten", bgDoc.get("ten").asText());
        bgBody.put("dichVuId", n.dv());
        bgBody.put("loaiXeId", n.lx());
        bgBody.put("giaNl", 5_000_000);
        bgBody.put("giaTe", 3_600_000);
        bgBody.put("giaEb", 100_000);
        bgBody.put("muaApDung", "ca_nam");
        bgBody.put("tuNgay", "2026-01-01");
        bgBody.put("denNgay", "2026-12-31");
        bgBody.put("trangThai", "hoat_dong");
        gui(put("/api/v2/admin/bang-gia/" + bg2), bgBody).andExpect(status().isOk());
        gui(get("/api/v2/admin/tuyen/" + t), null).andExpect(jsonPath("$.tongNl", is(8_800_000)));
    }

    @Test
    void tuyen_validateBackend_traLoiDungO() throws Exception {
        var n = nen(16);
        var c1 = chang(n, bangGia(n, 1_000_000, 500_000, 0));
        var ten = "Tuyến kiểm " + uniq();
        tuyen(ten, List.of(c1));

        // tên trùng, không phân biệt hoa thường → 409 ô ten
        gui(post("/api/v2/admin/tuyen"), tuyenBody(ten.toUpperCase(), List.of())).andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("ten:")));
        // chặng trùng trong cùng tuyến / không tồn tại → 400 ô changIds
        gui(post("/api/v2/admin/tuyen"), tuyenBody("T " + uniq(), List.of(c1, c1))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("changIds:")));
        gui(post("/api/v2/admin/tuyen"), tuyenBody("T " + uniq(), List.of(UUID.randomUUID().toString()))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("changIds:")));
        // màu ngoài 9 khoá, trạng thái lạ
        var m = tuyenBody("T " + uniq(), List.of());
        m.put("mau", "#ef4444");
        gui(post("/api/v2/admin/tuyen"), m).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("mau:")));
        m.put("mau", "vang");
        m.put("dieuChinhGia", "1e30");
        gui(post("/api/v2/admin/tuyen"), m).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("dieuChinhGia:")));
        m.put("dieuChinhGia", "1000.5");
        gui(post("/api/v2/admin/tuyen"), m).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("dieuChinhGia:")));
        m.put("dieuChinhGia", 0);
        m.put("ten", "a" + (char) 0 + "b");
        gui(post("/api/v2/admin/tuyen"), m).andExpect(status().isBadRequest());
        // id rác trên đường dẫn → 400/404, không 500
        gui(get("/api/v2/admin/tuyen/-1"), null).andExpect(status().is4xxClientError());
        gui(get("/api/v2/admin/tuyen/{id}", " "), null).andExpect(status().isBadRequest());   // dogfood v16 breaker: id toàn dấu cách từng ra 500
        gui(get("/api/v2/admin/tuyen/" + UUID.randomUUID()), null).andExpect(status().isNotFound());
        // không có auth → 401
        mvc.perform(get("/api/v2/admin/tuyen").header("X-Forwarded-For", IP + ".250")).andExpect(status().isUnauthorized());
    }

    @Test
    void chang_ngungVanONguyenTrongTuyen_khongThemMoiDuoc() throws Exception {
        var n = nen(16);
        var c1 = chang(n, bangGia(n, 1_000_000, 0, 0));
        var c2 = chang(n, bangGia(n, 2_000_000, 0, 0));
        var t = tuyen("T " + uniq(), List.of(c1));
        gui(put("/api/v2/admin/chang/" + c1 + "/trang-thai"), Map.of("trangThai", "ngung")).andExpect(status().isOk());

        // vẫn nằm trong tuyến, vẫn tính giá, vẫn lưu lại được (giữ nguyên chặng đã ngừng)
        gui(get("/api/v2/admin/tuyen/" + t), null)
                .andExpect(jsonPath("$.changs[0].trangThai", is("ngung")))
                .andExpect(jsonPath("$.tongNl", is(1_000_000)));
        gui(put("/api/v2/admin/tuyen/" + t), tuyenBody("T mới " + uniq(), List.of(c1, c2))).andExpect(status().isOk());
        // nhưng THÊM mới một chặng ngừng thì không
        var c3 = chang(n, bangGia(n, 3_000_000, 0, 0));
        gui(put("/api/v2/admin/chang/" + c3 + "/trang-thai"), Map.of("trangThai", "ngung")).andExpect(status().isOk());
        gui(post("/api/v2/admin/tuyen"), tuyenBody("T " + uniq(), List.of(c3))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("changIds:")));
    }

    // ---- AC-68a: chặn xoá + xoá lan ----

    @Test
    void xoaChang_conTuyenDung_409NeuSoVaTen_xoaTuyenXoaLanNot() throws Exception {
        var n = nen(45);
        var c1 = chang(n, bangGia(n, 1_000_000, 0, 0));
        var c2 = chang(n, bangGia(n, 2_000_000, 0, 0));
        var tenA = "Tuyến A " + uniq();
        var tenB = "Tuyến B " + uniq();
        var tA = tuyen(tenA, List.of(c1, c2));
        var tB = tuyen(tenB, List.of(c1));   // một chặng dùng ở nhiều tuyến

        gui(delete("/api/v2/admin/chang/" + c1), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("2 tuyến")))
                .andExpect(jsonPath("$.message", containsString(tenA)))
                .andExpect(jsonPath("$.message", containsString(tenB)));

        var x = xe(n, 45, "dang_chay");
        themNot(tA, notBody("Nốt 1", "07:30", x, List.of("t2"), "hoat_dong"));
        gui(delete("/api/v2/admin/xe/" + x), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("1 nốt")))
                .andExpect(jsonPath("$.message", containsString(tenA)));

        // xoá tuyến A: dòng nối + nốt đi theo, chặng và xe vẫn nguyên
        gui(delete("/api/v2/admin/tuyen/" + tA), null).andExpect(status().isNoContent());
        gui(get("/api/v2/admin/xe/" + x), null).andExpect(status().isOk());
        gui(delete("/api/v2/admin/xe/" + x), null).andExpect(status().isNoContent());   // hết nốt → xoá được
        gui(get("/api/v2/admin/chang/" + c2), null).andExpect(status().isOk());
        gui(delete("/api/v2/admin/chang/" + c2), null).andExpect(status().isNoContent());   // hết tuyến dùng
        gui(delete("/api/v2/admin/chang/" + c1), null).andExpect(status().isConflict());    // vẫn còn tuyến B

        // gỡ khỏi tuyến B rồi xoá được
        gui(put("/api/v2/admin/tuyen/" + tB), tuyenBody(tenB, List.of())).andExpect(status().isOk());
        gui(delete("/api/v2/admin/chang/" + c1), null).andExpect(status().isNoContent());
    }

    // ---- AC-67/AC-68c: Nốt + chặn trùng xe ----

    @Test
    void not_ghePhongTrongLaSoGheXe_tenTuSinh() throws Exception {
        var n = nen(45);
        var t = tuyen("T " + uniq(), List.of());
        var x = xe(n, 29, "dang_chay");
        var not1 = themNot(t, notBody("", "06:00", x, List.of("t7", "t2", "t2"), "hoat_dong"));   // trống → tự sinh, thứ được chuẩn hoá
        assertEquals("Nốt 1", not1.get("ten").asText());
        assertEquals(29, not1.get("gheTrong").asInt());
        assertEquals("[\"t2\",\"t7\"]", not1.get("cacThu").toString());
        var not2 = themNot(t, notBody(null, "09:00", x, List.of("cn"), "hoat_dong"));
        assertEquals("Nốt 2", not2.get("ten").asText());
        gui(get("/api/v2/admin/tuyen/" + t), null).andExpect(jsonPath("$.soNot", is(2)));
        // tên nốt trùng trong cùng tuyến → 409 ô ten
        gui(post("/api/v2/admin/tuyen/" + t + "/not"), notBody("nốt 1", "10:00", x, List.of("t3"), "hoat_dong"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("ten:")));
    }

    @Test
    void not_chanTrungXe_quaMoiTuyen_loaiTruChinhNo_ngungKhongGiuCho() throws Exception {
        var n = nen(45);
        var x = xe(n, 45, "dang_chay");
        var tenT1 = "Tuyến 1 " + uniq();
        var t1 = tuyen(tenT1, List.of());
        var t2 = tuyen("Tuyến 2 " + uniq(), List.of());

        var n1 = themNot(t1, notBody("Nốt 1", "07:30", x, List.of("t2", "t4"), "hoat_dong"));

        // tuyến KHÁC, cùng xe + giờ, giao ở T4 → 409 tại ô xeId, nêu tuyến + nốt đang bận
        gui(post("/api/v2/admin/tuyen/" + t2 + "/not"), notBody("Nốt X", "07:30", x, List.of("t4", "t6"), "hoat_dong"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("xeId:")))
                .andExpect(jsonPath("$.message", containsString("07:30 T4")))
                .andExpect(jsonPath("$.message", containsString(tenT1)))
                .andExpect(jsonPath("$.message", containsString("Nốt 1")));
        // khác giờ, hoặc không giao thứ → cho
        themNot(t2, notBody("Nốt Y", "07:31", x, List.of("t4"), "hoat_dong"));
        var n3 = themNot(t2, notBody("Nốt Z", "07:30", x, List.of("t3", "t5"), "hoat_dong"));

        // SỬA chính nốt 1 (thêm T6, giữ xe + giờ): không được tự báo trùng với chính mình
        gui(put("/api/v2/admin/tuyen/" + t1 + "/not/" + n1.get("id").asText()), notBody("Nốt 1", "07:30", x, List.of("t2", "t4", "t6"), "hoat_dong"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cacThu.length()", is(3)));
        // nhưng sửa nốt Z thêm T6 thì đụng nốt 1 (đã có T6) → 409
        gui(put("/api/v2/admin/tuyen/" + t2 + "/not/" + n3.get("id").asText()), notBody("Nốt Z", "07:30", x, List.of("t3", "t5", "t6"), "hoat_dong"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message", containsString("xeId:")));

        // nốt ĐÃ NGỪNG không giữ chỗ: xếp trùng được...
        var ngung = themNot(t2, notBody("Nốt Ngừng", "07:30", x, List.of("t2"), "ngung"));
        // ...nhưng bật lại thành hoạt động thì phải kiểm (n1 đang giữ T2)
        gui(put("/api/v2/admin/tuyen/" + t2 + "/not/" + ngung.get("id").asText()), notBody("Nốt Ngừng", "07:30", x, List.of("t2"), "hoat_dong"))
                .andExpect(status().isConflict());
        // nốt của tuyến này sửa qua đường dẫn của tuyến khác → 404
        gui(put("/api/v2/admin/tuyen/" + t1 + "/not/" + n3.get("id").asText()), notBody("Nốt Z", "07:30", x, List.of("t3"), "hoat_dong"))
                .andExpect(status().isNotFound());
    }

    @Test
    void not_validate_gioThuXe_traLoiDungO() throws Exception {
        var n = nen(45);
        var t = tuyen("T " + uniq(), List.of());
        var x = xe(n, 45, "dang_chay");
        var bt = xe(n, 45, "bao_tri");
        String url = "/api/v2/admin/tuyen/" + t + "/not";

        for (var gio : List.of("25:99", "7:30", "24:00", "07:60", "abc", "07:30:00")) {
            gui(post(url), notBody("N " + uniq(), gio, x, List.of("t2"), "hoat_dong"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("gioXuatPhat:")));
        }
        gui(post(url), notBody("N " + uniq(), "07:30", x, List.of("thu2"), "hoat_dong"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("cacThu:")));
        gui(post(url), notBody("N " + uniq(), "07:30", x, List.of(), "hoat_dong"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("cacThu:")));
        gui(post(url), notBody("N " + uniq(), "07:30", UUID.randomUUID().toString(), List.of("t2"), "hoat_dong"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("xeId:")));
        gui(post(url), notBody("N " + uniq(), "07:30", bt, List.of("t2"), "hoat_dong"))   // xe bảo trì
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", containsString("xeId:")));
        gui(post(url), notBody("a" + (char) 0 + "b", "07:30", x, List.of("t2"), "hoat_dong")).andExpect(status().isBadRequest());
        gui(post("/api/v2/admin/tuyen/" + UUID.randomUUID() + "/not"), notBody("N", "07:30", x, List.of("t2"), "hoat_dong"))
                .andExpect(status().isNotFound());

        // nốt đang dùng xe rồi xe chuyển bảo trì: vẫn sửa được các field khác (không chặn, không cascade)
        var nn = themNot(t, notBody("Nốt ok", "08:00", x, List.of("t2"), "hoat_dong"));
        gui(put("/api/v2/admin/xe/" + x + "/trang-thai"), Map.of("trangThai", "bao_tri")).andExpect(status().isOk());
        gui(put(url + "/" + nn.get("id").asText()), notBody("Nốt ok", "08:15", x, List.of("t2"), "hoat_dong")).andExpect(status().isOk());
    }
}
