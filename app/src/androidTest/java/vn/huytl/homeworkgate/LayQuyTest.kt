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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import vn.huytl.homeworkgate.data.CongSang
import vn.huytl.homeworkgate.data.DayLog
import vn.huytl.homeworkgate.data.EndReason
import vn.huytl.homeworkgate.data.GateState
import vn.huytl.homeworkgate.data.GateStore
import vn.huytl.homeworkgate.data.GioLayQuy
import vn.huytl.homeworkgate.data.KhungQuy
import vn.huytl.homeworkgate.data.Prefs
import vn.huytl.homeworkgate.data.QuyGio
import vn.huytl.homeworkgate.dongbo.DongBo
import vn.huytl.homeworkgate.dongbo.ThiHanhLenh
import java.util.Calendar

/**
 * Le Hoa tu lay phut tu quy gio choi trong khoang Ba Huy dat, va phut cua quy chua choi het toi gio
 * ngu thi ve lai quy (anh Huy chot 28/12/2026). Xem [GioLayQuy], [QuyGio], [GateStore.endSession].
 *
 * Ngay dung trong test: 11/9/2026 thu sau, 12/9 thu bay, 13/9 chu nhat.
 *
 * CAN THAN: bo test nay xoa sach prefs. Dung chay tren tablet cua Le Hoa.
 */
@RunWith(AndroidJUnit4::class)
class LayQuyTest {

    private lateinit var context: Context
    private lateinit var prefs: Prefs
    private lateinit var gate: GateStore

    private val phut = 60_000L

    private fun at(ngay: Int, gio: Int, p: Int, giay: Int = 0): Long = Calendar.getInstance().apply {
        set(2026, Calendar.SEPTEMBER, ngay, gio, p, giay)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** Dong ho tuong doi di cung nhip voi dong ho tuong, bat dau tu 17:00 thu bay. */
    private fun el(now: Long): Long = 1_000L + (now - at(12, 17, 0))

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        prefs = Prefs.get(context)
        prefs.raw().edit().clear().commit()
        CongSang.xoaHet(context)
        prefs.hardStopMinuteOfDay = 22 * 60
        prefs.gioDayMinuteOfDay = 6 * 60
        gate = GateStore(context)
        GateStore.manHinhSangThu = true
    }

    @After
    fun tearDown() {
        GateStore.manHinhSangThu = null
        GateStore.lanBatThu = null
        CongSang.xoaHet(context)
        gate.endSession(EndReason.PARENT_REVOKED)
        prefs.quyGio = 0
    }

    /** Lay [so] phut tu quy luc [now] roi bam Bat dau. */
    private fun layRoiChoi(now: Long, so: Int) {
        assertEquals(so, QuyGio.lay(context, so, now).cap)
        assertNotNull(gate.start(now, el(now)))
    }

    // ------------------------------------------------------------- khoang duoc lay

    @Test
    fun khoang_mac_dinh_mo_17h_thu_bay_dong_20h_chu_nhat() {
        val k = GioLayQuy.MAC_DINH
        assertFalse(GioLayQuy.trong(k, at(11, 18, 0)))
        assertFalse(GioLayQuy.trong(k, at(12, 16, 59, 59)))
        assertTrue(GioLayQuy.trong(k, at(12, 17, 0)))
        assertTrue(GioLayQuy.trong(k, at(13, 0, 0)))
        assertTrue(GioLayQuy.trong(k, at(13, 19, 59, 59)))
        assertFalse(GioLayQuy.trong(k, at(13, 20, 0)))
        assertFalse(GioLayQuy.trong(k, at(14, 8, 0)))
        assertFalse(GioLayQuy.trong(k.copy(bat = false), at(12, 18, 0)))
    }

    @Test
    fun khoang_trong_mot_ngay_va_khoang_vat_qua_ca_tuan() {
        val thuTu = KhungQuy(true, Calendar.WEDNESDAY, 18 * 60, Calendar.WEDNESDAY, 19 * 60)
        assertTrue(GioLayQuy.trong(thuTu, at(9, 18, 30)))
        assertFalse(GioLayQuy.trong(thuTu, at(9, 19, 0)))
        assertFalse(GioLayQuy.trong(thuTu, at(10, 18, 30)))
        // Ket thuc truoc bat dau trong cung ngay: gan tron mot tuan, chi ho mot tieng.
        val nguoc = KhungQuy(true, Calendar.WEDNESDAY, 19 * 60, Calendar.WEDNESDAY, 18 * 60)
        assertFalse(GioLayQuy.trong(nguoc, at(9, 18, 30)))
        assertTrue(GioLayQuy.trong(nguoc, at(9, 19, 0)))
        assertTrue(GioLayQuy.trong(nguoc, at(12, 3, 0)))
    }

    @Test
    fun lan_doi_ke_tiep_de_man_chinh_ve_lai() {
        val k = GioLayQuy.MAC_DINH
        assertEquals(at(12, 17, 0), GioLayQuy.lucDoi(k, at(11, 9, 0)))
        assertEquals(at(13, 20, 0), GioLayQuy.lucDoi(k, at(12, 17, 0)))
        assertEquals(at(19, 17, 0), GioLayQuy.lucDoi(k, at(13, 20, 0)))
        assertNull(GioLayQuy.lucDoi(k.copy(bat = false), at(13, 20, 0)))
    }

    @Test
    fun chu_cua_hang_quy_theo_tung_luc() {
        assertEquals("Lấy được từ 17:00 thứ bảy", QuyGio.tinhTrang(context, at(11, 18, 0)).chu)
        val duoc = QuyGio.tinhTrang(context, at(12, 18, 0))
        assertTrue(duoc.layDuoc)
        assertEquals("Lấy được tới 20:00 chủ nhật", duoc.chu)
        // Dem thu bay nam trong khoang nhung dang gio ngu: noi gio day.
        val dem = QuyGio.tinhTrang(context, at(12, 23, 0))
        assertFalse(dem.layDuoc)
        assertEquals("Đang giờ ngủ, lấy được từ 06:00", dem.chu)
        assertEquals("Lấy được từ 17:00 thứ bảy", QuyGio.tinhTrang(context, at(13, 23, 0)).chu)
        prefs.gioLayQuy = GioLayQuy.MAC_DINH.copy(bat = false)
        assertEquals("Ba Huy đang tắt phần tự lấy", QuyGio.tinhTrang(context, at(12, 18, 0)).chu)
    }

    // ------------------------------------------------------------- lenh cai dat

    @Test
    fun lenh_doi_khoang_luu_lai_va_len_ban_sao() {
        // Firestore tra so nguyen ve dang Long.
        val tra = ThiHanhLenh.doiCaiDat(
            context, "gioLayQuy",
            mapOf("bat" to true, "tuThu" to 6L, "tu" to 1080L, "toiThu" to 1L, "toi" to 1230L)
        )
        assertEquals("Lê Hòa tự lấy quỹ từ 18:00 thứ sáu tới 20:30 chủ nhật mỗi tuần.", tra)
        val moi = KhungQuy(true, 6, 1080, 1, 1230)
        assertEquals(moi, prefs.gioLayQuy)
        assertEquals(GioLayQuy.thanhMap(moi), DongBo.banCaiDat(context)["gioLayQuy"])
    }

    @Test
    fun lenh_sai_thi_giu_khoang_cu() {
        val sai = mapOf("bat" to true, "tuThu" to 7L, "tu" to 1020L, "toiThu" to 7L, "toi" to 1020L)
        assertTrue(ThiHanhLenh.doiCaiDat(context, "gioLayQuy", sai).contains("phải khác"))
        ThiHanhLenh.doiCaiDat(context, "gioLayQuy", "bay")
        ThiHanhLenh.doiCaiDat(context, "gioLayQuy", mapOf("tuThu" to 9L))
        assertEquals(GioLayQuy.MAC_DINH, prefs.gioLayQuy)
    }

    // ------------------------------------------------------------- lay

    @Test
    fun trong_khoang_thi_lay_duoc_ngoai_khoang_thi_khong() {
        prefs.quyGio = 85
        val ngoai = QuyGio.lay(context, 30, at(11, 18, 0))
        assertEquals(0, ngoai.cap)
        assertEquals("Chưa lấy được. Lấy được từ 17:00 thứ bảy.", ngoai.loi)
        assertEquals(85, prefs.quyGio)

        val kq = QuyGio.lay(context, 30, at(12, 17, 0))
        assertEquals(30, kq.cap)
        assertEquals(55, kq.conLai)
        assertEquals(55, prefs.quyGio)
        assertEquals(GateState.GRANTED, gate.state)
        assertEquals(30, gate.grantedMinutes)
        assertTrue(DayLog.today(context).contains("Lê Hòa lấy 30 phút từ quỹ giờ chơi, quỹ còn 55 phút"))
        // Het khoang luc hop con mo: xet lai luc bam.
        assertEquals(0, QuyGio.lay(context, 5, at(13, 20, 0)).cap)
    }

    @Test
    fun ngoai_khoang_ba_huy_van_cap_duoc() {
        prefs.gioLayQuy = GioLayQuy.MAC_DINH.copy(bat = false)
        prefs.hardStopMinuteOfDay = (phutBayGio() + 180) % 1440
        prefs.gioDayMinuteOfDay = (phutBayGio() + 240) % 1440
        prefs.quyGio = 20
        assertEquals(20, QuyGio.cap(context, null).cap)
    }

    private fun phutBayGio(): Int =
        Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }

    @Test
    fun lay_luc_dang_giu_phieu_thi_cong_don() {
        val t = at(12, 18, 0)
        gate.approve(t, wantedMinutes = 12)
        prefs.quyGio = 40
        assertEquals(30, QuyGio.lay(context, 30, t).cap)
        assertEquals(42, gate.grantedMinutes)
    }

    @Test
    fun phieu_day_600_phut_thi_phan_thua_o_lai_quy() {
        val t = at(12, 18, 0)
        gate.approve(t, wantedMinutes = 590, useQuota = false)
        prefs.quyGio = 40
        assertEquals(10, QuyGio.lay(context, 40, t).cap)
        assertEquals(30, prefs.quyGio)
        assertEquals(600, gate.grantedMinutes)
        assertEquals(0, QuyGio.lay(context, 5, t).cap)
        assertEquals(30, prefs.quyGio)
    }

    // ------------------------------------------------------------- tra ve quy

    @Test
    fun dang_choi_toi_gio_ngu_thi_phan_chua_choi_ve_quy() {
        prefs.quyGio = 85
        layRoiChoi(at(12, 21, 40), 30)
        assertEquals(EndReason.HARD_STOP, gate.tick(at(12, 22, 0), el(at(12, 22, 0))))
        assertEquals(65, prefs.quyGio)
        assertEquals("Tới giờ ngủ còn 10 phút, đã trả về quỹ", QuyGio.chuTraVe(context, at(12, 22, 1)))
        assertEquals("Tối qua còn 10 phút, đã trả về quỹ", QuyGio.chuTraVe(context, at(13, 8, 0)))
        assertNull(QuyGio.chuTraVe(context, at(14, 8, 0)))
        assertTrue(DayLog.today(context).contains("Tới giờ ngủ còn 10 phút lấy từ quỹ, trả về quỹ giờ chơi, quỹ còn 65 phút"))
        // Lay lan moi thi thoi nhac lan tra cu.
        QuyGio.lay(context, 5, at(13, 9, 0))
        assertNull(QuyGio.chuTraVe(context, at(13, 9, 1)))
    }

    @Test
    fun sang_hom_sau_moi_cat_phien_thi_van_tinh_theo_luc_toi_gio_ngu() {
        prefs.quyGio = 30
        layRoiChoi(at(12, 21, 40), 30)
        val sang = at(13, 6, 30)
        assertEquals(EndReason.HARD_STOP, gate.tick(sang, el(sang)))
        assertEquals(10, prefs.quyGio)
    }

    @Test
    fun tam_dung_hay_chua_bam_bat_dau_toi_gio_ngu_cung_ve_quy() {
        prefs.quyGio = 50
        layRoiChoi(at(12, 21, 0), 30)
        gate.pause(now = at(12, 21, 10), nowElapsed = el(at(12, 21, 10)))
        assertEquals(EndReason.HARD_STOP, gate.tick(at(12, 22, 0), el(at(12, 22, 0))))
        assertEquals(40, prefs.quyGio)

        assertEquals(25, QuyGio.lay(context, 25, at(13, 10, 0)).cap)
        assertEquals(15, prefs.quyGio)
        assertEquals(EndReason.NEVER_STARTED, gate.tick(at(13, 22, 0), el(at(13, 22, 0))))
        assertEquals(40, prefs.quyGio)
        assertEquals(GateState.LOCKED, gate.state)
    }

    @Test
    fun khoi_dong_lai_qua_gio_ngu_thi_phan_quy_cung_ve() {
        prefs.quyGio = 60
        GateStore.lanBatThu = 7
        layRoiChoi(at(12, 21, 30), 60)
        gate.tick(at(12, 21, 40), el(at(12, 21, 40)))
        GateStore.lanBatThu = 8
        assertEquals(EndReason.REBOOT, gate.tick(at(12, 22, 30), 5_000L))
        assertEquals(50, prefs.quyGio)
    }

    @Test
    fun khoi_dong_lai_trong_gio_choi_thi_giu_phieu_roi_toi_gio_ngu_moi_ve_quy() {
        prefs.quyGio = 60
        GateStore.lanBatThu = 7
        layRoiChoi(at(12, 20, 0), 60)
        gate.tick(at(12, 20, 20), el(at(12, 20, 20)))
        GateStore.lanBatThu = 8
        assertNull(gate.tick(at(12, 20, 25), 5_000L))
        assertEquals(GateState.PAUSED, gate.state)
        assertEquals(0, prefs.quyGio)
        assertEquals(EndReason.HARD_STOP, gate.tick(at(12, 22, 0), 95 * phut))
        assertEquals(40, prefs.quyGio)
    }

    @Test
    fun phut_khac_choi_truoc_phut_cua_quy_choi_sau() {
        // 20 phut bai tap, them 30 phut quy: choi 25 phut thi het phan bai tap va 5 phut quy.
        val t = at(12, 21, 35)
        prefs.quyGio = 30
        gate.approve(t, wantedMinutes = 20)
        layRoiChoi(t, 30)
        assertEquals(EndReason.HARD_STOP, gate.tick(at(12, 22, 0), el(at(12, 22, 0))))
        assertEquals(25, prefs.quyGio)
    }

    @Test
    fun phut_bai_tap_khong_bao_gio_vao_quy() {
        val t = at(12, 21, 40)
        gate.approve(t, wantedMinutes = 60)
        gate.start(t, el(t))
        gate.tick(at(12, 22, 0), el(at(12, 22, 0)))
        assertEquals(0, prefs.quyGio)
        assertNull(QuyGio.chuTraVe(context, at(12, 22, 1)))

        // 10 phut quy da choi mot phan roi cong 40 phut bai tap: chi phan quy con lai moi ve.
        prefs.gioLayQuy = GioLayQuy.MAC_DINH.copy(toi = 22 * 60)
        val s = at(13, 21, 30)
        prefs.quyGio = 10
        layRoiChoi(s, 10)
        assertNotNull(gate.extend(40, at(13, 21, 35), el(at(13, 21, 35))))
        gate.tick(at(13, 22, 0), el(at(13, 22, 0)))
        assertEquals(5, prefs.quyGio)
    }

    @Test
    fun cong_quy_vao_phien_dang_choi_roi_toi_gio_ngu() {
        val t = at(12, 21, 40)
        gate.approve(t, wantedMinutes = 10)
        gate.start(t, el(t))
        assertNotNull(gate.extend(30, at(12, 21, 45), el(at(12, 21, 45)), tuQuy = true))
        gate.tick(at(12, 22, 0), el(at(12, 22, 0)))
        // 40 phut, choi 20: het 10 phut bai tap va 10 phut quy.
        assertEquals(20, prefs.quyGio)
    }

    @Test
    fun ba_huy_khoa_may_hay_choi_het_thi_khong_ve_quy() {
        prefs.quyGio = 30
        layRoiChoi(at(12, 18, 0), 20)
        gate.endSession(EndReason.PARENT_REVOKED, at(12, 18, 5), el(at(12, 18, 5)))
        assertEquals(10, prefs.quyGio)

        layRoiChoi(at(12, 19, 0), 10)
        assertEquals(EndReason.RAN_OUT, gate.tick(at(12, 19, 11), el(at(12, 19, 11))))
        assertEquals(0, prefs.quyGio)
        assertEquals(0L, gate.msQuyDangGiu(at(12, 19, 11), el(at(12, 19, 11))))
    }

    @Test
    fun ba_huy_bot_thi_chi_phan_con_lai_ve_quy() {
        prefs.quyGio = 30
        assertEquals(30, QuyGio.lay(context, 30, at(12, 18, 0)).cap)
        gate.bot(20, at(12, 18, 1), el(at(12, 18, 1)))
        gate.tick(at(12, 22, 0), el(at(12, 22, 0)))
        assertEquals(10, prefs.quyGio)
    }

    @Test
    fun cat_phien_hai_lan_thi_chi_tra_mot_lan() {
        prefs.quyGio = 30
        layRoiChoi(at(12, 21, 50), 30)
        val ngu = at(12, 22, 0)
        gate.endSession(EndReason.HARD_STOP, ngu, el(ngu))
        gate.endSession(EndReason.HARD_STOP, ngu, el(ngu))
        GateStore(context).tick(ngu, el(ngu))
        assertEquals(20, prefs.quyGio)
    }

    @Test
    fun phieu_quy_khong_dung_thi_so_dem_cua_ngay_khong_doi() {
        val t = at(12, 18, 0)
        gate.approve(t, wantedMinutes = 15)
        prefs.quyGio = 30
        QuyGio.lay(context, 30, t)
        assertEquals(15, gate.phutDaDuyetHomNay(t))
        gate.tick(at(12, 22, 0), el(at(12, 22, 0)))
        // 15 phut bai tap tra lai so dem cua ngay nhu truoc, 30 phut quy ve quy.
        assertEquals(0, gate.phutDaDuyetHomNay(at(12, 22, 0)))
        assertEquals(30, prefs.quyGio)
    }
}
