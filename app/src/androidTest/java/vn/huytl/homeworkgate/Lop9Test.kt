package vn.huytl.homeworkgate

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import vn.huytl.homeworkgate.data.DayLog
import vn.huytl.homeworkgate.data.GiaiDe
import vn.huytl.homeworkgate.data.LamTrenMay
import vn.huytl.homeworkgate.data.Prefs
import vn.huytl.homeworkgate.dongbo.DongBo
import vn.huytl.homeworkgate.dongbo.Duong
import vn.huytl.homeworkgate.dongbo.ThiHanhLenh
import vn.huytl.homeworkgate.kho.BoThe
import vn.huytl.homeworkgate.kho.BoTuVung
import vn.huytl.homeworkgate.kho.CauHoi
import vn.huytl.homeworkgate.kho.DeGiai
import vn.huytl.homeworkgate.kho.DeThi
import vn.huytl.homeworkgate.kho.HocToi
import vn.huytl.homeworkgate.kho.KhoBai
import vn.huytl.homeworkgate.kho.Lop
import vn.huytl.homeworkgate.kho.NganHang
import vn.huytl.homeworkgate.kho.PhanHoc
import vn.huytl.homeworkgate.kho.TraLoi

/**
 * Phan lop 9 (Ba Huy chot 30/11/2026), xem [Lop]: cong tac "Mở phần lớp 9" tat thi khong lo gi lop
 * 9, bat thi sach, phan, bai da hoc, bo tu, de deu theo lop 9; bai da hoc hai lop doc lap; ma de vao
 * lop 10 doc ra ky "V10" ma khong lech ma cu; lenh CAIDAT doi cong tac.
 *
 * Luc viet test nay chua co file lop 9 nao trong assets. Test lap cau gia cho "sbttoan9t1",
 * "toan9t1" (chep tu cau that lop 8, doi nguon), khai file gia qua [Lop.fileChoTest] va de gia qua
 * [DeThi.thayChoTest], roi xoa het luc xong. Tu 01/12/2026 assets da co sach Toan 9 that
 * (`toan9t1`, `toan9t2`): setUp tam rut cau that cua moi quyen Toan lop 9 khoi kho de test chi thay
 * cau gia (truoc do ba test dem cau, dem bai hong vi cau that Bai 18-32 cua `toan9t2` lot vao),
 * tearDown nap lai cau that tu assets qua [NganHang.napNeuCan].
 *
 * CAN THAN: test ghi cong tac lop 9, bai da hoc ca hai lop, nhat ky hom nay, vai dong so cai (mang
 * ma de gia [DE_GIA], xoa bang [KhoBai.xoaDe]) va de vao may, roi tra lai. Lenh CAIDAT trong test day
 * ban sao cau hinh len Firestore cua du an may ao dang noi, nhu [CaiDatLenhTest]. Chay tren may ao,
 * khong chay tren tablet that.
 */
@RunWith(AndroidJUnit4::class)
class Lop9Test {

    private lateinit var context: Context
    private lateinit var kho: KhoBai

    private var moCu = false
    private var daHoc8Cu: Map<String, Set<Int>?> = emptyMap()
    private var daHoc9Cu: Map<String, Set<Int>?> = emptyMap()
    private var nhatKyCu: Pair<Int, String?> = 0 to null
    private val deTao = mutableListOf<String>()

    /** Cau gia lop 9: SBT Toan 9 tap mot va SGK Toan 9 tap mot, Bai 1. */
    private var sbt9: List<CauHoi> = emptyList()
    private var sgk9: List<CauHoi> = emptyList()

    private val ngay = 24 * 60 * 60_000L

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        NganHang.napNeuCan(context)
        kho = KhoBai.get(context)
        moCu = Prefs.get(context).moLop9
        daHoc8Cu = MocThu.luu(context)
        daHoc9Cu = MocThu.MON.associateWith { HocToi.daHoc(context, it, Lop.LOP_9) }
        val sp = Prefs.get(context).raw()
        nhatKyCu = sp.getInt(DayLog.K_DAY, 0) to sp.getString(DayLog.K_TEXT, null)

        sbt9 = chep("sbttoan8t1", "sbttoan9t1")
        sgk9 = chep("toan8t1", "toan9t1")
        assertTrue("can it nhat 3 cau SBT Toan 8 Bai 1 lam tren may de chep", sbt9.size >= 3)
        TOAN_LOP9.forEach { kho.napNguon(it, emptyList()) }
        kho.napNguon("sbttoan9t1", sbt9)
        kho.napNguon("toan9t1", sgk9)
        Lop.fileChoTest = setOf("nganhang/sbttoan9t1.json", "nganhang/toan9t1.json", "nganhang/dethitoan9.json")
    }

    @After
    fun tearDown() {
        Lop.fileChoTest = null
        DeThi.thayChoTest = null
        TOAN_LOP9.forEach { kho.napNguon(it, emptyList()) }
        // Kho trong thi napNeuCan nap lai quyen co file that (so ban khop cung nap lai).
        NganHang.napNeuCan(context)
        deTao.forEach { kho.xoaDe(it) }
        kho.xoaDe(DE_GIA)
        Prefs.get(context).moLop9 = moCu
        MocThu.tra(context, daHoc8Cu)
        daHoc9Cu.forEach { (mon, cac) ->
            HocToi.xoa(context, mon, Lop.LOP_9)
            cac?.let { HocToi.ghiDaHoc(context, mon, it, Lop.LOP_9) }
        }
        Prefs.get(context).raw().edit()
            .putInt(DayLog.K_DAY, nhatKyCu.first)
            .putString(DayLog.K_TEXT, nhatKyCu.second)
            .commit()
    }

    // ------------------------------------------------------------ cong cu

    /** Cau Bai 1 lam tren may cua [tu], chep sang nguon [sang]: cung de, cung ghep, id moi. */
    private fun chep(tu: String, sang: String): List<CauHoi> =
        kho.cacCauCuaNguon(tu)
            .filter { it.lamTrenMay && it.dang != "KHONG_TINH" && PhanHoc.soBai(it.bai) == 1 }
            .take(4)
            .map { it.copy(id = "$sang:${it.ma}", nguon = sang) }

    /** De gia lop 9 tu cau gia: mot de vao lop 10 Toan, pham vi Bai 1. */
    private fun deGia9(ma: String = "TV10-1") = DeThi.De(
        ma = ma, nguon = "dethitoan9", mon = PhanHoc.TOAN, ten = "Đề thử $ma", denUnit = 0,
        denBai = mapOf("toan9ds" to 1), phut = DeThi.phutMacDinh(PhanHoc.TOAN, ma),
        cacMuc = sbt9.mapIndexed { i, c -> DeThi.Muc(0, c.id, "", "", "", "Câu ${i + 1}", baiSgk = 1) },
        cacBai = setOf(1), lop = Lop.LOP_9
    )

    /** Mot dong so cai lam cau [c] den hen on: lam tren may, sai mot lan roi dung, bon ngay truoc. */
    private fun denHenOn(c: CauHoi) {
        kho.ghiTraLoi(
            TraLoi(
                cauId = c.id, mon = c.mon, ma = c.ma, de = c.de, ketQua = "", dung = true, phut = 0,
                nhanXet = "", luc = System.currentTimeMillis() - 4 * ngay, deId = DE_GIA, trenMay = true,
                sao = 1, saoToiDa = 2, vong = 0, lanSai = 1
            )
        )
    }

    private fun dat(bat: Boolean) {
        Prefs.get(context).moLop9 = bat
    }

    // ------------------------------------------------------------ ma de, ky

    @Test
    fun ky_doc_tu_ma_de_moi_khong_lech_ma_cu() {
        mapOf(
            "TGK1-2" to "GK1", "KCK1-3" to "CK1", "GK2-6" to "GK2", "CK2-7" to "CK2",
            "TCK1-DC1" to "CK1", "CK2-DC4" to "CK2", "KGK1-10" to "GK1",
            "T9GK1-1" to "GK1", "K9CK2-3" to "CK2", "9GK1-2" to "GK1",
            "TV10-1" to "V10", "VV10-2" to "V10", "V10-3" to "V10", "TV10-12" to "V10",
            "X-1" to ""
        ).forEach { (ma, ky) -> assertEquals(ma, ky, DeThi.kyCuaMa(ma)) }
        assertEquals("V10", GiaiDe.kyCua(deGia9()))

        assertEquals(120, DeThi.phutMacDinh(PhanHoc.TOAN, "TV10-1"))
        assertEquals(120, DeThi.phutMacDinh(PhanHoc.NGU_VAN, "VV10-1"))
        assertEquals(90, DeThi.phutMacDinh(PhanHoc.TIENG_ANH, "V10-1"))
        // Ma cu va cach goi cu (khong ma) giu nguyen: Toan 90, KHTN 60, con lai 45.
        assertEquals(90, DeThi.phutMacDinh(PhanHoc.TOAN, "TGK1-1"))
        assertEquals(90, DeThi.phutMacDinh(PhanHoc.TOAN))
        assertEquals(60, DeThi.phutMacDinh(PhanHoc.KHTN, "K9GK1-1"))
        assertEquals(45, DeThi.phutMacDinh(PhanHoc.TIENG_ANH, "GK1-1"))
    }

    @Test
    fun cac_ky_theo_lop_va_mon() {
        assertEquals(GiaiDe.CAC_KY, GiaiDe.cacKy(PhanHoc.TOAN, Lop.LOP_8))
        assertEquals(GiaiDe.CAC_KY + GiaiDe.KY_VAO_10, GiaiDe.cacKy(PhanHoc.TOAN, Lop.LOP_9))
        assertEquals(GiaiDe.CAC_KY + GiaiDe.KY_VAO_10, GiaiDe.cacKy(PhanHoc.TIENG_ANH, Lop.LOP_9))
        assertEquals(GiaiDe.CAC_KY, GiaiDe.cacKy(PhanHoc.KHTN, Lop.LOP_9))
        assertEquals(listOf(GiaiDe.KY_VAO_10), GiaiDe.cacKy(PhanHoc.NGU_VAN, Lop.LOP_9))
    }

    /** De doc tu file bo de lop 9: lop cua de, gio mac dinh de vao 10, pham vi theo phan lop 9. */
    @Test
    fun de_doc_tu_file_lop_9_mang_lop_va_pham_vi_lop_9() {
        val toan = NganHang.sachTheoNguon("dethitoan9")!!
        val chuToan = """
            {"ban": 1, "nguon": "dethitoan9", "cac_bai": [
              {"chuong": "Thi vào lớp 10", "bai": "Đề vào 10 số 1", "de_thi": {"ma": "TV10-1"},
               "cac_cau": [{"ma": "TV10-1.C1", "nhan": "Câu 1", "de": "x", "ghep": {"kieu": "CHON"}, "bai_sgk": 3},
                           {"ma": "TV10-1.C2", "nhan": "Câu 2", "de": "y", "ghep": {"kieu": "CHON"}, "bai_sgk": 12}]},
              {"chuong": "Giữa học kì 1", "bai": "Đề giữa kì 1 số 1", "de_thi": {"ma": "T9GK1-1", "phut": 60},
               "cac_cau": [{"ma": "T9GK1-1.C1", "nhan": "Câu 1", "de": "z", "ghep": {"kieu": "CHON"}, "bai_sgk": 2}]}
            ]}
        """.trimIndent()
        val (vao10, gk) = DeThi.docTuChuoi(chuToan, toan)
        assertEquals(Lop.LOP_9, vao10.lop)
        assertEquals("V10", GiaiDe.kyCua(vao10))
        assertEquals("de khong in gio thi 120 phut", 120, vao10.phut)
        assertEquals(setOf(3, 12), vao10.cacBai)
        assertEquals(mapOf("toan9ds" to 3, "toan9hh" to 12), vao10.denBai)
        assertEquals("GK1", GiaiDe.kyCua(gk))
        assertEquals(60, gk.phut)

        // De Ngu van vao 10 khong ghi bai_sgk: coi nhu ca nam, Bai 1 toi Bai 10 Ngu van 9.
        val van = NganHang.sachTheoNguon("dethivan9")!!
        val chuVan = """
            {"ban": 1, "nguon": "dethivan9", "cac_bai": [
              {"chuong": "Thi vào lớp 10", "bai": "Đề vào 10 số 1", "de_thi": {"ma": "VV10-1"},
               "cac_cau": [{"ma": "VV10-1.C1", "nhan": "Câu 1", "de": "x", "ghep": {"kieu": "CHON"}}]}
            ]}
        """.trimIndent()
        val deVan = DeThi.docTuChuoi(chuVan, van).single()
        assertEquals(120, deVan.phut)
        assertEquals((1..10).toSet(), deVan.cacBai)
        assertEquals(10, deVan.doRong)
        val du9 = GiaiDe.MocHoc(emptyMap(), mapOf(PhanHoc.NGU_VAN to (1..10).toSet()))
        assertTrue(GiaiDe.thieuPhamVi(deVan, du9).isEmpty())
        // Lop 8 da danh dau du ma lop 9 chua chon thi de lop 9 van khoa: xet bai cua lop cua de.
        val chiLop8 = GiaiDe.MocHoc(mapOf(PhanHoc.NGU_VAN to (1..10).toSet()))
        assertTrue(GiaiDe.thieuPhamVi(deVan, chiLop8).single().chuaChon)

        // De Anh vao 10: 90 phut, pham vi theo Unit lop 9.
        val anh = NganHang.sachTheoNguon("dethianh9")!!
        val chuAnh = """
            {"ban": 1, "nguon": "dethianh9", "cac_bai": [
              {"chuong": "Thi vào lớp 10", "bai": "Đề vào 10 số 1", "de_thi": {"ma": "V10-1", "den_unit": 12},
               "cac_cau": [{"ma": "V10-1.1", "de": "x", "ghep": {"kieu": "CHON"}}]}
            ]}
        """.trimIndent()
        val deAnh = DeThi.docTuChuoi(chuAnh, anh).single()
        assertEquals(90, deAnh.phut)
        assertEquals(Lop.LOP_9, deAnh.lop)
        assertEquals(1, GiaiDe.thieuPhamVi(deAnh, GiaiDe.MocHoc(mapOf(PhanHoc.TIENG_ANH to (1..12).toSet()))).size)
    }

    // ------------------------------------------------------------ khai bao

    @Test
    fun khai_bao_lop_9_dung_lop_va_lop_8_giu_nguyen() {
        assertEquals(
            listOf("toan8t1", "toan8t2", "sbttoan8t1", "sbttoan8t2"),
            NganHang.sachCua(PhanHoc.TOAN).map { it.nguon }
        )
        assertEquals(
            listOf("toan9t1", "toan9t2", "sbttoan9t1", "sbttoan9t2"),
            NganHang.sachCua(PhanHoc.TOAN, Lop.LOP_9).map { it.nguon }
        )
        assertEquals(listOf("anh9"), NganHang.sachGiaoKhoaCua(PhanHoc.TIENG_ANH, Lop.LOP_9).map { it.nguon })
        assertEquals(listOf("van9t1", "van9t2"), NganHang.sachGiaoKhoaCua(PhanHoc.NGU_VAN, Lop.LOP_9).map { it.nguon })
        assertEquals(
            setOf("dethitoan9", "dethikhtn9", "dethianh9", "dethivan9"),
            NganHang.boDeThi(Lop.LOP_9).map { it.nguon }.toSet()
        )
        assertTrue(NganHang.boDeThi().none { it.lop == Lop.LOP_9 })
        assertEquals(
            setOf("lsdl9ls", "lsdl9dl", "lsdl9cd"),
            NganHang.sachCua(PhanHoc.LSDL, Lop.LOP_9).map { it.nguon }.toSet()
        )

        assertEquals(listOf("toan8ds", "toan8hh"), PhanHoc.cuaMon(PhanHoc.TOAN).map { it.ma })
        assertEquals(listOf("toan9ds", "toan9hh"), PhanHoc.cuaMon(PhanHoc.TOAN, Lop.LOP_9).map { it.ma })
        assertEquals(listOf("khtn9li", "khtn9hoa", "khtn9sinh"), PhanHoc.cuaMon(PhanHoc.KHTN, Lop.LOP_9).map { it.ma })
        assertEquals("toan8hh", PhanHoc.cuaBai(PhanHoc.TOAN, 12)?.ma)
        assertEquals("toan9hh", PhanHoc.cuaBai(PhanHoc.TOAN, 12, Lop.LOP_9)?.ma)
        assertEquals(100, PhanHoc.congSoBai("lsdl9dl"))
        // Phan cua cau theo lop cua quyen: Bai 1 SBT Toan 9 la Dai so lop 9.
        assertEquals("toan9ds", PhanHoc.phanCuaCau(sbt9.first())?.ma)

        assertEquals(Lop.LOP_9, BoThe.theoMa("toan9ct")?.lop)
        assertEquals(Lop.LOP_8, BoThe.theoMa("toan8ct")?.lop)
        assertEquals(Lop.LOP_9, BoTuVung.theoMa("anh9")?.lop)
        assertEquals("anh9", PhanHoc.boTiengAnh(Lop.LOP_9))
        assertEquals("anh8", PhanHoc.boTiengAnh(Lop.LOP_8))

        assertEquals(Lop.LOP_9, Lop.cuaNguon("sbttoan9t1"))
        assertEquals(Lop.LOP_9, Lop.cuaNguon("toan9ct"))
        assertEquals(Lop.LOP_8, Lop.cuaNguon("sbttoan8t1"))
        assertEquals(Lop.LOP_8, Lop.cuaCauId("tu:mot-cau-ngoai-sach"))
        assertEquals(Lop.LOP_9, Lop.cuaCauId("toan9t1:1.2"))
    }

    /**
     * Quyen lop 9 chua co file thi app coi nhu khong co: khong co sach, khong co de, khong nap. Tu
     * 01/12/2026 da co file that cua vai quyen, nen test xet cac quyen con chua co file luc chay
     * (tru hai quyen gia cua setUp); het quyen chua co file thi khong con gi de xet.
     */
    @Test
    fun chua_co_file_thi_quyen_lop_9_nhu_khong_co() {
        Lop.fileChoTest = null
        val gia = setOf("toan9t1", "sbttoan9t1")
        val chuaCo = NganHang.SACH.filter { it.lop == Lop.LOP_9 && it.nguon !in gia && !Lop.coFile(context, it.file) }
        assumeTrue("moi quyen lop 9 da co file", chuaCo.isNotEmpty())
        NganHang.napNeuCan(context)
        val cacDe9 = DeThi.tatCa(context).filter { it.lop == Lop.LOP_9 }
        chuaCo.forEach { s ->
            assertFalse(s.nguon, NganHang.coTrongMay(context, s))
            assertEquals("${s.nguon} khong duoc nap", 0, kho.soCauCua(s.nguon))
            assertTrue("${s.nguon} khong co de", cacDe9.none { it.nguon == s.nguon })
        }
        // Mon lop 8 van nhu cu.
        assertTrue(NganHang.coSach(context, PhanHoc.TOAN, Lop.LOP_8))
        assertTrue(Lop.coFile(context, "nganhang/toan8t1.json"))
        // Mon lop 9 chua co quyen nao co file thi coSach ra false.
        NganHang.SACH.map { it.mon }.distinct().forEach { mon ->
            val coFile = NganHang.SACH.any { it.mon == mon && it.lop == Lop.LOP_9 && it.nguon !in gia && Lop.coFile(context, it.file) }
            if (!coFile) assertFalse(mon, NganHang.coSach(context, mon, Lop.LOP_9))
        }
    }

    // ------------------------------------------------------------ cong tac

    @Test
    fun cong_tac_tat_thi_khong_lo_gi_lop_9() {
        dat(false)
        assertEquals(Lop.LOP_8, Lop.dangHoc(context))
        assertEquals(setOf(Lop.LOP_8), Lop.cacLopMo(context))
        HocToi.ghiDaHoc(context, PhanHoc.TOAN, setOf(1), Lop.LOP_9)
        val de = deGia9()
        DeThi.thayChoTest = listOf(de)

        assertTrue("danh sach de khong co de lop 9", GiaiDe.tinhTrangDeThi(context).isEmpty())
        assertTrue("de lop 9 khong tu mo", GiaiDe.taoDeThi(context).also { ds -> deTao += ds.map { it.id } }.isEmpty())
        val mo = GiaiDe.moDeThi(context, de.ma, choBa = true)
        assertNull("ca lenh Ba Huy cung khong mo de lop 9", mo.de)
        assertTrue(mo.loi.orEmpty(), mo.loi.orEmpty().contains("chưa mở"))

        // De lop 9 da mo tu luc bat cong tac: tat thi an khoi danh sach de dang mo.
        val dangMo9 = DeGiai(
            id = "de-lop9tst", mon = PhanHoc.TOAN, nguon = "dethitoan9", loai = GiaiDe.LOAI_DE_THI,
            khoa = "dethi:${de.ma}:1", ten = de.ten, cauIds = sbt9.map { it.id }, phutGoiY = 120,
            taoLuc = System.currentTimeMillis(), hetHan = System.currentTimeMillis() + 10 * ngay, saoToiDa = 4
        )
        assertTrue(kho.themDe(dangMo9))
        deTao += dangMo9.id
        assertTrue(GiaiDe.dangMo(context).none { it.id == dangMo9.id })

        // Cau lop 9 den hen on khong ra o On tap, cau lop 8 van ra.
        val cau9 = sbt9.first()
        val cau8 = kho.cauTheoId(cau9.id.replace("sbttoan9t1", "sbttoan8t1"))!!
        denHenOn(cau9)
        denHenOn(cau8)
        val on = LamTrenMay.cauOn(context, mon = PhanHoc.TOAN).map { it.cau.id }
        assertFalse("cau lop 9 khong ra o On tap", cau9.id in on)
        assertTrue("cau lop 8 van ra o On tap", cau8.id in on)

        // Luyen tap lop 8 khong rut cau lop 9.
        MocThu.datToan(context, 1)
        assertTrue(LamTrenMay.cauLamThem(context, PhanHoc.TOAN).none { Lop.cuaNguon(it.cau.nguon) == Lop.LOP_9 })
    }

    @Test
    fun bat_cong_tac_thi_moi_thu_theo_lop_9() {
        dat(false)
        fun soDong() = DayLog.today(context).lines().count { it.endsWith("Ba Huy mở phần lớp 9.") }
        val truoc = soDong()
        assertTrue(Lop.datMoLop9(context, true))
        assertFalse("bat lan hai khong doi gi, khong ghi nhat ky lan hai", Lop.datMoLop9(context, true))
        assertEquals(truoc + 1, soDong())
        assertEquals(Lop.LOP_9, Lop.dangHoc(context))
        assertEquals(setOf(Lop.LOP_8, Lop.LOP_9), Lop.cacLopMo(context))
        assertTrue(NganHang.coSach(context, PhanHoc.TOAN, Lop.dangHoc(context)))

        // Bai da hoc lop 9 chua chon thi de lop 9 chua mo; chon roi thi tu mo.
        HocToi.xoa(context, PhanHoc.TOAN, Lop.LOP_9)
        val de = deGia9()
        DeThi.thayChoTest = listOf(de)
        val tt = GiaiDe.tinhTrangDeThi(context).single()
        assertEquals(GiaiDe.TT_KHOA, tt.trangThai)
        assertTrue(tt.thieu.single().chuaChon)
        HocToi.ghiDaHoc(context, PhanHoc.TOAN, setOf(1), Lop.LOP_9)
        val moi = GiaiDe.taoDeThi(context).also { ds -> deTao += ds.map { it.id } }
        assertEquals(listOf("dethitoan9"), moi.map { it.nguon })
        assertTrue(GiaiDe.dangMo(context).any { it.id == moi.single().id })
        assertEquals("Đề thi thử Toán 9", GiaiDe.tenDe(moi.single()))

        // On tap gom ca cau lop 8 va lop 9 den hen.
        val cau9 = sbt9.first()
        val cau8 = kho.cauTheoId(cau9.id.replace("sbttoan9t1", "sbttoan8t1"))!!
        denHenOn(cau9)
        denHenOn(cau8)
        val on = LamTrenMay.cauOn(context, mon = PhanHoc.TOAN).map { it.cau.id }
        assertTrue(cau9.id in on)
        assertTrue(cau8.id in on)

        // Cau da lam dung tach theo lop.
        assertTrue(LamTrenMay.cauDaLamDung(context, PhanHoc.TOAN, Lop.LOP_9).all { Lop.cuaNguon(it.cau.nguon) == Lop.LOP_9 })
        assertTrue(LamTrenMay.cauDaLamDung(context, PhanHoc.TOAN, Lop.LOP_9).any { it.cau.id == cau9.id })
        assertTrue(LamTrenMay.cauDaLamDung(context, PhanHoc.TOAN).none { it.cau.id == cau9.id })
    }

    /** Luyen tap theo phan lop 9 chi rut cau lop 9, theo bai da hoc lop 9. */
    @Test
    fun luyen_tap_lop_9_rut_cau_lop_9_theo_bai_da_hoc_lop_9() {
        dat(true)
        val ds9 = PhanHoc.theoMa("toan9ds")!!
        HocToi.ghiDaHoc(context, PhanHoc.TOAN, setOf(1), Lop.LOP_9)
        MocThu.datToan(context, null)
        val ra = LamTrenMay.cauLamThem(context, PhanHoc.TOAN, phan = ds9).map { it.cau.id }
        assertTrue("co cau lop 9: $ra", ra.isNotEmpty())
        assertTrue(ra.all { Lop.cuaCauId(it) == Lop.LOP_9 })
        assertTrue("luyen tap lop 8 khong rut cau lop 9", LamTrenMay.cauLamThem(context, PhanHoc.TOAN).none { Lop.cuaCauId(it.cau.id) == Lop.LOP_9 })

        // Lop 9 chua chon thi khong co cau, du lop 8 da chon.
        HocToi.xoa(context, PhanHoc.TOAN, Lop.LOP_9)
        MocThu.datToan(context, 1)
        assertTrue(LamTrenMay.cauLamThem(context, PhanHoc.TOAN, phan = ds9).isEmpty())

        val dem = LamTrenMay.demTheoPhan(context, PhanHoc.TOAN, Lop.LOP_9)
        assertEquals(sbt9.size + sgk9.size, dem["toan9ds"]?.second)
        assertNull(dem["toan8ds"])
    }

    // ------------------------------------------------------------ bai da hoc

    @Test
    fun bai_da_hoc_hai_lop_doc_lap() {
        dat(true)
        MocThu.datToan(context, 5)
        HocToi.xoa(context, PhanHoc.TOAN, Lop.LOP_9)
        assertNull("lop 9 luc dau la chua chon", HocToi.daHoc(context, PhanHoc.TOAN, Lop.LOP_9))
        assertEquals((1..5).toSet(), HocToi.daHoc(context, PhanHoc.TOAN))

        HocToi.datDaHoc(context, PhanHoc.TOAN, setOf(1, 2), Lop.LOP_9)
        assertEquals(setOf(1, 2), HocToi.daHoc(context, PhanHoc.TOAN, Lop.LOP_9))
        assertEquals("lop 8 khong doi", (1..5).toSet(), HocToi.daHoc(context, PhanHoc.TOAN))
        val sp = Prefs.get(context).raw()
        assertEquals("1,2,3,4,5", sp.getString("da_hoc_toan", null))
        assertEquals("1,2", sp.getString("da_hoc_toan_lop9", null))
        assertTrue(DayLog.today(context).lines().any { it.contains("chọn bài đã học Toán 9: Bài 1–2 (lần đầu chọn)") })

        // Xoa lop 9 khong dung lop 8.
        HocToi.xoa(context, PhanHoc.TOAN, Lop.LOP_9)
        assertEquals((1..5).toSet(), HocToi.daHoc(context, PhanHoc.TOAN))

        // Hop chon bai lop 9 lay ten bai tu SGK lop 9 trong kho.
        val nhom = PhanHoc.cacNhom(context, PhanHoc.TOAN, Lop.LOP_9)
        assertEquals(listOf(1), nhom.flatMap { n -> n.cacBai.map { it.first } }.distinct())
    }

    // ------------------------------------------------------------ lenh CAIDAT

    @Test
    fun lenh_caidat_doi_cong_tac_lop_9() {
        dat(false)
        assertEquals(Lop.cauTinhTrang(true), ThiHanhLenh.doiCaiDat(context, Duong.F_MO_LOP9, true))
        assertTrue(Prefs.get(context).moLop9)
        assertEquals(true, DongBo.banCaiDat(context)[Duong.F_MO_LOP9])
        assertTrue(DayLog.today(context).lines().any { it.endsWith("Ba Huy mở phần lớp 9.") })

        assertEquals(Lop.cauTinhTrang(false), ThiHanhLenh.doiCaiDat(context, Duong.F_MO_LOP9, false))
        assertFalse(Prefs.get(context).moLop9)
        assertEquals(false, DongBo.banCaiDat(context)[Duong.F_MO_LOP9])
        assertTrue(DayLog.today(context).lines().any { it.endsWith("Ba Huy tắt phần lớp 9.") })

        assertEquals("Giá trị không phải bật/tắt.", ThiHanhLenh.doiCaiDat(context, Duong.F_MO_LOP9, "co"))
        assertFalse(Prefs.get(context).moLop9)
        assertNotNull(Lop.cauTinhTrang(true))
    }

    private companion object {
        /** Moi quyen Toan lop 9 (SGK, SBT) khai trong app, co file hay chua. */
        private val TOAN_LOP9 = NganHang.SACH.filter { it.lop == Lop.LOP_9 && it.mon == PhanHoc.TOAN && !it.deThi }.map { it.nguon }

        /** Ma de gia gan vao cac dong so cai cua test, de [KhoBai.xoaDe] xoa sach. */
        const val DE_GIA = "de-lop9-test"
    }
}
