package vn.huytl.homeworkgate

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import vn.huytl.homeworkgate.data.CongSang
import vn.huytl.homeworkgate.data.EndReason
import vn.huytl.homeworkgate.data.GateState
import vn.huytl.homeworkgate.data.GateStore
import vn.huytl.homeworkgate.data.Prefs
import vn.huytl.homeworkgate.data.SangLai
import vn.huytl.homeworkgate.data.ViecNha
import vn.huytl.homeworkgate.dongbo.ThiHanhLenh
import vn.huytl.homeworkgate.dongbo.ThiHanhViecNha
import vn.huytl.homeworkgate.guard.ParentMode
import java.util.Calendar

/**
 * Bay cho lam Le Hoa mat phut choi, tim ra va sua ngay 28/12/2026: tat man hinh, cho choi
 * tiep tu dien thoai, viec nha va kiem tra bai trong gio ngu, doi gio ngu giua phien, mo toan
 * bo may luc dang choi, choi tiep luc con viec nha.
 *
 * CAN THAN: bo test nay xoa sach prefs. Dung chay tren tablet cua Le Hoa.
 */
@RunWith(AndroidJUnit4::class)
class MatPhutTest {

    private lateinit var context: Context
    private lateinit var prefs: Prefs
    private lateinit var gate: GateStore

    private val phut = 60_000L

    private fun at(gio: Int, p: Int): Long = Calendar.getInstance().apply {
        set(2026, Calendar.SEPTEMBER, 11, gio, p, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** Dong ho tuong doi di cung nhip voi dong ho tuong, bat dau tu 19:00. */
    private fun el(now: Long): Long = 1_000L + (now - at(19, 0))

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        prefs = Prefs.get(context)
        prefs.raw().edit().clear().commit()
        CongSang.xoaHet(context)
        prefs.hardStopMinuteOfDay = 21 * 60 + 45
        prefs.gioDayMinuteOfDay = 7 * 60
        gate = GateStore(context)
        GateStore.manHinhSangThu = true
    }

    @After
    fun tearDown() {
        GateStore.manHinhSangThu = null
        ParentMode.disable(context)
        ViecNha.xoa(context)
        CongSang.xoaHet(context)
        gate.endSession(EndReason.PARENT_REVOKED)
    }

    private fun choiTu(now: Long, soPhut: Int) {
        gate.approve(now, wantedMinutes = soPhut)
        gate.start(now, el(now))
    }

    private fun tatMan(now: Long) {
        GateStore.manHinhSangThu = false
        gate.screenOffAtWall = now
    }

    // ------------------------------------------------- tablet ngu truoc khi tu tam dung

    @Test
    fun tat_man_hinh_lau_roi_ba_huy_tam_dung_thi_khong_mat_khoang_tat() {
        choiTu(at(19, 0), 60)
        tatMan(at(19, 10))
        assertEquals(50, gate.pause(now = at(20, 10), nowElapsed = el(at(20, 10))))
        assertEquals(10 * phut, gate.msDaChoiHomNay(at(20, 11), el(at(20, 11))))
    }

    @Test
    fun tat_man_hinh_lau_roi_cho_them_thi_con_ca_phan_cu_lan_phan_moi() {
        choiTu(at(19, 0), 30)
        tatMan(at(19, 10))
        assertEquals(35, gate.extend(15, at(20, 10), el(at(20, 10))))
        assertEquals(GateState.ACTIVE, gate.state)
        // Bat man hinh len thi chay tiep, con du 35.
        val sang = at(20, 20)
        GateStore.manHinhSangThu = true
        val tat = sang - gate.screenOffAtWall
        gate.screenOffAtWall = 0L
        assertEquals(SangLai.TRA_LAI, gate.manHinhSangLai(tat, phut, sang, el(sang)))
        assertEquals(35 * phut, gate.remainingMs(sang, el(sang)))
    }

    @Test
    fun tat_man_hinh_lau_thi_nhip_xet_khong_cat_phien() {
        choiTu(at(19, 0), 30)
        tatMan(at(19, 10))
        assertNull(gate.tick(at(20, 10), el(at(20, 10))))
        assertEquals(20 * phut, gate.remainingMs(at(20, 10), el(at(20, 10))))
        // Toi gio ngu thi van cat, va chi dem 10 phut da choi.
        assertEquals(EndReason.HARD_STOP, gate.tick(at(21, 46), el(at(21, 46))))
        assertEquals(10 * phut, gate.msDaChoiHomNay(at(21, 47), el(at(21, 47))))
    }

    @Test
    fun tat_man_hinh_lau_roi_bot_hay_doi_sang_laptop_thi_tru_dung_so_da_noi() {
        choiTu(at(19, 0), 60)
        tatMan(at(19, 10))
        assertEquals(45, gate.bot(5, at(20, 10), el(at(20, 10))))
        assertEquals(45, gate.phutDoiDuoc(at(20, 10), el(at(20, 10))))
        assertEquals(15, gate.doiPhut(15, now = at(20, 10), nowElapsed = el(at(20, 10))))
        assertEquals(30 * phut, gate.remainingMs(at(20, 10), el(at(20, 10))))
    }

    @Test
    fun tra_khoang_tat_thi_khong_tra_du_phut_da_choi() {
        // Choi 10 phut cua phien 30, tat man hinh 60 phut: con 20, khong phai 30.
        choiTu(at(19, 0), 30)
        assertEquals(
            20,
            gate.pause(creditMs = 60 * phut, now = at(20, 10), nowElapsed = el(at(20, 10)), viTatManHinh = true)
        )
        assertEquals(10 * phut, gate.msDaChoiHomNay(at(20, 11), el(at(20, 11))))
    }

    @Test
    fun tat_man_hinh_duoi_mot_phut_thi_van_tinh_la_choi() {
        choiTu(at(19, 0), 30)
        tatMan(at(19, 10))
        val now = at(19, 10) + 40_000L
        assertEquals(20 * phut - 40_000L, gate.remainingMs(now, el(now)))
    }

    @Test
    fun man_hinh_vua_sang_ma_su_kien_chua_toi_thi_man_chinh_khong_cat_phien() {
        // HomeActivity.onResume goi tick truoc khi dich vu nhan duoc tin man hinh sang.
        choiTu(at(19, 0), 30)
        tatMan(at(19, 10))
        GateStore.manHinhSangThu = true
        assertNull(gate.tick(at(20, 10), el(at(20, 10))))
        assertEquals(20 * phut, gate.remainingMs(at(20, 10), el(at(20, 10))))
    }

    @Test
    fun moc_tat_cu_cua_tien_trinh_da_chet_thi_khong_duoc_choi_mien_phi() {
        choiTu(at(19, 0), 60)
        // Ghi thang vao prefs: moc do tien trinh truoc de lai, man hinh thi dang sang.
        prefs.raw().edit().putLong("screen_off_wall", at(19, 10)).commit()
        assertEquals(30 * phut, gate.remainingMs(at(19, 30), el(at(19, 30))))
        gate.nhanLaiMocTat(at(19, 30))
        assertEquals(0L, gate.screenOffAtWall)

        // Tien trinh chet roi song lai luc man hinh van tat: moc cu van dung.
        GateStore.manHinhSangThu = false
        prefs.raw().edit().putLong("screen_off_wall", at(19, 30)).commit()
        gate.nhanLaiMocTat(at(19, 40))
        GateStore.manHinhSangThu = true
        assertEquals(30 * phut, gate.remainingMs(at(20, 0), el(at(20, 0))))
    }

    // ------------------------------------------------- choi tiep tu dien thoai

    @Test
    fun chay_tiep_luc_man_hinh_tat_thi_khong_tru_phut_nao() {
        choiTu(at(19, 0), 30)
        gate.pause(now = at(19, 10), nowElapsed = el(at(19, 10)))
        GateStore.manHinhSangThu = false
        assertEquals(20, gate.resume(at(19, 20), el(at(19, 20))))
        assertEquals(20 * phut, gate.remainingMs(at(20, 20), el(at(20, 20))))
    }

    @Test
    fun cho_choi_tiep_luc_tablet_tat_man_hinh_thi_cho_bat_man_hinh_moi_chay() {
        moPhienGioThat(30)
        gate.pause()
        GateStore.manHinhSangThu = false
        val tra = ThiHanhLenh.choiTiep(context, gate)
        assertTrue(tra, tra.contains("bật màn hình lên là chạy tiếp"))
        assertEquals(GateState.PAUSED, gate.state)

        GateStore.manHinhSangThu = true
        assertEquals(SangLai.CHAY_TIEP, gate.manHinhSangLai(0L, phut))
        assertEquals(GateState.ACTIVE, gate.state)
    }

    @Test
    fun con_viec_nha_thi_chua_cho_choi_tiep() {
        moPhienGioThat(30)
        gate.pause()
        val viec = mapOf("ten" to "Quét nhà", "phut" to 10, "xong" to false)
        ViecNha.apDung(context, ViecNha.tuBan("thu-mat-phut", listOf(viec), 0L)!!)
        val tra = ThiHanhLenh.choiTiep(context, gate)
        assertTrue(tra, tra.contains("còn việc nhà chưa xong (Quét nhà)"))
        assertEquals(GateState.PAUSED, gate.state)

        ViecNha.xoa(context)
        assertTrue(ThiHanhLenh.choiTiep(context, gate).startsWith("Chơi tiếp, còn"))
        assertEquals(GateState.ACTIVE, gate.state)
    }

    @Test
    fun mo_toan_bo_may_luc_dang_choi_thi_tam_dung_va_chua_cho_choi_tiep() {
        moPhienGioThat(30)
        val giu = ParentMode.enable(context, 5)
        assertTrue("$giu", giu in 29..30)
        assertEquals(GateState.PAUSED, gate.state)
        assertFalse(gate.dungViTatManHinh())
        assertTrue(ThiHanhLenh.choiTiep(context, gate).startsWith("Máy đang mở toàn bộ"))
        assertEquals(GateState.PAUSED, gate.state)
        // Bat lan nua thi khong con phien nao de dung.
        assertNull(ParentMode.enable(context, 5))

        ParentMode.disable(context)
        assertTrue(ThiHanhLenh.choiTiep(context, gate).startsWith("Chơi tiếp, còn"))
    }

    // ------------------------------------------------- gio ngu

    @Test
    fun lui_gio_ngu_giua_phien_thi_choi_tiep_theo_gio_moi() {
        choiTu(at(21, 30), 60)
        assertEquals(15 * phut, gate.remainingMs(at(21, 30), el(at(21, 30))))
        assertEquals(15 * phut, gate.tongPhienMs())

        prefs.hardStopMinuteOfDay = 23 * 60
        assertEquals(50 * phut, gate.remainingMs(at(21, 40), el(at(21, 40))))
        assertNull(gate.tick(at(21, 50), el(at(21, 50))))
        assertEquals(60 * phut, gate.tongPhienMs())

        // Keo gio ngu len som hon thi phien dung theo gio moi.
        prefs.hardStopMinuteOfDay = 21 * 60 + 55
        assertEquals(EndReason.HARD_STOP, gate.tick(at(21, 56), el(at(21, 56))))
    }

    @Test
    fun choi_tiep_roi_tam_dung_sat_gio_ngu_thi_khong_mat_phan_vuot() {
        // Dung chuyen toi 27/12/2026: giu 16 phut, 21:32 bam Choi tiep, gio ngu 21:45.
        choiTu(at(21, 0), 16)
        gate.pause(now = at(21, 0), nowElapsed = el(at(21, 0)))
        assertEquals(13, gate.resume(at(21, 32), el(at(21, 32))))
        assertEquals(15, gate.pause(now = at(21, 33), nowElapsed = el(at(21, 33))))
    }

    @Test
    fun bot_sat_gio_ngu_thi_tru_vao_so_ba_huy_dang_thay() {
        choiTu(at(21, 35), 60)
        assertEquals(5, gate.bot(5, at(21, 35), el(at(21, 35))))
        assertEquals(5 * phut, gate.remainingMs(at(21, 35), el(at(21, 35))))
    }

    @Test
    fun viec_nha_xong_trong_gio_ngu_thi_giu_toi_sang() {
        datDangNgu()
        assertEquals(0, ThiHanhViecNha.congGio(context, gate, 20, "Rửa chén"))
        assertEquals(GateState.LOCKED, gate.state)
        assertEquals(20, CongSang.banGiu(context)["viec"])
        assertEquals(0, CongSang.banGiu(context)["bai"])

        datHetNgu()
        val daDuyet = gate.phutDaDuyetHomNay()
        CongSang.congNeuDenLuc(context)?.let { assertTrue(it, it.contains("20 phút việc nhà")) }
        assertEquals(GateState.GRANTED, gate.state)
        assertEquals(20, gate.grantedMinutes)
        assertEquals("Làm việc nhà", gate.nhanCho)
        assertEquals(20, ViecNha.phutHomNay(context))
        assertEquals(daDuyet, gate.phutDaDuyetHomNay())
        assertTrue(CongSang.cacMuc(context).isEmpty())
    }

    @Test
    fun kiem_tra_bai_trong_gio_ngu_thi_giu_toi_sang() {
        datDangNgu()
        assertTrue(CongSang.congHayGiu(context, gate, 10, "Kiểm tra bài"))
        assertEquals(10, CongSang.banGiu(context)["bai"])
        datHetNgu()
        CongSang.congNeuDenLuc(context)
        assertEquals(10, gate.grantedMinutes)
        assertEquals(10, gate.phutDaDuyetHomNay())
        // Ngoai gio ngu thi cong ngay.
        assertFalse(CongSang.congHayGiu(context, gate, 5, "Kiểm tra bài"))
        assertEquals(15, gate.grantedMinutes)
        assertTrue(CongSang.cacMuc(context).isEmpty())
    }

    // -------------------------------------------------

    /** Phien chay theo gio that cua may, gio ngu con ba tieng nua. */
    private fun moPhienGioThat(soPhut: Int) {
        datHetNgu()
        gate.approve(wantedMinutes = soPhut)
        gate.start()
        assertEquals(GateState.ACTIVE, gate.state)
    }

    private fun phutBayGio(): Int = Calendar.getInstance().let {
        it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE)
    }

    private fun datDangNgu() {
        prefs.hardStopMinuteOfDay = (phutBayGio() + 24 * 60 - 60) % (24 * 60)
        prefs.gioDayMinuteOfDay = (phutBayGio() + 60) % (24 * 60)
    }

    private fun datHetNgu() {
        prefs.hardStopMinuteOfDay = (phutBayGio() + 180) % (24 * 60)
        prefs.gioDayMinuteOfDay = (phutBayGio() + 24 * 60 - 1) % (24 * 60)
    }
}
