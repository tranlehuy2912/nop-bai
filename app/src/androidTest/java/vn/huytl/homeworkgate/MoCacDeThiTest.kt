package vn.huytl.homeworkgate

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import vn.huytl.homeworkgate.data.DayLog
import vn.huytl.homeworkgate.data.GiaiDe
import vn.huytl.homeworkgate.data.Prefs
import vn.huytl.homeworkgate.dongbo.ThiHanhLenh
import vn.huytl.homeworkgate.kho.DeGiai
import vn.huytl.homeworkgate.kho.HocToi
import vn.huytl.homeworkgate.kho.KhoBai
import vn.huytl.homeworkgate.kho.NganHang
import vn.huytl.homeworkgate.kho.PhanHoc
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Ba Huy mo nhieu de thi mot lan (lenh MOCACDETHI, chot 8/12/2026). Xem [ThiHanhLenh.moCacDeThi].
 *
 * CAN THAN: cung kieu [DongDeThiTest]: ghi moc Unit Tieng Anh va de vao kho that tren may, roi tra
 * lai moc cu, nhat ky hom nay, va xoa moi de no tao. Ngay cua test dat o nam 2099.
 */
@RunWith(AndroidJUnit4::class)
class MoCacDeThiTest {

    private lateinit var context: Context
    private lateinit var kho: KhoBai
    private var unitCu: Set<Int>? = null
    private var nhatKyCu: Pair<Int, String?> = 0 to null

    /** Toi thu Ba 20/10/2099. */
    private val toi = LocalDateTime.of(2099, 10, 20, 19, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val motPhut = 60_000L

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        NganHang.napNeuCan(context)
        kho = KhoBai.get(context)
        unitCu = HocToi.daHoc(context, PhanHoc.TIENG_ANH)
        // Unit 1: de giua ki 1 chua toi pham vi, Ba Huy van mo duoc.
        MocThu.datUnit(context, 1)
        val sp = Prefs.get(context).raw()
        nhatKyCu = sp.getInt(DayLog.K_DAY, 0) to sp.getString(DayLog.K_TEXT, null)
    }

    @After
    fun tearDown() {
        cacDeTest().forEach { kho.xoaDe(it.id) }
        MocThu.dat(context, PhanHoc.TIENG_ANH, unitCu)
        Prefs.get(context).raw().edit()
            .putInt(DayLog.K_DAY, nhatKyCu.first)
            .putString(DayLog.K_TEXT, nhatKyCu.second)
            .commit()
    }

    /** Moi de thi test nay tao: tao trong nam 2099. */
    private fun cacDeTest(): List<DeGiai> =
        kho.cacDeTu(toi - 2 * 24 * 60 * motPhut).filter { it.loai == GiaiDe.LOAI_DE_THI }

    private fun dangMo(bayGio: Long) =
        GiaiDe.dangMo(context, bayGio).mapNotNull { GiaiDe.maDeThi(it) }.toSet()

    @Test
    fun mo_nhieu_de_mot_lan_tra_loi_gop_mot_cau() {
        val chu = ThiHanhLenh.moCacDeThi(context, listOf("GK1-2", "GK1-3", "CK1-1", "GK1-2"), toi)
        assertEquals(
            "Đã mở 3 đề Tiếng Anh: Đề giữa kì 1 số 2, Đề giữa kì 1 số 3, Đề cuối kì 1 số 1.",
            chu
        )
        assertEquals("ca de chua toi pham vi cung mo, ma trung chi mo mot lan", setOf("GK1-2", "GK1-3", "CK1-1"), dangMo(toi + motPhut))
        assertEquals(3, cacDeTest().size)
    }

    @Test
    fun de_khong_mo_duoc_thi_ghi_ly_do() {
        // GK1-1 nop luc 18:00 cung ngay: hom nay khong mo lai.
        val cu = GiaiDe.moDeThi(context, "GK1-1", choBa = true, bayGio = toi - 2 * 60 * motPhut).de!!
        kho.luuDe(cu.copy(batDau = toi - 100 * motPhut, nopLuc = toi - 60 * motPhut, saoDat = 0))

        val chu = ThiHanhLenh.moCacDeThi(context, listOf("GK1-1", "GK1-2", "GK9-9"), toi)
        assertTrue(chu, chu.startsWith("Đã mở 1 đề Tiếng Anh: Đề giữa kì 1 số 2. Không mở được 2 đề: "))
        assertTrue(chu, chu.contains("Đề giữa kì 1 số 1 vừa làm hôm nay"))
        assertTrue(chu, chu.contains("Máy không có đề GK9-9."))
        assertEquals(setOf("GK1-2"), dangMo(toi + motPhut))
    }

    @Test
    fun mo_dung_mot_de_thi_tra_loi_nhu_lenh_mo_mot_de() {
        val chu = ThiHanhLenh.moCacDeThi(context, listOf("GK1-2"), toi)
        assertTrue(chu, chu.startsWith("Đã mở Đề giữa kì 1 số 2 Tiếng Anh ("))
        assertTrue(chu, chu.endsWith("Lê Hòa vào Luyện tập để làm."))
    }

    @Test
    fun thieu_ma_thi_khong_mo_gi() {
        assertEquals("Lệnh thiếu mã đề, máy không mở đề nào.", ThiHanhLenh.moCacDeThi(context, emptyList<String>(), toi))
        assertEquals("Lệnh thiếu mã đề, máy không mở đề nào.", ThiHanhLenh.moCacDeThi(context, null, toi))
        assertEquals("Lệnh thiếu mã đề, máy không mở đề nào.", ThiHanhLenh.moCacDeThi(context, listOf(" ", 3L), toi))
        assertTrue(cacDeTest().isEmpty())
    }
}
