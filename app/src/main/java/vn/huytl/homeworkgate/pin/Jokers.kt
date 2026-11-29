package vn.huytl.homeworkgate.pin

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import rikka.shizuku.Shizuku
import vn.huytl.homeworkgate.data.DayLog
import vn.huytl.homeworkgate.dongbo.CaiDatPin
import vn.huytl.homeworkgate.guard.TruyCapTuXa
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private const val TAG = "Jokers"

/**
 * Noi voi Jokers Permissions (ban build rieng cua Shizuku o ~/Documents/jokers-permissions, anh Huy
 * chot 03/11/2026 cho dien thoai, 05/11/2026 cho tablet) de chay lenh shell voi quyen ngang may tinh
 * noi qua go loi: tam dung app khac, tat tien trinh app khac. Thu vien noi o module jokers-api.
 *
 * Chep tu pin/Jokers.kt cua app Lich ngay 05/11/2026, bo phan trang thai Compose (app nay dung
 * View) va doi [batDau] thanh goi lai moi lan tinh trang doi, de tablet ghi lai hop/caidat cho Bang
 * dieu khien biet Jokers vua chet hay vua chay lai.
 *
 * App Nop bai phai duoc cho phep dung Jokers. Hai cach: bam "Cho phép" trong hop hoi cua Jokers
 * ([xinPhep], nut tren man Tiet kiem pin cua tablet), hoac cap qua adb, khong can ai bam tren
 * tablet (man hinh khoa co mat khau thi Claude khong bam ho duoc):
 *   adb shell pm grant vn.huytl.homeworkgate vn.huytl.jokers.permission.API_V23
 * Quyen API_V23 la quyen "dangerous" do Jokers khai, va Jokers coi app da duoc cap quyen nay la
 * da cho phep (ShizukuService.getFlagsForUid). Vi quyen do Jokers khai nen phai cai Jokers truoc.
 *
 * Jokers khong chay (vua khoi dong may luc khong co Wi-Fi, hay tat ca go loi USB lan go loi khong
 * day: Android dung adbd va giet ca nhom tien trinh cua no, gom Jokers) hay chua cho phep thi
 * [chay] tra false, viec bo qua.
 *
 * JOKERS CHET THI GHI NHAT KY VA NHO NO TU CHAY LAI (Ba Huy chot 29/11/2026). Hom do Kien cai ban
 * moi len tablet thi thay Jokers khong chay, 0 app tam dung, tablet chay lien 6 ngay khong khoi
 * dong lai; log cua tablet chi con tu toi 28/11 nen khong biet Jokers chet luc nao, vi sao (co the
 * Jokers chua tu chay duoc sau lan khoi dong 23/11: ban goc chi cho cong go loi khong day 3 giay).
 * Nen tu nay:
 *  - Moi lan Jokers chet hay chay lai, va khi app chay xong [CHO_LUC_DAU_MS] ma Jokers chua chay, ghi
 *    mot dong nhat ky ngay (Ba Huy xem o the Nhat ky), kem Wi-Fi va hai muc go loi luc do, de lan sau
 *    biet gio va doan nguyen nhan.
 *  - Jokers khong chay ma tablet co Wi-Fi thi gui [ACTION_CHAY_LAI] cho Jokers (tu ban 1.1): Jokers
 *    tu chay server qua go loi khong day nhu luc khoi dong may. Chua chay lai duoc thi
 *    [NHO_LAI_MS] sau nho lai, toi khi chay. Chi dong nho dau tien cua mot dot chet vao nhat ky.
 *  - GIU QUYEN TU KHOI DONG CUA JOKERS ([giuTuKhoiDong]). Thu tren tablet sang 30/11/2026: lan nho
 *    dau tien bi HyperOS chan ("process is not permitted to auto start"), vi quyen MIUIOP(10008) cua
 *    Jokers da ve "ignore"; cai de Jokers mot lan nua thi quyen lai ve "ignore" ngay, du server van
 *    chay. Tuc la moi lan cap nhat Jokers, HyperOS tat quyen do, va tu luc do Jokers khong tu chay
 *    duoc nua (ca luc khoi dong may). Nen app nay nho Jokers bat lai quyen cho chinh no (lenh shell
 *    `cmd appops set`): ngay khi Jokers vua duoc cap nhat, moi lan Jokers chay lai, va [KIEM_QUYEN_MS]
 *    mot lan. Bat lai thi ghi nhat ky de biet HyperOS con tat quyen o nhung luc nao khac.
 */
object Jokers {
    const val GOI = "vn.huytl.jokers"
    const val QUYEN = "vn.huytl.jokers.permission.API_V23"
    private const val MA_XIN = 7

    /** Action Jokers 1.1 nhan de tu chay lai server (BootCompleteReceiver ben Jokers). */
    private const val ACTION_CHAY_LAI = "vn.huytl.jokers.action.CHAY_LAI"

    /**
     * App vua chay ma chua thay Jokers thi cho bay lau moi coi la Jokers khong chay: luc khoi dong
     * may, Jokers tu chay sau khi co Wi-Fi va adbd rao cong, mat vai chuc giay.
     */
    private const val CHO_LUC_DAU_MS = 2 * 60_000L

    /** Jokers vua chet thi cho chut roi moi nho: Jokers tu khoi dong lai (giet cu, chay moi) mat vai giay. */
    private const val CHO_SAU_CHET_MS = 15_000L

    /** Nho chua chay lai duoc (chua co Wi-Fi, hop hoi go loi khong day) thi bao lau nho lai. */
    private const val NHO_LAI_MS = 10 * 60_000L

    /** Bao lau kiem lai quyen tu khoi dong cua Jokers mot lan, phong HyperOS tat vao luc khac. */
    private const val KIEM_QUYEN_MS = 6 * 60 * 60_000L

    /** Ma quyen tu khoi dong cua HyperOS/MIUI trong appops. May khong phai Xiaomi thi lenh loi, bo qua. */
    private const val QUYEN_TU_KHOI_DONG = 10008

    private val luong = Executors.newSingleThreadExecutor()
    private val khiDoi = CopyOnWriteArrayList<() -> Unit>()

    @Volatile
    private var daNghe = false

    @Volatile
    private var ung: Context? = null

    /** Lan doi truoc Jokers con chay khong; null la chua biet (app vua chay, chua nhan binder). */
    @Volatile
    private var conChayTruoc: Boolean? = null

    /** Dot chet nay da ghi dong "da nho Jokers tu chay lai" vao nhat ky chua. */
    @Volatile
    private var daGhiNho = false

    private val tay = Handler(Looper.getMainLooper())

    /**
     * Goi mot lan luc app chay. [khiDoiTinhTrang] chay tren luong chinh moi lan Jokers vua chay,
     * vua chet, hay vua tra loi hop hoi. Listener "sticky" goi ngay neu Jokers dang chay san.
     */
    fun batDau(context: Context, khiDoiTinhTrang: () -> Unit) {
        ung = context.applicationContext
        khiDoi += khiDoiTinhTrang
        if (daNghe) return
        daNghe = true
        tay.postDelayed(::xetLucDau, CHO_LUC_DAU_MS)
        tay.postDelayed(kiemQuyen, KIEM_QUYEN_MS)
        // Jokers vua duoc cap nhat: HyperOS vua tat quyen tu khoi dong cua no, bat lai ngay.
        val capNhat = IntentFilter(Intent.ACTION_PACKAGE_REPLACED).apply { addDataScheme("package") }
        runCatching {
            ContextCompat.registerReceiver(ung!!, object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) {
                    if (i.data?.schemeSpecificPart == GOI) tay.postDelayed({ giuTuKhoiDong() }, 5_000)
                }
            }, capNhat, ContextCompat.RECEIVER_NOT_EXPORTED)
        }.onFailure { Log.w(TAG, "Khong nghe duoc Jokers cap nhat", it) }
        runCatching {
            Shizuku.addBinderReceivedListenerSticky { doi() }
            Shizuku.addBinderDeadListener { doi() }
            Shizuku.addRequestPermissionResultListener { _, _ -> doi() }
        }.onFailure { Log.w(TAG, "Khong nghe duoc Jokers", it) }
    }

    /** Man hinh dang mo nghe them de ve lai tinh trang; nho [boNghe] khi dong man. */
    fun nghe(f: () -> Unit) {
        khiDoi += f
    }

    fun boNghe(f: () -> Unit) {
        khiDoi -= f
    }

    private fun doi() {
        val nay = conChay()
        Log.i(TAG, "tinh trang doi: con chay=$nay, duoc phep=${duocPhep()}")
        val truoc = conChayTruoc
        conChayTruoc = nay
        val c = ung
        if (c != null && truoc != null && truoc != nay) {
            if (nay) {
                tay.removeCallbacks(nhoLai)
                DayLog.add(c, "Jokers chạy lại.")
            } else {
                DayLog.add(c, "Jokers ngừng chạy (${moTaMay(c)}).")
                henNhoLai(CHO_SAU_CHET_MS)
            }
        }
        if (nay) giuTuKhoiDong()
        khiDoi.forEach { runCatching { it() } }
    }

    /** Kiem quyen tu khoi dong dinh ky, [KIEM_QUYEN_MS] mot lan. */
    private val kiemQuyen: Runnable = object : Runnable {
        override fun run() {
            giuTuKhoiDong()
            tay.postDelayed(this, KIEM_QUYEN_MS)
        }
    }

    /**
     * Quyen tu khoi dong (MIUIOP 10008) cua Jokers ma khong phai "allow" thi nho Jokers bat lai, va
     * ghi nhat ky. Chi lam duoc khi Jokers dang chay; chay tren luong cua Jokers ([lam]).
     */
    private fun giuTuKhoiDong() {
        val c = ung ?: return
        if (!conChay()) return
        lam {
            val ra = chayLay("cmd appops get $GOI $QUYEN_TU_KHOI_DONG") ?: return@lam
            if (ra.contains("): allow")) return@lam
            if (chay("cmd appops set $GOI $QUYEN_TU_KHOI_DONG allow")) {
                Log.i(TAG, "da bat lai quyen tu khoi dong cua Jokers (truoc: ${ra.trim()})")
                DayLog.add(c, "HyperOS đã tắt quyền tự khởi động của Jokers, đã bật lại.")
            }
        }
    }

    /** [CHO_LUC_DAU_MS] sau khi app chay: van chua thay Jokers thi ghi nhat ky va nho no chay. */
    private fun xetLucDau() {
        val c = ung ?: return
        if (conChayTruoc != null || conChay() || !daCai(c)) return
        conChayTruoc = false
        DayLog.add(c, "Jokers chưa chạy (${moTaMay(c)}).")
        henNhoLai(0)
    }

    private fun henNhoLai(sau: Long) {
        tay.removeCallbacks(nhoLai)
        daGhiNho = false
        tay.postDelayed(nhoLai, sau)
    }

    /** Nho Jokers tu chay lai neu co Wi-Fi, roi hen lan sau; Jokers chay roi thi thoi. */
    private val nhoLai: Runnable = object : Runnable {
        override fun run() {
            val c = ung ?: return
            if (conChay() || !daCai(c)) return
            if (coWifi(c)) {
                runCatching { c.sendBroadcast(Intent(ACTION_CHAY_LAI).setPackage(GOI)) }
                    .onFailure { Log.w(TAG, "Khong gui duoc lenh chay lai", it) }
                Log.i(TAG, "da nho Jokers tu chay lai")
                if (!daGhiNho) {
                    daGhiNho = true
                    DayLog.add(c, "Đã nhờ Jokers tự chạy lại qua gỡ lỗi không dây.")
                }
            }
            tay.postDelayed(this, NHO_LAI_MS)
        }
    }

    /** "Wi-Fi: có, gỡ lỗi USB: bật, gỡ lỗi không dây: tắt" cho dong nhat ky. */
    private fun moTaMay(c: Context): String =
        "Wi-Fi: ${if (coWifi(c)) "có" else "không"}, " +
            "gỡ lỗi USB: ${if (TruyCapTuXa.goLoiUsbDangBat(c)) "bật" else "tắt"}, " +
            "gỡ lỗi không dây: ${if (TruyCapTuXa.goLoiKhongDayDangBat(c)) "bật" else "tắt"}"

    /**
     * Tablet dang noi mot mang Wi-Fi. Xet moi mang chu khong chi mang mac dinh: luc Tailscale hay
     * VPN cat mang cua app dang bat thi mang mac dinh la VPN, Wi-Fi nam ben duoi.
     */
    @Suppress("DEPRECATION")
    private fun coWifi(c: Context): Boolean = runCatching {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        cm.allNetworks.any { cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true }
    }.getOrDefault(false)

    /** Mot trong cac chuoi CaiDatPin.JOKERS_..., ghi vao hop/caidat cho Bang dieu khien. */
    fun tinhTrang(context: Context): String = when {
        !daCai(context) -> CaiDatPin.JOKERS_CHUA_CAI
        !conChay() -> CaiDatPin.JOKERS_CHUA_CHAY
        !duocPhep() -> CaiDatPin.JOKERS_CHUA_CHO_PHEP
        else -> CaiDatPin.JOKERS_SAN_SANG
    }

    fun sanSang(): Boolean = conChay() && duocPhep()

    /** Hien hop hoi cua Jokers Permissions tren tablet: cho app Nop bai dung khong. */
    fun xinPhep() {
        try {
            Shizuku.requestPermission(MA_XIN)
        } catch (e: Exception) {
            Log.w(TAG, "Khong xin duoc quyen", e)
        }
    }

    /** Mo app Jokers Permissions de bam "Bat dau" khi no chua chay. */
    fun moApp(context: Context) {
        context.packageManager.getLaunchIntentForPackage(GOI)?.let {
            context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /**
     * Chay lenh shell (sh -c), cho xong toi da 10 giay. Tra ve chu lenh in ra, null neu Jokers chua
     * san sang hay lenh loi. Chan luong dang goi: goi tu [lam], dung goi tu luong giao dien.
     */
    fun chayLay(lenh: String): String? = chayLayThang("sh", "-c", lenh)

    /**
     * Nhu [chayLay] nhung chay thang chuong trinh [lenh] voi cac doi so, khong qua sh. Dung khi doi
     * so la chu nguoi doc (cau bao co dau cach, dau cham, dau nhay cua `pm suspend --dialogMessage`,
     * xem [vn.huytl.homeworkgate.guard.KhoaJokers]): qua sh thi phai tu boc dau nhay, sot mot dau
     * la lenh hong.
     */
    fun chayLayThang(vararg lenh: String): String? {
        if (!sanSang()) return null
        return try {
            val p = Shizuku.newProcess(arrayOf(*lenh), null, null)
            val ra = p.inputStream.bufferedReader().readText()
            // Khong dung waitFor(10, SECONDS) cua Process: no hoi exitValue(), lenh chua xong thi
            // Jokers nem IllegalArgumentException qua binder, nen lenh da chay van bi coi la loi (app
            // Lich gap 03/11/2026 khi force-stop Google Maps). waitForTimeout cho ngay ben Jokers.
            if (!p.waitForTimeout(10, TimeUnit.SECONDS)) {
                p.destroy()
                return null
            }
            if (p.exitValue() == 0) ra else null
        } catch (e: Exception) {
            Log.w(TAG, "Lenh loi: ${lenh.joinToString(" ")}", e)
            null
        }
    }

    /** Nhu [chayLay], chi can biet lenh chay duoc khong (ma thoat 0). */
    fun chay(lenh: String): Boolean = chayLay(lenh) != null

    /** Lam viec tren luong nen rieng cua Jokers, lan luot dung thu tu goi. */
    fun lam(viec: () -> Unit) {
        luong.execute {
            try {
                viec()
            } catch (e: Throwable) {
                Log.w(TAG, "Viec loi", e)
            }
        }
    }

    fun daCai(context: Context): Boolean = try {
        context.packageManager.getApplicationInfo(GOI, 0).enabled
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    private fun conChay(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    private fun duocPhep(): Boolean = try {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }
}
