package vn.huytl.homeworkgate.data

import android.content.Context
import java.util.Calendar

/**
 * "Quỹ giờ chơi": phut con lam ra tren may ma tran rieng cua phan do da day.
 *
 * VI SAO CO. Tu 29/9/2026 moi phan co tran rieng (lam bai tren may 90, on lai 30, Kiem
 * tra bai 20, Do tu vung 30 phut moi ngay) va khong con tran chung. Truoc day phan vuot
 * tran mat han, nen lam them sau khi day tran la lam khong. Ba Huy chon ghi lai phan do
 * vao mot quy: con thay con so tren tablet.
 *
 * HAI DUONG LAY RA:
 *  - Ba Huy cap luc nao cung duoc, bang nut tren Bang dieu khien hay lenh /quy tren Telegram
 *    ([cap]);
 *  - Le Hoa tu lay tren man chinh cua tablet ([lay]), chi trong khoang Ba Huy dat ([GioLayQuy]).
 *    Anh Huy chot 28/12/2026; truoc ngay do chi co duong cua Ba Huy.
 *
 * CHI PHAN LAM TREN MAY. Duong chup anh (bai co giao, mot phut moi dong, tran 45 phut;
 * tron goi 45 phut cua vo dan do bo tu 30/9/2026) khong bao gio vao quy: phan do tinh
 * theo bai co giao, khong phai theo cong con lam them.
 *
 * KHONG HET HAN, KHONG TINH VAO TRAN NGAY khi lay ra. Phut lay ra ma toi gio ngu chua choi het
 * thi ve lai quy ([traVe], anh Huy chot 28/12/2026), ca phut Le Hoa lay lan phut Ba Huy cap.
 * Truoc do phan nay mat nhu moi phieu khac. Phut khac trong cung phien duoc coi la choi truoc,
 * phut cua quy choi sau, xem [GateStore.msQuyDangGiu]. Ba Huy khoa may hay bot gio thi phan bi
 * lay di khong ve quy.
 */
object QuyGio {

    fun so(context: Context): Int = Prefs.get(context).quyGio

    /**
     * Cong [phut] vao quy, kem mot dong nhat ky noi phut do tu dau ra ("Kiểm tra bài",
     * "Luyện tập"). Khoa lai de hai luong cung cong mot luc khong nuot mat nhau.
     */
    fun them(context: Context, phut: Int, tuDau: String) {
        if (phut <= 0) return
        synchronized(this) {
            val p = Prefs.get(context)
            p.quyGio = p.quyGio + phut
        }
        DayLog.add(context, "Vào quỹ giờ chơi $phut phút ($tuDau vượt trần hôm nay)")
    }

    /** Ket qua mot lan lay tu quy. [cap] la so phut da lay ra, 0 khi khong lay duoc. */
    data class KetQua(val cap: Int, val conLai: Int, val loi: String? = null)

    /** Ba Huy cap [xin] phut tu quy; null la cap het. */
    fun cap(context: Context, xin: Int?): KetQua = synchronized(this) {
        val kq = layRa(context, xin, System.currentTimeMillis())
        if (kq.cap > 0) {
            DayLog.add(context, "Ba Huy cấp ${kq.cap} phút từ quỹ giờ chơi, quỹ còn ${kq.conLai} phút")
        }
        kq
    }

    /**
     * Le Hoa tu lay [xin] phut tren tablet. Xet lai khoang duoc lay ngay luc bam: hop chon phut
     * co the da mo tu truoc khi het khoang.
     *
     * Khong gui tin Telegram, chi ghi nhat ky: Ba Huy thay trong the Nhat ky, va so quy tren the
     * Gio choi doi ngay.
     */
    fun lay(context: Context, xin: Int, now: Long = System.currentTimeMillis()): KetQua = synchronized(this) {
        val tt = tinhTrang(context, now)
        if (!tt.layDuoc) return KetQua(0, so(context), "Chưa lấy được. ${tt.chu}.")
        val kq = layRa(context, xin, now)
        if (kq.cap > 0) {
            DayLog.add(context, "Lê Hòa lấy ${kq.cap} phút từ quỹ giờ chơi, quỹ còn ${kq.conLai} phút")
        }
        kq
    }

    /**
     * Tru quy SAU khi cong da nhan phut, y het cac duong cap gio khac: cap hong (gio ngu) thi quy
     * giu nguyen. Mot phieu chi giu toi da [GateStore.PHIEU_TOI_DA] phut, phan khong vua thi de lai
     * trong quy chu khong tru.
     */
    private fun layRa(context: Context, xin: Int?, now: Long): KetQua {
        val p = Prefs.get(context)
        val co = p.quyGio
        if (co <= 0) return KetQua(0, 0, "Quỹ giờ chơi đang trống.")
        val gate = GateStore(context)
        val phut = minOf((xin ?: co).coerceIn(1, co), gate.phieuNhanThem())
        if (phut <= 0) return KetQua(0, co, "Lê Hòa đang giữ đủ ${GateStore.PHIEU_TOI_DA} phút rồi.")
        val duoc = if (gate.state == GateState.ACTIVE) {
            gate.extend(phut, now, tuQuy = true)
        } else {
            gate.approve(now, wantedMinutes = phut, useQuota = false, nhanCho = "Quỹ giờ chơi", tuQuy = true)
        }
        if (duoc == null) return KetQua(0, co, "Chưa cấp được: đang giờ ngủ hoặc đã quá giờ chốt.")
        p.quyGio = co - phut
        return KetQua(phut, co - phut)
    }

    /** Hang quy tren man chinh: bam lay duoc khong, va dong chu nho duoi so phut. */
    data class TinhTrang(val layDuoc: Boolean, val chu: String)

    fun tinhTrang(context: Context, now: Long = System.currentTimeMillis()): TinhTrang {
        val k = Prefs.get(context).gioLayQuy
        val gate = GateStore(context)
        return when {
            !k.bat -> TinhTrang(false, "Ba Huy đang tắt phần tự lấy")
            // Trong gio ngu cong khong nhan phut nao. Ngu day ma van con trong khoang thi noi gio
            // day, khong thi noi luc khoang mo lai.
            gate.trongGioNgu(now) -> {
                val day = lucDay(context, now)
                if (GioLayQuy.trong(k, day)) TinhTrang(false, "Đang giờ ngủ, lấy được từ ${gio(day)}")
                else TinhTrang(false, "Lấy được từ ${GioLayQuy.chuTu(k)}")
            }
            GioLayQuy.trong(k, now) -> TinhTrang(true, "Lấy được tới ${GioLayQuy.chuToi(k)}")
            else -> TinhTrang(false, "Lấy được từ ${GioLayQuy.chuTu(k)}")
        }
    }

    /** Luc [tinhTrang] doi tiep theo: khoang mo hay dong, vao hay het gio ngu. null la khong doi. */
    fun lucDoi(context: Context, now: Long = System.currentTimeMillis()): Long? {
        val p = Prefs.get(context)
        val k = GioLayQuy.lucDoi(p.gioLayQuy, now) ?: return null
        return minOf(k, lanToi(now, p.hardStopMinuteOfDay), lanToi(now, p.gioDayMinuteOfDay))
    }

    private fun lucDay(context: Context, now: Long): Long = lanToi(now, Prefs.get(context).gioDayMinuteOfDay)

    private fun lanToi(now: Long, phut: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, phut / 60)
            set(Calendar.MINUTE, phut % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    private fun gio(luc: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = luc }
        return "%02d:%02d".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }

    // ------------------------------------------------------------- tra ve quy

    /**
     * Ghi phut chua choi [ms] ve quy, chung lan ghi [ed] cua [GateStore.endSession]: hai lan ghi
     * roi nhau ma tien trinh bi giet giua chung thi phut mat, hay ve quy hai lan. Ben goi giu khoa
     * cua object nay. Phan le giay lam tron len mot phut, nhu phan tam dung gop vao phieu.
     *
     * @return so phut da tra.
     */
    internal fun traVe(ed: android.content.SharedPreferences.Editor, p: Prefs, ms: Long, now: Long): Int {
        val phut = ((ms + 59_999L) / 60_000L).toInt()
        if (phut <= 0) return 0
        ed.putInt(Prefs.KEY_QUY_GIO, p.quyGio + phut)
            .putInt(K_TRA_PHUT, phut)
            .putLong(K_TRA_LUC, now)
        return phut
    }

    /**
     * Cau noi lan tra ve gan nhat, dung dau dong chu nho cua hang quy: "Tối qua còn 10 phút, đã trả
     * về quỹ". Chi hien toi het ngay hom sau, va thoi hien khi da lay them lan khac ([quenTraVe]).
     */
    fun chuTraVe(context: Context, now: Long = System.currentTimeMillis()): String? {
        val sp = Prefs.get(context).raw()
        val phut = sp.getInt(K_TRA_PHUT, 0)
        val luc = sp.getLong(K_TRA_LUC, 0L)
        if (phut <= 0) return null
        val dau = when (soNgayQua(luc, now)) {
            0 -> "Tới giờ ngủ còn $phut phút"
            1 -> "Tối qua còn $phut phút"
            else -> return null
        }
        return "$dau, đã trả về quỹ"
    }

    /** So phut vua ve quy trong mot phut gan day, cho tin bao het phien ([vn.huytl.homeworkgate.telegram.Notifier]). */
    fun vuaTra(context: Context, now: Long = System.currentTimeMillis()): Int {
        val sp = Prefs.get(context).raw()
        return if (now - sp.getLong(K_TRA_LUC, 0L) in 0L..60_000L) sp.getInt(K_TRA_PHUT, 0) else 0
    }

    /** Quen lan tra ve cu, goi khi co phieu moi lay tu quy. */
    internal fun quenTraVe(ed: android.content.SharedPreferences.Editor) {
        ed.remove(K_TRA_PHUT).remove(K_TRA_LUC)
    }

    private fun soNgayQua(tu: Long, now: Long): Int {
        fun dau(l: Long) = Calendar.getInstance().apply {
            timeInMillis = l
            set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return Math.round((dau(now) - dau(tu)) / 86_400_000.0).toInt()
    }

    private const val K_TRA_PHUT = "quy_tra_phut"
    private const val K_TRA_LUC = "quy_tra_luc"
}
