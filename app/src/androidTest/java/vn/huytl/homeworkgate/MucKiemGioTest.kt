package vn.huytl.homeworkgate

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import vn.huytl.homeworkgate.data.HocThuoc
import vn.huytl.homeworkgate.data.LuatCongGio
import vn.huytl.homeworkgate.data.LuatGhep
import vn.huytl.homeworkgate.data.LuatTuVung
import vn.huytl.homeworkgate.data.MucKiemGio
import vn.huytl.homeworkgate.data.Prefs
import vn.huytl.homeworkgate.dongbo.DongBo
import vn.huytl.homeworkgate.dongbo.MucKiem
import vn.huytl.homeworkgate.dongbo.ThiHanhLenh

/**
 * Muc toi da tung phan kiem gio, Ba Huy chinh tren Bang dieu khien (29/12/2026). Tra lai cau hinh cu
 * sau khi chay, nhu [CaiDatLenhTest].
 */
@RunWith(AndroidJUnit4::class)
class MucKiemGioTest {

    private lateinit var context: Context
    private lateinit var cu: Map<String, Int>

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        cu = Prefs.get(context).mucKiemGio
        Prefs.get(context).mucKiemGio = MucKiem.MAC_DINH
    }

    @After
    fun tearDown() {
        Prefs.get(context).mucKiemGio = cu
    }

    private fun lenh(vararg m: Pair<String, Any>) = ThiHanhLenh.doiCaiDat(context, MucKiem.TEN, mapOf(*m))

    @Test
    fun luc_moi_cai_la_cac_so_cu() {
        assertEquals(120, LuatCongGio.TRAN_TREN_MAY)
        assertEquals(30, LuatCongGio.TRAN_ON_MOI_NGAY)
        assertEquals(45, LuatCongGio.TRAN_ANH)
        assertEquals(20, HocThuoc.TRAN_PHUT_MOI_NGAY)
        assertEquals(30 * 60, LuatTuVung.GIAY_TRAN_MOI_NGAY)
        assertEquals(245, LuatCongGio.TRAN_NGAY)
    }

    /** Vi du anh Huy dua: On lai toi da 30, de 50% thi cong 15, lam ra 80 thi 65 vao quy. */
    @Test
    fun de_50_phan_tram_thi_on_lai_cong_15_con_lai_vao_quy() {
        assertEquals("Kiếm giờ chơi: mỗi phần cộng trong ngày 50% mức tối đa.", lenh("phanTram" to 50L))
        assertEquals(15, LuatCongGio.TRAN_ON_MOI_NGAY)
        assertEquals(15 to 65, LuatGhep.chiaTran(80, 0, LuatCongGio.TRAN_ON_MOI_NGAY))
        assertEquals(60, LuatCongGio.TRAN_TREN_MAY)
        assertEquals(22, LuatCongGio.TRAN_ANH)
        assertEquals(60 + 15 + 15 + 10 + 22, LuatCongGio.TRAN_NGAY)
    }

    @Test
    fun doi_mot_phan_thi_phan_khac_giu_nguyen_va_ban_sao_co_so_moi() {
        assertEquals("Ôn lại câu đến hẹn: tối đa 40 phút mỗi ngày.", lenh("onLai" to 40L))
        assertEquals(40, LuatCongGio.TRAN_ON_MOI_NGAY)
        assertEquals(120, LuatCongGio.TRAN_TREN_MAY)
        @Suppress("UNCHECKED_CAST")
        val ban = DongBo.banCaiDat(context)[MucKiem.TEN] as Map<String, Int>
        assertEquals(40, ban[MucKiem.ON_LAI])
        assertEquals(100, ban[MucKiem.PHAN_TRAM])

        lenh("phanTram" to 50L)
        assertEquals(
            "Kiểm tra bài: tối đa 30 phút mỗi ngày, đang để 50% nên cộng tối đa 15 phút.",
            lenh("kiemTraBai" to 30L)
        )
    }

    @Test
    fun so_sai_thi_khong_nhan() {
        assertEquals("Số phút phải từ 0 tới 240.", lenh("onLai" to 241L))
        assertEquals("Phần trăm phải từ 0 tới 100.", lenh("phanTram" to 120L))
        assertEquals("Không có phần kiếm giờ tên khac.", lenh("khac" to 5L))
        assertEquals("Giá trị không đúng dạng.", ThiHanhLenh.doiCaiDat(context, MucKiem.TEN, 5L))
        assertEquals(MucKiem.MAC_DINH, Prefs.get(context).mucKiemGio)
        assertNull(MucKiemGio.tuLenh(emptyMap<String, Int>(), MucKiem.MAC_DINH).first)
    }

    /** Kiem tra bai, tu vung dem theo giay ca ngay: 0% thi moi phut vao quy, khong phai mat. */
    @Test
    fun de_0_phan_tram_thi_kiem_tra_khong_cong_nhung_buoi_tu_vung_van_mo() {
        lenh("phanTram" to 0L)
        assertEquals(0, LuatCongGio.TRAN_NGAY)
        assertEquals(0, HocThuoc.phutThem(0, HocThuoc.giayCho(12)))
        assertEquals(0, LuatTuVung.phutThem(0, 20 * LuatTuVung.GIAY_MOI_TU))
        assertEquals(0 to 5, LuatGhep.chiaTran(5, 0, LuatCongGio.TRAN_TREN_MAY))
        // Trang Luyen tap khong danh dau "xong" khi con chua lam tu nao.
        assertTrue(LuatTuVung.GIAY_XONG_HOM_NAY >= LuatTuVung.GIAY_TOI_DA_HANG_NGAY)
    }

    /** Ha muc giua ngay: da duoc 20 phut ma muc con 15 thi lam them vao quy, khong tru nguoc. */
    @Test
    fun ha_muc_giua_ngay_khong_ra_so_am() {
        lenh("tuVung" to 15L)
        assertEquals(0, LuatTuVung.phutThem(20 * 60, 5 * 60))
        assertEquals(0 to 3, LuatGhep.chiaTran(3, 40, 30))
    }

    @Test
    fun ban_luu_hong_thi_lay_so_luc_moi_cai() {
        assertEquals(MucKiem.MAC_DINH, MucKiemGio.docJson("hong"))
        assertEquals(MucKiem.MAC_DINH, MucKiemGio.docJson(null))
        assertEquals(7, MucKiemGio.docJson("{\"onLai\":7}")[MucKiem.ON_LAI])
        val doi = MucKiem.MAC_DINH + (MucKiem.PHAN_TRAM to 0)
        assertEquals(doi, MucKiemGio.docJson(MucKiemGio.thanhJson(doi)))
    }

    @Test
    fun cau_tong_ket_noi_ca_phan_vao_quy() {
        assertEquals("Được thêm 5 phút chơi.", MucKiemGio.cauTongKet(5, 0))
        assertEquals("Được thêm 5 phút chơi. 7 phút nữa vào quỹ giờ chơi.", MucKiemGio.cauTongKet(5, 7))
        assertEquals(
            "12 phút vào quỹ giờ chơi, vì hôm nay phần này đã cộng đủ mức.", MucKiemGio.cauTongKet(0, 12)
        )
        assertEquals(
            "Được thêm 5 phút chơi, đang giờ ngủ nên 07:00 máy mới cộng.",
            MucKiemGio.cauTongKet(5, 0, "07:00")
        )
    }
}
