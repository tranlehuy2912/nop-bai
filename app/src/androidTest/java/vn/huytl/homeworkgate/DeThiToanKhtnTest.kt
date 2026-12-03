package vn.huytl.homeworkgate

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import vn.huytl.homeworkgate.data.LichKiemTra
import vn.huytl.homeworkgate.kho.DeThi
import vn.huytl.homeworkgate.kho.KhoBai
import vn.huytl.homeworkgate.kho.Lop
import vn.huytl.homeworkgate.kho.NganHang
import vn.huytl.homeworkgate.kho.PhanHoc

/**
 * Bo de thi Toan, KHTN that trong assets (buoc 4.4, 1/10/2026): du ma de, pham vi tung phan doc
 * ra duoc tu bai_sgk, dong ho 90 va 60 phut, moi cau lam tren may co trong kho, moi anh co that.
 * Chi doc, khong ghi gi vao may. Luat mo de thu o [DeThiPhanTest].
 */
@RunWith(AndroidJUnit4::class)
class DeThiToanKhtnTest {

    private lateinit var context: Context
    private lateinit var kho: KhoBai

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        NganHang.napNeuCan(context)
        kho = KhoBai.get(context)
    }

    private fun cua(mon: String): List<DeThi.De> = DeThi.tatCa(context).filter { it.mon == mon }

    /** De in gio lam bai khac muc mac dinh (truong phut trong file de). */
    private val IN_GIO = mapOf("TV10-77" to 90, "TV10-97" to 90, "TV10-98" to 90)

    /** Rieng mot lop (3/12/2026): tu khi co bo de lop 9, [cua] ra ca hai lop. */
    private fun cua(mon: String, lop: Int): List<DeThi.De> = cua(mon).filter { it.lop == lop }

    /**
     * Giua ki 1 (buoc 4.4, 1/10/2026) roi cuoi ki 1 (buoc 4.5, 2/10/2026), du ca hai luot. Hoc ki 2
     * (buoc 4.9, tu 7/10/2026) gop dan tung lo, xep sau hoc ki 1: danh sach lon dan theo tung lo.
     */
    @Test
    fun du_de_hoc_ki_1_hai_mon_theo_thu_tu() {
        assertEquals(
            (1..10).map { "KGK1-$it" } + (1..10).map { "KCK1-$it" } + (1..2).map { "KCK1-DC$it" } +
                (1..7).map { "KGK2-$it" } + (1..5).map { "KCK2-$it" } + (1..2).map { "KCK2-DC$it" },
            cua(LichKiemTra.KHTN, Lop.LOP_8).map { it.ma }
        )
        assertEquals(
            (1..8).map { "TGK1-$it" } + (1..8).map { "TCK1-$it" } + (1..3).map { "TCK1-DC$it" } +
                (1..10).map { "TGK2-$it" } + (1..7).map { "TCK2-$it" } + (1..3).map { "TCK2-DC$it" },
            cua(LichKiemTra.TOAN, Lop.LOP_8).map { it.ma }
        )
        assertTrue(NganHang.boDeThi().map { it.nguon }.containsAll(listOf("dethitoan8", "dethikhtn8")))
        // Lop 9 (3/12/2026): du ca nam, de vao 10 xep sau cuoi ki 2.
        assertEquals(
            (1..5).map { "K9GK1-$it" } + (1..6).map { "K9CK1-$it" } + (1..2).map { "K9CK1-DC$it" } +
                (1..6).map { "K9GK2-$it" } + (1..3).map { "K9CK2-$it" } + (1..3).map { "K9CK2-DC$it" },
            cua(LichKiemTra.KHTN, Lop.LOP_9).map { it.ma }
        )
        assertEquals(
            // De khao sat dau nam (KS) xep truoc cac de giua ki 1 (3/12/2026).
            (1..4).map { "T9GK1-KS$it" } + (1..5).map { "T9GK1-$it" } + (1..5).map { "T9CK1-$it" } +
                (1..2).map { "T9CK1-DC$it" } + (1..5).map { "T9GK2-$it" } + (1..5).map { "T9CK2-$it" } +
                (1..3).map { "T9CK2-DC$it" } +
                // De vao 10: 4 de cua So, 48 de tham khao 16 cum (2026), 15 de Tan Phu, 19 de Cu Chi,
                // 12 de Quan 7 (2025). Moi tuyen tap mot dai ma rieng nen co cho trong (68, 69, 89).
                ((1..67) + (70..88) + (90..101)).map { "TV10-$it" },
            cua(LichKiemTra.TOAN, Lop.LOP_9).map { it.ma }
        )
        assertTrue("de thi khong hien o man chon sach", NganHang.sachCua(LichKiemTra.TOAN).none { it.deThi })
    }

    @Test
    fun moi_de_co_pham_vi_dong_ho_va_cau_lam_duoc_tren_may() {
        listOf(LichKiemTra.TOAN, LichKiemTra.KHTN).forEach { mon ->
            cua(mon).forEach { de ->
                assertTrue("${de.ma}: co pham vi", de.denBai.isNotEmpty())
                de.denBai.forEach { (ma, bai) ->
                    val phan = PhanHoc.theoMa(ma)
                    assertEquals("${de.ma}: phan $ma thuoc mon", mon, phan?.mon)
                    assertTrue("${de.ma}: Bai $bai thuoc phan $ma", phan!!.chua(bai))
                }
                // Theo ma de (3/12/2026): de vao 10 Toan 120 phut. Ba de tham khao in 90 phut tren to de.
                assertEquals("${de.ma}: gio lam bai", IN_GIO[de.ma] ?: DeThi.phutMacDinh(mon, de.ma), de.phut)
                assertTrue("${de.ma}: it nhat 3 cau lam tren may", de.cauIds.size >= 3)
                assertTrue("${de.ma}: moi cau co nhan", de.cacMuc.all { it.nhan.isNotBlank() })
                val trongKho = kho.cacCauTheoId(de.cauIds).associateBy { it.id }
                val thieu = de.cauIds.filter { it !in trongKho }
                assertTrue("${de.ma} thieu cau trong kho: $thieu", thieu.isEmpty())
                assertTrue("${de.ma}: cau lam duoc tren may", trongKho.values.all { it.lamTrenMay })
            }
        }
    }

    /** Loigiaihay soan de giua ki 1 KHTN theo thu tu sach: chi co cau Hoa (kiem 1/10/2026). */
    @Test
    fun de_giua_ki_1_khtn_chi_xet_phan_hoa() {
        cua(LichKiemTra.KHTN).filter { it.ma.startsWith("KGK1-") }.forEach {
            assertEquals(it.ma, setOf("khtn8hoa"), it.denBai.keys)
        }
    }

    /**
     * De cuoi ki 1 KHTN co ca phan Hoa lan phan Li (Bai 13-19); KCK1-10 co them mot cau Sinh (Bai
     * 37) nen chi doi co du Hoa va Li. De cuoi ki 1 Toan co hai phan. De cuong on (11/10/2026) tach theo
     * mang nen khong xet: Toan TCK1-DC* (Dai so, Hinh hoc, Thong ke), KHTN KCK1-DC* (Hoa, Li).
     */
    @Test
    fun de_cuoi_ki_1_co_du_cac_phan_cua_hoc_ki_1() {
        cua(LichKiemTra.KHTN).filter { it.ma.startsWith("KCK1-") && !it.ma.startsWith("KCK1-DC") }.forEach {
            assertTrue(it.ma, it.denBai.keys.containsAll(setOf("khtn8hoa", "khtn8li")))
        }
        cua(LichKiemTra.TOAN).filter { it.ma.startsWith("TCK1-") && !it.ma.startsWith("TCK1-DC") }.forEach {
            assertEquals(it.ma, setOf("toan8ds", "toan8hh"), it.denBai.keys)
        }
    }

    /**
     * De cuong on hoc ki 1 Toan (11/10/2026): moi de mot mang, mo khi lop hoc xong dung cac bai cua
     * mang do, va nam trong nhom cuoi ky I o trang Luyen tap.
     */
    @Test
    fun de_cuong_toan_hoc_ki_1_tach_theo_mang() {
        val de = cua(LichKiemTra.TOAN).filter { it.ma.startsWith("TCK1-DC") }.associateBy { it.ma }
        assertEquals((2..9).toSet(), de.getValue("TCK1-DC1").cacBai)
        assertEquals((10..17).toSet(), de.getValue("TCK1-DC2").cacBai)
        assertEquals((18..20).toSet(), de.getValue("TCK1-DC3").cacBai)
        de.values.forEach { assertEquals(it.ma, "CK1", vn.huytl.homeworkgate.data.GiaiDe.kyCua(it)) }
    }

    /**
     * De cuong on hoc ki 2 Toan (11/10/2026): Dai so (Bai 23-29, Bai 14* la phan thuc), Hinh hoc (y d
     * Bai 8 chi dung Thales nen co Bai 16), Xac suat; nam trong nhom cuoi ky II.
     */
    @Test
    fun de_cuong_toan_hoc_ki_2_tach_theo_mang() {
        val de = cua(LichKiemTra.TOAN).filter { it.ma.startsWith("TCK2-DC") }.associateBy { it.ma }
        assertEquals(setOf(23, 25, 26, 27, 28, 29), de.getValue("TCK2-DC1").cacBai)
        assertEquals(setOf(16, 36, 37, 38, 39), de.getValue("TCK2-DC2").cacBai)
        assertEquals(setOf(31, 32), de.getValue("TCK2-DC3").cacBai)
        assertEquals(setOf("toan8ds"), de.getValue("TCK2-DC1").denBai.keys)
        assertEquals(setOf("toan8hh"), de.getValue("TCK2-DC2").denBai.keys)
        assertEquals(setOf("toan8ds"), de.getValue("TCK2-DC3").denBai.keys)
        de.values.forEach { assertEquals(it.ma, "CK2", vn.huytl.homeworkgate.data.GiaiDe.kyCua(it)) }
    }

    /** De cuong on cuoi ki 1 KHTN (11/10/2026): mot de Hoa, mot de Li, nam trong nhom cuoi ky I. */
    @Test
    fun de_cuong_khtn_hoc_ki_1_tach_theo_mang() {
        val de = cua(LichKiemTra.KHTN).filter { it.ma.startsWith("KCK1-DC") }.associateBy { it.ma }
        assertEquals(setOf("khtn8hoa"), de.getValue("KCK1-DC1").denBai.keys)
        assertEquals(setOf("khtn8li"), de.getValue("KCK1-DC2").denBai.keys)
        assertEquals((2..12).toSet(), de.getValue("KCK1-DC1").cacBai)
        assertEquals(setOf(13, 15, 17, 18, 19), de.getValue("KCK1-DC2").cacBai)
        de.values.forEach { assertEquals(it.ma, "CK1", vn.huytl.homeworkgate.data.GiaiDe.kyCua(it)) }
    }

    /**
     * De cuong on cuoi ki 2 KHTN (11/10/2026): mot de Li, mot de Sinh, nam trong nhom cuoi ky II. Gan
     * het cau in lai cau cua de giua ki 2 so 5, cuoi ki 2 so 3, so 4 nen la cau trung, pham vi lay tu
     * bai_sgk cua cau goc.
     */
    @Test
    fun de_cuong_khtn_hoc_ki_2_tach_theo_mang() {
        val de = cua(LichKiemTra.KHTN).filter { it.ma.startsWith("KCK2-DC") }.associateBy { it.ma }
        assertEquals(setOf("khtn8li"), de.getValue("KCK2-DC1").denBai.keys)
        assertEquals(setOf("khtn8sinh"), de.getValue("KCK2-DC2").denBai.keys)
        assertEquals(setOf(22, 23, 24, 25, 26, 28), de.getValue("KCK2-DC1").cacBai)
        assertEquals(setOf(33, 35, 37, 39, 40, 41, 42, 43, 44, 46, 47), de.getValue("KCK2-DC2").cacBai)
        de.values.forEach { assertEquals(it.ma, "CK2", vn.huytl.homeworkgate.data.GiaiDe.kyCua(it)) }
    }

    @Test
    fun moi_anh_cua_de_co_that_trong_assets() {
        fun co(duong: String) = runCatching { context.assets.open("hinh/$duong").use { it.read() >= 0 } }.getOrDefault(false)
        DeThi.tatCa(context).filter { !it.laTiengAnh }.forEach { de ->
            de.cacMuc.forEach { m ->
                (m.hinhGoiY + m.hinhDayDu).forEach { assertTrue("${de.ma} ${m.nhan}: thieu anh $it", co(it)) }
                assertTrue("${de.ma} ${m.nhan}: co hinh day du thi phai co hinh goi y", m.hinhDayDu.isEmpty() || m.hinhGoiY.isNotEmpty())
            }
            kho.cacCauTheoId(de.cauIds).forEach { c ->
                c.hinh.forEach { assertTrue("${c.id}: thieu anh $it", co(it)) }
            }
        }
    }
}
