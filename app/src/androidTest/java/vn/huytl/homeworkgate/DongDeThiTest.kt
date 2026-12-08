package vn.huytl.homeworkgate

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
 * Ba Huy dong mot de thi tu Bang dieu khien (lenh DONGDETHI, chot 8/12/2026): chi dong de con
 * chua bat dau, de da dong thi tablet khong tu mo lai, mo tay lai thi thanh de thuong. Xem
 * [GiaiDe.dongDeThi].
 *
 * CAN THAN: cung kieu [DeThiTest]: ghi moc Unit Tieng Anh va de vao kho that tren may, roi tra
 * lai moc cu, nhat ky hom nay, so de da dong, va xoa moi de no tao. Ngay cua test dat o nam 2099:
 * truy van ra de trong KhoBai chi chan mot phia, ngay gan lich that thi de that tren may lot vao.
 */
@RunWith(AndroidJUnit4::class)
class DongDeThiTest {

    private lateinit var context: Context
    private lateinit var kho: KhoBai
    private var unitCu: Set<Int>? = null
    private var daDongCu: Set<String>? = null
    private val deDaTao = mutableListOf<String>()
    private var nhatKyCu: Pair<Int, String?> = 0 to null

    /** Toi thu Ba 20/10/2099. */
    private val toi = LocalDateTime.of(2099, 10, 20, 19, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val motPhut = 60_000L

    private fun spDong() = context.getSharedPreferences(GiaiDe.FILE_DE_DONG, Context.MODE_PRIVATE)

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        NganHang.napNeuCan(context)
        kho = KhoBai.get(context)
        unitCu = HocToi.daHoc(context, PhanHoc.TIENG_ANH)
        MocThu.datUnit(context, 3)
        daDongCu = spDong().getStringSet(GiaiDe.K_DA_DONG, null)?.toSet()
        spDong().edit().remove(GiaiDe.K_DA_DONG).commit()
        val sp = Prefs.get(context).raw()
        nhatKyCu = sp.getInt(DayLog.K_DAY, 0) to sp.getString(DayLog.K_TEXT, null)
    }

    @After
    fun tearDown() {
        deDaTao.forEach { kho.xoaDe(it) }
        MocThu.dat(context, PhanHoc.TIENG_ANH, unitCu)
        spDong().edit().apply {
            if (daDongCu == null) remove(GiaiDe.K_DA_DONG) else putStringSet(GiaiDe.K_DA_DONG, daDongCu)
        }.commit()
        Prefs.get(context).raw().edit()
            .putInt(DayLog.K_DAY, nhatKyCu.first)
            .putString(DayLog.K_TEXT, nhatKyCu.second)
            .commit()
    }

    /** De Tieng Anh tablet tu mo luc [bayGio]. De mon khac (neu may co moc) van vao [deDaTao] de xoa. */
    private fun tuMo(bayGio: Long): DeGiai? =
        GiaiDe.taoDeThi(context, bayGio).also { ds -> deDaTao += ds.map { it.id } }
            .firstOrNull { it.mon == PhanHoc.TIENG_ANH }

    private fun moTay(ma: String, choBa: Boolean, bayGio: Long): GiaiDe.MoDeThi =
        GiaiDe.moDeThi(context, ma, choBa, bayGio).also { kq -> kq.de?.let { if (it.id !in deDaTao) deDaTao += it.id } }

    private fun dangMo(ma: String, bayGio: Long) =
        GiaiDe.dangMo(context, bayGio).any { GiaiDe.maDeThi(it) == ma }

    private fun tinhTrang(ma: String, bayGio: Long) =
        GiaiDe.tinhTrangDeThi(context, bayGio).first { it.de.ma == ma }

    @Test
    fun dong_de_chua_bat_dau_thi_bien_mat_va_tablet_khong_tu_mo_lai() {
        val de = tuMo(toi)
        assertEquals("Unit 3: tablet tu mo de giua ki 1 so 1", "GK1-1", de?.let { GiaiDe.maDeThi(it) })

        val kq = GiaiDe.dongDeThi(context, "GK1-1", toi + motPhut)
        assertNull(kq.loi)
        assertEquals(de!!.id, kq.de?.id)
        assertFalse("dong roi thi khong con dang mo", dangMo("GK1-1", toi + 2 * motPhut))
        assertEquals("de van nam trong kho, chi het han", toi + motPhut, kho.deTheoId(de.id)?.hetHan)

        val tt = tinhTrang("GK1-1", toi + 2 * motPhut)
        assertEquals("chua nop nen la mo duoc", GiaiDe.TT_SAN, tt.trangThai)
        assertTrue("dien thoai biet de da dong", tt.daDong)
        assertFalse(tinhTrang("GK1-2", toi + 2 * motPhut).daDong)

        val sau = tuMo(toi + 3 * motPhut)
        assertNotNull("mon do lai duoc tu mo de khac", sau)
        assertNotEquals("nhung khong mo lai chinh de da dong", "GK1-1", GiaiDe.maDeThi(sau!!))
        assertTrue(DayLog.today(context).contains("Ba Huy đóng"))
    }

    @Test
    fun khong_dong_de_con_da_bat_dau() {
        val de = moTay("GK1-2", choBa = true, bayGio = toi).de!!
        kho.luuDe(de.copy(batDau = toi + motPhut))

        val kq = GiaiDe.dongDeThi(context, "GK1-2", toi + 2 * motPhut)
        assertNull(kq.de)
        assertTrue(kq.loi.orEmpty(), kq.loi.orEmpty().contains("đã bắt đầu"))
        assertTrue("de dang lam giu nguyen", dangMo("GK1-2", toi + 3 * motPhut))
        assertFalse(GiaiDe.cacDeDaDong(context).contains("GK1-2"))
    }

    @Test
    fun dong_de_khong_dang_mo_thi_noi_ro() {
        val kq = GiaiDe.dongDeThi(context, "GK1-3", toi)
        assertNull(kq.de)
        assertTrue(kq.loi.orEmpty(), kq.loi.orEmpty().contains("không đang mở"))
        assertNull(GiaiDe.dongDeThi(context, "GK9-9", toi).de)
        assertTrue(GiaiDe.cacDeDaDong(context).isEmpty())
    }

    @Test
    fun mo_tay_lai_thi_de_thanh_de_thuong() {
        moTay("GK1-2", choBa = true, bayGio = toi).de!!
        assertNotNull(GiaiDe.dongDeThi(context, "GK1-2", toi + motPhut).de)
        assertTrue(GiaiDe.cacDeDaDong(context).contains("GK1-2"))

        val lai = moTay("GK1-2", choBa = false, bayGio = toi + 2 * motPhut)
        assertNotNull("Le Hoa tu mo lai duoc de Ba Huy da dong", lai.de)
        assertFalse(GiaiDe.cacDeDaDong(context).contains("GK1-2"))
        assertFalse(tinhTrang("GK1-2", toi + 3 * motPhut).daDong)
        assertEquals(GiaiDe.TT_MO, tinhTrang("GK1-2", toi + 3 * motPhut).trangThai)
    }

    /**
     * Man de dang mo (chua bam Bat dau) giu mot ban de cu trong bo nho. Ba Huy dong de roi con moi
     * bam Bat dau: khong duoc bat dau, va khong duoc ghi de han cu len de da dong.
     */
    @Test
    fun bam_bat_dau_sau_khi_ba_dong_thi_khong_bat_dau() {
        val trongMan = moTay("GK1-1", choBa = true, bayGio = toi).de!!
        assertNotNull(GiaiDe.dongDeThi(context, "GK1-1", toi + motPhut).de)

        val sau = GiaiDe.batDau(context, trongMan, toi + 2 * motPhut)
        assertFalse(sau.daBatDau)
        val trongKho = kho.deTheoId(trongMan.id)!!
        assertFalse(trongKho.daBatDau)
        assertEquals("han van la luc dong", toi + motPhut, trongKho.hetHan)
        assertFalse(dangMo("GK1-1", toi + 3 * motPhut))
    }

    @Test
    fun lenh_tra_loi_ten_de_va_noi_khong_tu_mo_lai() {
        moTay("GK1-3", choBa = true, bayGio = System.currentTimeMillis())
        val chu = ThiHanhLenh.dongDeThi(context, "GK1-3")
        assertEquals("Đã đóng Đề giữa kì 1 số 3 Tiếng Anh. Tablet không tự mở lại đề này.", chu)
        assertEquals("Lệnh thiếu mã đề, máy không đóng đề nào.", ThiHanhLenh.dongDeThi(context, " "))
    }
}
