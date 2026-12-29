package vn.huytl.homeworkgate.data

import org.json.JSONObject
import vn.huytl.homeworkgate.dongbo.MucKiem

/**
 * Muc toi da moi ngay cua tung phan kiem gio choi, Ba Huy chinh tren Bang dieu khien (anh Huy chot
 * 29/12/2026: "so 30 do cho tu chinh"). Ten phan, gia tri luc moi cai va cach nhan phan tram o
 * [MucKiem], dung chung voi dien thoai.
 *
 * Moi cho giu tran ([LuatCongGio], [HocThuoc], [LuatTuVung]) hoi [phut] ngay luc tinh, nen doi so
 * giua ngay la luot lam sau tinh theo so moi. Phut da cong, da vao quy thi khong tinh lai.
 */
object MucKiemGio {

    /**
     * Cau hinh dang dung. Tablet tro vao Prefs (App.onCreate), test gan ban rieng. Doc luc can chu
     * khong doc san, cung ly do voi [KhoaHoc.cauHinh].
     */
    @Volatile
    var cauHinh: () -> Map<String, Int> = { MucKiem.MAC_DINH }

    /** So phut toi da cua mot phan hom nay, da nhan phan tram. */
    fun phut(phan: String): Int = MucKiem.thuc(cauHinh(), phan)

    /** Tong nam phan, xem [LuatCongGio.TRAN_NGAY]. */
    fun tong(): Int = cauHinh().let { ds -> MucKiem.TEN_PHAN.keys.sumOf { MucKiem.thuc(ds, it) } }

    /** Doc ban luu trong Prefs; hong, thieu hay sai so nao thi so do lay gia tri luc moi cai. */
    fun docJson(chu: String?): Map<String, Int> {
        if (chu.isNullOrBlank()) return MucKiem.MAC_DINH
        val o = runCatching { JSONObject(chu) }.getOrNull() ?: return MucKiem.MAC_DINH
        return MucKiem.MAC_DINH.mapValues { (ten, md) ->
            o.optInt(ten, md).takeIf { MucKiem.hopLe(ten, it) } ?: md
        }
    }

    fun thanhJson(ds: Map<String, Int>): String = JSONObject(ds).toString()

    /**
     * Doc gia tri lenh CAIDAT [MucKiem.TEN]: chi cac truong duoc gui moi doi. Tra ve ban moi kem cau
     * tra loi; ban moi null la khong nhan, cau la ly do.
     */
    fun tuLenh(giaTri: Any?, cu: Map<String, Int>): Pair<Map<String, Int>?, String> {
        val m = giaTri as? Map<*, *>
        if (m.isNullOrEmpty()) return null to "Giá trị không đúng dạng."
        val moi = cu.toMutableMap()
        for ((k, v) in m) {
            val ten = k?.toString().orEmpty()
            val so = (v as? Number)?.toInt() ?: return null to "Giá trị không đúng dạng."
            if (ten !in MucKiem.MAC_DINH) return null to "Không có phần kiếm giờ tên $ten."
            if (!MucKiem.hopLe(ten, so)) {
                return null to if (ten == MucKiem.PHAN_TRAM) "Phần trăm phải từ 0 tới 100."
                else "Số phút phải từ 0 tới ${MucKiem.PHUT_TOI_DA}."
            }
            moi[ten] = so
        }
        return moi to m.keys.joinToString(" ") { moTa(moi, it.toString()) }
    }

    private fun moTa(ds: Map<String, Int>, ten: String): String {
        val pt = ds[MucKiem.PHAN_TRAM] ?: 100
        if (ten == MucKiem.PHAN_TRAM) return "Kiếm giờ chơi: mỗi phần cộng trong ngày $pt% mức tối đa."
        val duoi = if (pt < 100) ", đang để $pt% nên cộng tối đa ${MucKiem.thuc(ds, ten)} phút" else ""
        return "${MucKiem.TEN_PHAN[ten]}: tối đa ${ds[ten]} phút mỗi ngày$duoi."
    }

    /**
     * Cau tong ket sau mot luot Kiem tra bai hay Kiem tra tu vung: duoc cong bao nhieu, vao quy bao
     * nhieu. [gioCong] khac null la dang gio ngu, may giu phut toi luc do moi cong. Rong khi luot
     * khong ra phut nao.
     *
     * Truoc 29/12/2026 phan vao quy khong noi cho Le Hoa: het tran chi bao "hôm nay đã đủ 20 phút".
     * Ba Huy ha muc thi gan nhu luot nao cung co phan vao quy, im la con tuong lam khong cong.
     */
    fun cauTongKet(phut: Int, quy: Int, gioCong: String? = null): String = when {
        phut > 0 -> "Được thêm $phut phút chơi" +
            (if (gioCong != null) ", đang giờ ngủ nên $gioCong máy mới cộng" else "") +
            (if (quy > 0) ". $quy phút nữa vào quỹ giờ chơi." else ".")
        quy > 0 -> "$quy phút vào quỹ giờ chơi, vì hôm nay phần này đã cộng đủ mức."
        else -> ""
    }
}
