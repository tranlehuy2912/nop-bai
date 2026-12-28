package vn.huytl.homeworkgate.data

import org.json.JSONObject
import vn.huytl.homeworkgate.dongbo.Duong
import java.util.Calendar

/**
 * Khoang Le Hoa duoc tu lay phut tu quy gio choi: tu [tu] cua thu [tuThu] toi [toi] cua thu
 * [toiThu], phut tinh tu 0 gio. Thu la so cua Calendar.DAY_OF_WEEK: 1 chu nhat ... 7 thu bay.
 */
data class KhungQuy(val bat: Boolean, val tuThu: Int, val tu: Int, val toiThu: Int, val toi: Int)

/**
 * Gio lay quy (anh Huy chot 28/12/2026): mot khoang lien, lap lai moi tuan, Ba Huy dat o the Cai
 * dat cua Bang dieu khien (lenh CAIDAT gioLayQuy). Trong khoang do Le Hoa tu lay phut tu quy ngay
 * tren tablet, xem [QuyGio.lay]; ngoai khoang do chi Ba Huy cap duoc.
 *
 * Khoang vat qua cuoi tuan duoc: thu bay toi chu nhat la vi du dau tien, ma tuan cua
 * Calendar bat dau tu chu nhat. Dung luc [KhungQuy.toi] la het, khong lay duoc nua.
 *
 * Tablet la nguon su that nhu [KhoaHoc]: luu o Prefs.gioLayQuy, ban sao o hop/caidat.
 */
object GioLayQuy {

    /** Gia tri luc moi cai, anh Huy chot 28/12/2026: 17:00 thu bay toi 20:00 chu nhat. */
    val MAC_DINH = KhungQuy(true, Calendar.SATURDAY, 17 * 60, Calendar.SUNDAY, 20 * 60)

    private const val NGAY = 24 * 60

    /** [now] co nam trong khoang duoc lay khong. */
    fun trong(k: KhungQuy, now: Long): Boolean {
        if (!k.bat) return false
        val x = phutTrongTuan(now)
        val a = moc(k.tuThu, k.tu)
        val b = moc(k.toiThu, k.toi)
        return if (a < b) x in a until b else x >= a || x < b
    }

    /** "17:00 thứ bảy", luc mo khoang. */
    fun chuTu(k: KhungQuy): String = "${gio(k.tu)} ${ThoiKhoaBieu.tenThu(k.tuThu)}"

    /** "20:00 chủ nhật", luc het khoang. */
    fun chuToi(k: KhungQuy): String = "${gio(k.toi)} ${ThoiKhoaBieu.tenThu(k.toiThu)}"

    /** "từ 17:00 thứ bảy tới 20:00 chủ nhật", cho cau tra loi va nhat ky. */
    fun moTa(k: KhungQuy): String =
        if (k.bat) "Lê Hòa tự lấy quỹ từ ${chuTu(k)} tới ${chuToi(k)} mỗi tuần" else "Lê Hòa không tự lấy quỹ được"

    /** Lan ke tiep khoang mo hay dong, de man chinh ve lai dung luc do. null khi dang tat. */
    fun lucDoi(k: KhungQuy, now: Long): Long? {
        if (!k.bat) return null
        return minOf(lanToi(now, k.tuThu, k.tu), lanToi(now, k.toiThu, k.toi))
    }

    private fun lanToi(now: Long, thu: Int, phut: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, phut / 60)
            set(Calendar.MINUTE, phut % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        cal.add(Calendar.DAY_OF_YEAR, (thu - cal.get(Calendar.DAY_OF_WEEK) + 7) % 7)
        if (cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 7)
        return cal.timeInMillis
    }

    /** Doc ban luu trong Prefs; hong hay chua co thi lay [MAC_DINH]. */
    fun docJson(chu: String?): KhungQuy {
        if (chu.isNullOrBlank()) return MAC_DINH
        val o = runCatching { JSONObject(chu) }.getOrNull() ?: return MAC_DINH
        return hopLe(
            o.optBoolean(Duong.F_BAT, MAC_DINH.bat),
            o.optInt(Duong.F_TU_THU, -1), o.optInt(Duong.F_TU, -1),
            o.optInt(Duong.F_TOI_THU, -1), o.optInt(Duong.F_TOI, -1)
        ) ?: MAC_DINH
    }

    fun thanhJson(k: KhungQuy): String = JSONObject(thanhMap(k)).toString()

    /** Dang ghi vao hop/caidat, xem [Duong.F_GIO_LAY_QUY]. */
    fun thanhMap(k: KhungQuy): Map<String, Any> = mapOf(
        Duong.F_BAT to k.bat,
        Duong.F_TU_THU to k.tuThu, Duong.F_TU to k.tu,
        Duong.F_TOI_THU to k.toiThu, Duong.F_TOI to k.toi
    )

    /**
     * Doc gia tri lenh CAIDAT gioLayQuy (cung dang [thanhMap]). Truong nao thieu thi giu [cu]. Tra
     * ve null kem ly do neu sai.
     */
    fun tuLenh(giaTri: Any?, cu: KhungQuy): Pair<KhungQuy?, String?> {
        val m = giaTri as? Map<*, *> ?: return null to "Giá trị không đúng dạng."
        fun so(ten: String, khong: Int) = (m[ten] as? Number)?.toInt() ?: khong
        val moi = hopLe(
            m[Duong.F_BAT] as? Boolean ?: cu.bat,
            so(Duong.F_TU_THU, cu.tuThu), so(Duong.F_TU, cu.tu),
            so(Duong.F_TOI_THU, cu.toiThu), so(Duong.F_TOI, cu.toi)
        )
        return if (moi != null) moi to null
        else null to "Giờ lấy quỹ: lúc kết thúc phải khác lúc bắt đầu."
    }

    /** Bat dau trung ket thuc thi khong biet la ca tuan hay khong luc nao: khong nhan. */
    private fun hopLe(bat: Boolean, tuThu: Int, tu: Int, toiThu: Int, toi: Int): KhungQuy? {
        if (tuThu !in 1..7 || toiThu !in 1..7) return null
        if (tu !in 0 until NGAY || toi !in 0 until NGAY) return null
        if (tuThu == toiThu && tu == toi) return null
        return KhungQuy(bat, tuThu, tu, toiThu, toi)
    }

    private fun moc(thu: Int, phut: Int): Int = (thu - 1) * NGAY + phut

    private fun phutTrongTuan(now: Long): Int {
        val c = Calendar.getInstance().apply { timeInMillis = now }
        return moc(c.get(Calendar.DAY_OF_WEEK), c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE))
    }

    private fun gio(phut: Int) = "%02d:%02d".format(phut / 60, phut % 60)
}
