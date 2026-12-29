package vn.huytl.homeworkgate

import android.app.Activity
import android.app.Application
import android.os.Bundle
import vn.huytl.homeworkgate.data.GateStore
import vn.huytl.homeworkgate.data.ChatCu
import vn.huytl.homeworkgate.data.KhoaHoc
import vn.huytl.homeworkgate.data.MucKiemGio
import vn.huytl.homeworkgate.data.LichDangDung
import vn.huytl.homeworkgate.data.NgayNghi
import vn.huytl.homeworkgate.data.Prefs
import vn.huytl.homeworkgate.data.SoCaiBai
import vn.huytl.homeworkgate.dongbo.UuTienIPv4
import vn.huytl.homeworkgate.guard.CatMangVpn
import vn.huytl.homeworkgate.guard.KhoaJokers
import vn.huytl.homeworkgate.guard.TelegramThat
import vn.huytl.homeworkgate.kho.BoThe
import vn.huytl.homeworkgate.kho.BoTuVung
import vn.huytl.homeworkgate.kho.NganHang
import vn.huytl.homeworkgate.pin.TietKiemPin

/**
 * Chi de biet mot viec: man hinh cua chinh app nay co dang truoc mat khong.
 *
 * Truoc day cau hoi do duoc tra loi bang cach xem su kien cua so cuoi cung mang
 * ten goi nao. Sai, vi lop phu "Lê Hòa 5 phut" cung mang ten goi nay: no hien len
 * mot cai la coi nhu app dang o truoc mat, va vi lop phu tu an di khong sinh ra
 * su kien nao nen ket luan do dung mai. Hau qua la den luc het gio, bo canh tuong
 * con dang o trong app nha nen khong day di dau, va dua tre choi tiep.
 *
 * Vong doi Activity thi khong doan: chi man hinh that moi goi onResume.
 */
class App : Application() {

    override fun onCreate() {
        super.onCreate()
        // Truoc khi Firestore dung kenh dau tien: Wi-Fi co IPv6 hong thi Firestore treo mai.
        // Xem UuTienIPv4.
        runCatching { UuTienIPv4.batDau() }
        // Truoc moi thu doc lich: ban lich da nhan tu Firestore. Xem LichDangDung.
        LichDangDung.napTuMay(this)
        // Ngay Ba Huy cho nghi them nam trong Prefs, khong nam trong ban lich. Xem NgayNghi.ngayThem.
        // Mo Prefs luc doc chu khong mo ngay day: kho ma hoa mo cham va co the hong, ma
        // App.onCreate hong la ca app khong len.
        NgayNghi.ngayThem = { Prefs.get(this).ngayNghiThem }
        // Gio di hoc theo tung thu Ba Huy dat (14/11/2026). Doc luc can, cung ly do tren. Xem KhoaHoc.
        KhoaHoc.cauHinh = { Prefs.get(this).khoaHoc }
        // Muc toi da cua tung phan kiem gio, Ba Huy chinh tu 29/12/2026. Xem MucKiemGio.
        MucKiemGio.cauHinh = { Prefs.get(this).mucKiemGio }
        // May vua khoi dong lai giua luc dang choi: giu phan chua choi, truoc khi lenh nao cua Ba
        // Huy toi. Xem GateStore.giuQuaKhoiDongLai.
        runCatching { GateStore(this).giuQuaKhoiDongLai() }
        donDepKho()
        // Cat mang theo moi lan cong mo hay dong, du ai doi no. Xem CatMangVpn.theoDoi.
        runCatching { CatMangVpn.theoDoi(this) }
        // Tiet kiem pin khi man hinh tat (5/11/2026): nghe man hinh bat tat, nghe Jokers.
        runCatching { TietKiemPin.batDau(this) }
        // Khoa bang Jokers (14/11/2026): tam dung app khong duoc dung, theo moi lan prefs doi. Sau
        // TietKiemPin, vi hai ben cung nghe Jokers va xem so cua nhau. Xem KhoaJokers.
        runCatching { KhoaJokers.theoDoi(this) }
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                if (dangHien == 0 && roiNenLuc > 0L) {
                    vangMatMs = android.os.SystemClock.elapsedRealtime() - roiNenLuc
                }
                dangHien += 1
                manHinhCuaAppDangMo = true
            }

            override fun onActivityPaused(activity: Activity) {
                dangHien = (dangHien - 1).coerceAtLeast(0)
                manHinhCuaAppDangMo = dangHien > 0
                if (dangHien == 0) roiNenLuc = android.os.SystemClock.elapsedRealtime()
            }

            override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, out: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    /**
     * Ba viec voi kho bai tap, lam mot lan luc app khoi dong.
     *
     * Chay tren luong nen vi co doc file va ghi SQLite. Khong cho ai cai gi ca: man
     * hinh dau tien khong dung den kho, va neu ba viec nay chua xong luc con bam
     * "Nop bai" thi cung chi la danh sach bai hien ra cham mot nhip.
     *
     * Cung o day xoa phan con lai cua khung chat cu trong may, xem [ChatCu], va them
     * Telegram vao "Dung moi luc" lan dau, xem [TelegramThat.themVaoMoiLucLanDau].
     */
    private fun donDepKho() {
        Thread {
            val ct = applicationContext
            runCatching { SoCaiBai.chuyenSoCu(ct) }
            runCatching { NganHang.napNeuCan(ct) }
            runCatching { BoThe.napNeuCan(ct) }
            runCatching { BoTuVung.napNeuCan(ct) }
            runCatching { SoCaiBai.donCu(ct) }
            runCatching { ChatCu.xoaTrongMay(ct) }
            runCatching { TelegramThat.themVaoMoiLucLanDau(ct) }
        }.apply { isDaemon = true }.start()
    }

    companion object {
        /** Luc tien trinh nay bat dau, de biet da du lau de ket luan chua. */
        val khoiDongLuc: Long = android.os.SystemClock.elapsedRealtime()

        private var dangHien = 0
        private var roiNenLuc = 0L

        /**
         * App vua vang mat bao lau truoc lan quay lai nay.
         *
         * Doi man hinh trong cung app thi so nay chi vai chuc mili giay, vi onPause
         * cua man cu va onResume cua man moi di lien nhau. Ra han khoi app - bam
         * nut home, tat man hinh - thi no tinh bang giay tro len. Do la cach phan
         * biet "dang lam viec trong app" voi "de do roi di".
         */
        @Volatile
        var vangMatMs = 0L
            private set

        /** Mot man hinh cua app dang o truoc mat nguoi dung. */
        @Volatile
        var manHinhCuaAppDangMo = false
            private set
    }
}
