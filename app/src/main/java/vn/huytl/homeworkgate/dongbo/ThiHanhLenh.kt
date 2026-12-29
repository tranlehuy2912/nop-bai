package vn.huytl.homeworkgate.dongbo

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.firebase.firestore.DocumentSnapshot
import vn.huytl.homeworkgate.R
import vn.huytl.homeworkgate.data.BaiCho
import vn.huytl.homeworkgate.data.CauChuaRo
import vn.huytl.homeworkgate.data.ChamTheoClaude
import vn.huytl.homeworkgate.data.CongSang
import vn.huytl.homeworkgate.data.DayLog
import vn.huytl.homeworkgate.data.EndReason
import vn.huytl.homeworkgate.data.GateState
import vn.huytl.homeworkgate.data.GateStore
import vn.huytl.homeworkgate.data.GioLayQuy
import vn.huytl.homeworkgate.data.GioiHanApp
import vn.huytl.homeworkgate.data.KhaiChoCham
import vn.huytl.homeworkgate.data.KhoTinCuaCo
import vn.huytl.homeworkgate.data.Prefs
import vn.huytl.homeworkgate.data.SoCaiBai
import vn.huytl.homeworkgate.data.SuaCham
import vn.huytl.homeworkgate.data.LuatCongGio
import vn.huytl.homeworkgate.data.KhoaHoc
import vn.huytl.homeworkgate.data.MucKiemGio
import vn.huytl.homeworkgate.data.NgayNghi
import vn.huytl.homeworkgate.data.ThoiKhoaBieu
import vn.huytl.homeworkgate.guard.CatMangVpn
import vn.huytl.homeworkgate.pin.TietKiemPin
import vn.huytl.homeworkgate.guard.ChuongTin
import vn.huytl.homeworkgate.data.ViecNha
import vn.huytl.homeworkgate.guard.ParentMode
import vn.huytl.homeworkgate.guard.Permissions
import vn.huytl.homeworkgate.guard.TruyCapTuXa
import vn.huytl.homeworkgate.telegram.ApprovalService
import vn.huytl.homeworkgate.telegram.TelegramClient
import java.util.Calendar
import java.util.GregorianCalendar
import kotlin.concurrent.thread

/**
 * Lam mot lenh gui tu app Bang dieu khien hay app Cho gio choi.
 *
 * Doi song doi voi phan xu ly lenh Telegram trong ApprovalService.handleMessage.
 * Khong gop hai duong lam mot vi ben do moi buoc deu ket thuc bang mot cau tra loi
 * gui vao chat, con ben nay tra loi bang cach ghi xuong Firestore - go chung ra thi
 * moi ham deu phai mang theo mot cai "gui di dau" rong tuech.
 *
 * Cai PHAI dung chung, va dang dung chung, la [GateStore]: moi luat ve gio ngu,
 * tran phut ngay, cong don phieu cu deu nam trong do. Hai duong chi la hai cai mieng
 * noi vao cung mot cai kho.
 *
 * Tra ve cau ngan de bao lai cho dien thoai. Cau nay hien duoi dang mot dong nho
 * tren man Bang, nen viet nhu noi voi nguoi chu khong phai ma loi.
 */
object ThiHanhLenh {

    fun lam(context: Context, d: DocumentSnapshot): String {
        val kieu = d.getString(Duong.F_KIEU).orEmpty()
        val phut = (d.getLong(Duong.F_PHUT))?.toInt()
        val baiId = d.getString(Duong.F_BAI_ID)
        val chu = d.getString(Duong.F_CHU).orEmpty()
        val taoLuc = d.getLong("tao") ?: 0L
        // Thieu truong nay la ban Bang dieu khien cu, ma ban do thi chi Ba Huy cam.
        val ai = d.getString(Duong.F_AI) ?: Nguoi.BA_HUY

        // Lenh nao cung chay, tre bao lau cung chay (anh Huy chot 8/10/2026). Truoc do lenh
        // cu hon 30 phut (Duong.QUA_CU_MS, da bo) bi bo, tru tin cua co, vi so tablet mat mang ca
        // buoi toi thi sang hom sau lenh "cho 60 phut" bam toi qua tu mo gio choi luc sang
        // som. Anh Huy chon bo luat do: tablet chay lenh dung thu tu bam (DongBo xep theo
        // truong "tao"), bot gio duoc moi luc ([GateStore.bot]), nen cho 30 roi bot 30 thi
        // tre may cung van la 0 phut; con lenh cho gio toi qua chay sang nay thi Ba Huy bot
        // lai. Luat do con lam mat ca ket qua cham bai dan vao luc tablet tat qua nua tieng.

        /*
         * May ba noi khong con go duoc lenh nao (tu 26/9/2026, app ba chi con viec
         * nha). Luat ben firestore.rules da dong cua lenh/ cua uidsPhu. Cho nay chan
         * lan hai, cho truong hop luat bi dan de len bang ban cu trong console
         * Firebase: luat thi sua bang tay o mot cho khong ai nhin thay, con dong nay
         * thi di theo ban app.
         */
        if (ai == Nguoi.BA_NOI) {
            return "Máy bà nội không gửi lệnh được nữa."
        }

        val gate = GateStore(context)
        val prefs = Prefs.get(context)
        val con = context.getString(R.string.child_name)

        return when (kieu) {
            Lenh.DUYET -> duyet(context, gate, baiId, phut)

            Lenh.TU_CHOI -> tuChoi(context, gate, baiId, chu)

            // Gio thuong: khong tru vao han muc ngay, vi day la nguoi lon chu dong
            // cho chu khong phai con doi bang bai tap.
            Lenh.CHO -> cho(context, gate, phut)

            Lenh.CONG_VIEC_NHA -> congViecNha(context, gate, phut, chu)

            // Bot luc nao cung duoc nhu cho them (anh Huy chot 8/10/2026), xem [GateStore.bot].
            // Lenh cu chua ghi so phut la ban Bang dieu khien truoc ngay do: moi lan bam 15 phut.
            Lenh.BOT -> botGio(context, gate, phut ?: 15)

            Lenh.DUNG -> {
                val giu = gate.pause()
                if (giu == null) "$con đang không trong giờ chơi."
                else {
                    DayLog.add(context, "Ba Huy cho tạm dừng, giữ $giu phút")
                    "Đã tạm dừng, giữ $giu phút."
                }
            }

            Lenh.TIEP -> choiTiep(context, gate)

            Lenh.KHOA -> {
                ParentMode.disable(context)
                gate.endSession(EndReason.PARENT_REVOKED)
                DayLog.add(context, "Ba Huy khoá máy")
                "Đã khoá tablet."
            }

            Lenh.MO_MAY -> {
                val giu = ParentMode.enable(context, phut)
                ApprovalService.ensureRunning(context)
                DayLog.add(context, "Mở toàn bộ máy (${ParentMode.moTa(context)})")
                "Đã mở toàn bộ máy, ${ParentMode.moTa(context)}." + ParentMode.cauTamDung(giu)
            }

            Lenh.DONG_MAY -> {
                ParentMode.disable(context)
                DayLog.add(context, "Đóng chế độ ba Huy")
                "Đã khoá máy lại."
            }

            Lenh.CHO_GO_APP -> {
                if (!Permissions.hasDeviceAdmin(context)) {
                    "Quản trị thiết bị đang tắt sẵn rồi, gỡ app được."
                } else {
                    context.getSystemService(DevicePolicyManager::class.java)
                        .removeActiveAdmin(Permissions.adminComponent(context))
                    // Mo luon che do Ba Huy: khong thi guard van chan duong vao Cai
                    // dat, tat quan tri roi ma van khong vao go duoc.
                    ParentMode.enable(context, 15)
                    DayLog.add(context, "Tắt quản trị thiết bị để gỡ app")
                    "Đã tắt quản trị thiết bị, mở máy 15 phút — gỡ app được."
                }
            }

            Lenh.XOA_PIN -> {
                // Xoa PIN chu khong dat PIN moi tu xa: PIN go o dau thi no nam lai
                // o do, va cho nay la mot cai kho tren mang.
                prefs.clearPin()
                ParentMode.enable(context)
                DayLog.add(context, "Ba Huy xoá mã PIN")
                "Đã xoá PIN và mở khoá. Đặt PIN mới ngay trên tablet."
            }

            Lenh.TIN_CO -> tinCo(context, chu, taoLuc)

            Lenh.CAI_DAT -> doiCaiDat(context, chu, d.get("giaTri"))

            Lenh.SUA_CHAM -> suaCham(context, gate, d.get("giaTri"))

            Lenh.CHAM_BAI -> chamTheoClaude(context, gate, baiId, d.get("giaTri"))

            Lenh.XU_CAU -> xuCau(context, gate, baiId, d.get("giaTri"))

            Lenh.BO_SUA -> boSua(context, d.get("giaTri"))

            Lenh.CAP_QUY -> {
                val kq = vn.huytl.homeworkgate.data.QuyGio.cap(context, phut?.takeIf { it > 0 })
                kq.loi ?: "Đã cấp ${kq.cap} phút từ quỹ giờ chơi, quỹ còn ${kq.conLai} phút."
            }

            Lenh.DOC_VO -> docVo(context)

            Lenh.MO_DE_THI -> moDeThi(context, chu)

            Lenh.DONG_DE_THI -> dongDeThi(context, chu)

            Lenh.MO_CAC_DE_THI -> moCacDeThi(context, d.get("giaTri"))

            Lenh.NGHI_HOC -> nghiHoc(context, chu, d.get("giaTri") != false)

            Lenh.TU_XA -> tuXa(context, chu, d.get("giaTri") == true)

            // Ben kia vua mo app va hoi tablet con song khong. Day mot ban trang
            // thai day du roi thoi: khong ghi nhat ky, khong tra loi gi. Ban trang
            // thai do chinh la cau tra loi, va no den qua duong khac.
            //
            // Day kem so dung app. So do chi di vao luc nay, xem [DongBo.daySuDung].
            Lenh.PING -> {
                DongBo.dayDayDu()
                DongBo.daySuDung(context)
                ""
            }

            else -> "Không hiểu lệnh $kieu."
        }
    }

    /**
     * Bai ma lenh nhac toi, neu no con trong hang cho.
     *
     * Lenh co ma bai thi chi tim dung bai do. Truoc day khong thay thi lay bai cu nhat
     * dang cho, nen bam Duyet o mot bai may da bo (bai nop hom qua, bai con da huy) la
     * duyet nham bai khac voi so phut cua bai kia. Lay bai cu nhat chi con danh cho ban
     * Bang dieu khien cu khong gui ma bai.
     */
    private fun baiTrongHang(gate: GateStore, baiId: String?): BaiCho? {
        val hang = gate.baiDangCho()
        return if (baiId == null) hang.firstOrNull() else hang.firstOrNull { it.id == baiId }
    }

    /**
     * Khong duyet mot bai.
     *
     * Bai khong con trong hang cho thi van ghi TUCHOI len Firestore, neu ben do con ghi
     * CHO. Sang ngay moi, GateStore.tick bo bai nop hom truoc khoi hang cho ma khong bao
     * dien thoai, nen Bang dieu khien van ghi bai do la dang cho. Truoc day bam Khong
     * duyet o bai do chi duoc cau "Khong co bai nao dang cho", con bai thi van nam nguyen
     * o do.
     *
     * Ly do [chu] ghi vao bai de the bai o man Bai da cham hien cho Le Hoa (30/9/2026).
     */
    internal fun tuChoi(context: Context, gate: GateStore, baiId: String?, chu: String): String {
        val bai = baiTrongHang(gate, baiId)
        if (bai == null) {
            if (baiId == null) return "Không có bài nào đang chờ."
            DongBo.datTrangThaiBaiNeuDangCho(context, baiId, "TUCHOI", lyDo = chu)
            return "Bài đó không còn trong hàng chờ của tablet. Đã gỡ khỏi danh sách chờ duyệt."
        }
        gate.boBaiCho(bai.id)
        goNutBenTelegram(context, bai.messageId)
        DongBo.datTrangThaiBai(context, bai.id, "TUCHOI", lyDo = chu)
        DayLog.add(context, "Ba Huy không duyệt" + if (chu.isBlank()) "" else ": $chu")
        return "Đã từ chối bài đó."
    }

    /**
     * Duyet mot bai.
     *
     * Dang choi ma duyet them thi cong thang vao phien dang chay chu khong cat phien
     * roi cap lai tu dau - y het duong Telegram.
     */
    internal fun duyet(context: Context, gate: GateStore, baiId: String?, phut: Int?): String {
        val bai = baiTrongHang(gate, baiId)
            ?: return "Bài đó không còn trong hàng chờ nữa. Muốn cho giờ thì bấm Cho chơi ngay."

        val xin = phut ?: return "Lệnh thiếu số phút, máy không duyệt gì cả."

        // Khong con tran ngay chan nut Duyet (29/9/2026): Ba Huy duyet bao nhieu la bay
        // nhieu. So phut may de nghi tren nut da qua tran rieng cua bai dan do.
        val them = xin
        val catBot = ""

        if (gate.state == GateState.ACTIVE) {
            val conLai = gate.extend(them, useQuota = true) ?: return khongCapDuoc(context)
            gate.boBaiCho(bai.id)
            goNutBenTelegram(context, bai.messageId)
            DongBo.datTrangThaiBai(context, bai.id, "DUYET", them)
            vn.huytl.homeworkgate.data.GiaiDe.baDuyetBai(context, bai.id)
            DayLog.add(context, "Duyệt $them phút giữa phiên")
            return "Đang chơi nên cộng thẳng $them phút, còn $conLai phút.$catBot"
        }

        val duoc = gate.approve(wantedMinutes = them, useQuota = true, requestId = bai.id)
            ?: return khongCapDuoc(context)

        goNutBenTelegram(context, bai.messageId)
        DongBo.datTrangThaiBai(context, bai.id, "DUYET", them)
        vn.huytl.homeworkgate.data.GiaiDe.baDuyetBai(context, bai.id)
        DayLog.add(context, "Duyệt $duoc phút (Bảng điều khiển)")
        ApprovalService.ensureRunning(context)
        // Con dang giu phieu cu ma nop them bai thi duyet la cong don, khong de len.
        return (if (duoc > them) "Đã duyệt thêm $them phút, cộng dồn thành $duoc phút."
        else "Đã duyệt $duoc phút.") + catBot
    }

    /**
     * Bot [phut] phut cua so gio dang giu, cho ca lenh BOT lan /bot ben Telegram (hai duong
     * noi vao cung [GateStore.bot], nen hai cau tra loi va hai dong nhat ky phai giong nhau).
     *
     * Le Hoa doc nhat ky tren man hinh chinh, nen dong nhat ky noi ro bot vao dau: gio dang
     * choi, phan dang tam dung hay phieu chua bat dau. Khong giu phut nao thi khong ghi gi.
     */
    internal fun botGio(context: Context, gate: GateStore, phut: Int): String {
        val bot = phut.coerceAtLeast(1)
        val con = context.getString(R.string.child_name)
        val truoc = gate.state
        val cho = when (truoc) {
            GateState.ACTIVE -> "giờ chơi"
            GateState.PAUSED -> "phần đang tạm dừng"
            else -> "phiếu giờ chơi"
        }
        val conLai = gate.bot(bot) ?: return "$con không có giờ nào để bớt."
        if (conLai <= 0) {
            DayLog.add(context, "Ba Huy bớt $bot phút, hết $cho")
            return if (truoc == GateState.ACTIVE) "Bớt $bot phút là hết giờ chơi. Đã khoá."
            else "Bớt $bot phút là hết $cho."
        }
        DayLog.add(context, "Ba Huy bớt $bot phút, $cho còn $conLai phút")
        return "Đã bớt $bot phút, $cho còn $conLai phút."
    }

    /**
     * Cong bu gio cho mot dot viec nha tablet da bo lo.
     *
     * KHI NAO CO LENH NAY: ba bam xong het trong luc tablet dang tat. Truoc 8/10/2026, den luc
     * tablet song lai thi ban da qua nua tieng nen no bo qua, con app ben ba thi giu nguyen
     * dot do cho den khi tablet bao da nhan - ma tablet khong bao gio bao. Bang dieu khien
     * nhin thay canh do va go lenh nay thay ba. Tu 8/10/2026 tablet nhan dot do du tre bao
     * lau ([ThiHanhViecNha]), nen Bang dieu khien khong con go lenh nay; giu lai cho lenh cu.
     *
     * Vi sao khong dung [Lenh.CHO] cho gon: cau nhat ky. Le Hoa doc nhat ky tren man
     * hinh chinh, va "Xong viec nha (quet nha, rua chen): +20 phut" khac han "Ba Huy
     * cho 20 phut" - mot cai la cong minh lam ra, mot cai la qua nguoi lon cho.
     *
     * Ghi nhat ky va cong gio deu nho [ThiHanhViecNha.congGio], dung cai ham ma duong
     * binh thuong van dung, de hai duong khong de ra hai cau khac nhau.
     */
    private fun congViecNha(
        context: Context,
        gate: GateStore,
        phut: Int?,
        chu: String
    ): String {
        val bu = phut ?: return "Lệnh thiếu số phút, máy không cộng gì cả."
        if (bu !in 1..240) return "Số phút phải trong khoảng 1 đến 240."
        val ke = chu.ifBlank { "việc nhà" }
        if (gate.trongGioNgu()) {
            ThiHanhViecNha.congGio(context, gate, bu, ke)
            return "Đang giờ ngủ nên giữ $bu phút, ${CongSang.gioCong(context)} tablet cộng."
        }
        // Doc trang thai TRUOC khi cong: cap mot phieu moi doi cong sang GRANTED, nen
        // hoi sau thi cau tra loi lai noi ve trang thai vua tao ra chu khong phai
        // trang thai luc nhan lenh.
        val dangChoi = gate.state == GateState.ACTIVE
        val duoc = ThiHanhViecNha.congGio(context, gate, bu, ke)
            ?: return khongCapDuoc(context)
        return if (dangChoi) {
            "Đang chơi nên cộng thẳng $bu phút, còn $duoc phút."
        } else {
            "Đã cộng $bu phút cho việc nhà."
        }
    }

    /**
     * Ba Huy cho choi tiep: lenh TIEP va /tiep, chung mot ham de hai duong khong lech nhau.
     *
     * Chi cho chay khi Le Hoa choi duoc that (28/12/2026). Truoc do lenh goi thang
     * [GateStore.resume], nen con viec nha chua xong thi dong ho chay sau man chan viec nha,
     * dang mo toan bo may thi chay trong luc Ba Huy cam may, tablet tat man hinh thi chay ma
     * khong ai choi. Ca ba lan deu mat phut. Nut Choi tiep tren tablet da khoa hai chuyen dau
     * tu truoc.
     */
    internal fun choiTiep(context: Context, gate: GateStore): String {
        val con = context.getString(R.string.child_name)
        if (gate.state == GateState.PAUSED) {
            val giu = "Vẫn giữ ${gate.pausedMinutes()} phút."
            if (ParentMode.isActive(context)) {
                return "Máy đang mở toàn bộ nên chưa chạy giờ chơi. Đóng chế độ đó rồi cho chơi tiếp. $giu"
            }
            if (ViecNha.dangKhoa(context)) {
                return "$con còn việc nhà chưa xong (${ViecNha.keChuaXong(context)}) nên chưa chơi tiếp được. $giu"
            }
            gate.henChayKhiSang()?.let { phut ->
                DayLog.add(context, "Ba Huy cho chơi tiếp $phut phút, tablet đang tắt màn hình")
                return "Tablet đang tắt màn hình nên vẫn giữ $phut phút, $con bật màn hình lên là chạy tiếp."
            }
        }
        val tiep = gate.resume()
        return when {
            tiep != null -> {
                DayLog.add(context, "Ba Huy cho chơi tiếp $tiep phút")
                "Chơi tiếp, còn $tiep phút."
            }
            gate.state == GateState.LOCKED -> "Không còn phiên nào đang tạm dừng."
            else -> "$con đang không tạm dừng."
        }
    }

    /**
     * Ba Huy cho gio: cong vao phien dang chay, hoac cap mot phieu moi khong tru han
     * muc ngay. Lenh phai kem so phut: so phut mac dinh da bo (27/9/2026).
     *
     * Trong gio ngu thi giu so phut toi luc het gio ngu, tablet tu cong (anh Huy chot
     * 30/10/2026), y nhu bai cham trong gio ngu, xem [CongSang]. Truoc ngay do tablet tra
     * loi "Không cấp được: đang trong giờ ngủ": toi 29/10/2026 Ba Huy cho 20 phut viec nha
     * luc da qua gio ngu, va sang hom sau phai day som bam lai.
     */
    internal fun cho(context: Context, gate: GateStore, phut: Int?): String {
        val xin = phut ?: return "Lệnh thiếu số phút, máy không cho gì cả."
        val nguoi = "Ba Huy"

        if (xin > 0 && gate.trongGioNgu()) {
            CongSang.them(context, xin, baCho = true)
            val gio = CongSang.gioCong(context)
            DayLog.add(context, "$nguoi cho $xin phút trong giờ ngủ, $gio tablet cộng")
            return "Đang giờ ngủ nên giữ $xin phút, $gio tablet cộng."
        }

        if (gate.state == GateState.ACTIVE) {
            val conLai = gate.extend(xin)
            DayLog.add(context, "$nguoi cho thêm $xin phút giữa phiên")
            return "Đang chơi nên cộng thẳng $xin phút, còn ${conLai ?: 0} phút."
        }

        val duoc = gate.approve(wantedMinutes = xin, useQuota = false)
            ?: return khongCapDuoc(context)
        DayLog.add(context, "$nguoi cho $duoc phút")
        ApprovalService.ensureRunning(context)
        return "Đã cho $duoc phút (chưa tính giờ)."
    }

    /**
     * Sua ban cham theo ket qua Claude cham lai. Luat nam o [SuaCham].
     *
     * Cap gio TRUOC, ghi so SAU, y het duong AI tu cham. Cap khong duoc thi cau van
     * dang cho sua, va Ba Huy gui lai luc khac duoc. Rieng gio ngu thi ghi so ngay va giu
     * so phut toi luc het gio ngu, xem [CongSang].
     *
     * Ghi ca nhat ky lan loi nhan: Le Hoa doc ca hai tren man hinh chinh, va con can
     * biet la may da nham chu khong phai con tu dung nhien duoc them gio.
     */
    internal fun suaCham(context: Context, gate: GateStore, giaTri: Any?): String {
        val danhSach = (giaTri as? List<*>).orEmpty().mapNotNull { m ->
            val o = m as? Map<*, *> ?: return@mapNotNull null
            val ma = (o["ma"] as? String)?.trim().orEmpty()
            // soDong: so dong Claude ghi o lan cham lai, Bang dieu khien gui kem tu 29/9/2026.
            // Firestore tra so la Long.
            val soDong = (o["soDong"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            if (ma.isEmpty()) null else SuaCham.Cau(ma, (o["de"] as? String).orEmpty(), soDong)
        }
        if (danhSach.isEmpty()) return "Lệnh thiếu danh sách câu, máy không sửa gì."

        val chuanBi = SuaCham.chuanBi(context, danhSach)
        if (chuanBi.cac.isEmpty() && chuanBi.choSoDong.isEmpty()) {
            return "Không còn câu nào trong số đó đang chờ sửa, máy không cộng gì."
        }
        val con = context.getString(R.string.child_name)
        val boQua = if (chuanBi.boQua.isEmpty()) "" else {
            " Bỏ qua ${chuanBi.boQua.joinToString(", ")} vì không còn chờ sửa."
        }

        // Cau dung ma chua co so dong: khong ghi so, van cho sua (29/9/2026). Ghi xong voi 0
        // phut thi cau do khong bao gio duoc tra gio nua, xem SuaCham.
        val keThieu = chuanBi.choSoDong.joinToString(", ") { it.ma }
        val choDong = if (keThieu.isEmpty()) "" else {
            DayLog.add(context, "Ba Huy chấm lại câu $keThieu: đúng nhưng chưa có số dòng, câu vẫn chờ sửa")
            " Câu $keThieu đúng nhưng chưa có số dòng nên máy chưa cộng giờ, câu vẫn chờ sửa. " +
                "Dán lại kết quả Claude có số dòng bằng bản Bảng điều khiển mới."
        }
        if (chuanBi.cac.isEmpty()) return choDong.trim() + boQua

        // Ba Huy cham lai trong gio ngu (Ba Huy chon ngay 27/9/2026): ghi so ngay, phut thi
        // giu toi luc het gio ngu. Tran ngay xet luc cong, xem CongSang.
        val xin = chuanBi.phut
        if (xin > 0 && gate.trongGioNgu()) {
            val daGhi = SuaCham.ghi(context, chuanBi)
            runCatching { DongBo.daySoCai(context, daGhi) }
            CongSang.them(context, xin)
            val ke = daGhi.joinToString(", ") { it.ma }
            val gio = CongSang.gioCong(context)
            DayLog.add(context, "Ba Huy chấm lại câu $ke: $con làm đúng, giữ $xin phút tới $gio")
            SoCaiBai.datLoiNhan(
                context,
                "Ba Huy chấm lại: câu $ke $con làm đúng rồi, máy chấm nhầm. " +
                    "Hết giờ ngủ lúc $gio thì được thêm $xin phút.",
                tinVui = true
            )
            return "Đã sửa câu $ke thành đúng. Đang giờ ngủ nên giữ $xin phút, $gio tablet cộng.$choDong$boQua"
        }

        // Tinh truoc so phut con vao duoc tran ngay, y nhu [duyet]: GateStore cat bot ma
        // khong bao ai, con cau tra loi, nhat ky va so thi phai noi so phut con nhan that.
        // So phut cua cac cau sua da qua tran rieng cua bai dan do trong [SuaCham]; khong
        // con tran ngay de cat them (29/9/2026).
        val phut = xin
        if (xin > 0) {
            if (phut <= 0) return khongCapDuoc(context)
            val dangChoi = gate.state == GateState.ACTIVE
            val duoc = if (dangChoi) {
                gate.extend(phut, useQuota = true)
            } else {
                gate.approve(wantedMinutes = phut, useQuota = true)
            }
            if (duoc == null) return khongCapDuoc(context)
            if (!dangChoi) ApprovalService.ensureRunning(context)
        }

        val daGhi = SuaCham.ghi(context, chuanBi, daCap = phut)
        runCatching { DongBo.daySoCai(context, daGhi) }

        val ke = daGhi.joinToString(", ") { it.ma }
        DayLog.add(
            context,
            "Ba Huy chấm lại câu $ke: $con làm đúng" + if (phut > 0) ", +$phut phút" else ""
        )
        // Tin vui ca khi khong co phut nao: cau do da thanh dung, con khong con gi phai lam.
        SoCaiBai.datLoiNhan(
            context,
            "Ba Huy chấm lại: câu $ke $con làm đúng rồi, máy chấm nhầm." +
                if (phut > 0) " Được thêm $phut phút." else "",
            tinVui = true
        )
        val catBot = if (phut in 1 until xin) " Hôm nay chỉ còn $phut phút trong hạn mức." else ""
        return "Đã sửa câu $ke thành đúng" +
            (if (phut > 0) ", cộng $phut phút." else ", không có phút nào để cộng.") + catBot + choDong + boQua
    }

    /**
     * Cham mot bai dang cho theo ket qua Claude. Tu 28/9/2026 day la duong cham duy nhat:
     * tablet khong tu cham nua. Truoc do lenh nay chi dung khi may chua cham bai do, vi
     * tablet tat cham AI hay AI hong luc con nop.
     *
     * O day chi dung ban cham. Cap gio, ghi so va bao Telegram lam trong ApprovalService,
     * bang dung doan xu ly ban cham cua AI - xem [ApprovalService.chamTheoClaude]. Nen
     * cau tra loi o day chi noi da nhan, con so phut thi di tin Telegram.
     *
     * Chi cham bai con dang cho duyet. Bai Ba Huy da duyet tay hay tu choi thi thoi:
     * gio da cap roi, cham them la cap lan hai.
     *
     * [chupLai] la ma cac cau Ba Huy bam "Chụp lại" o lenh XUCAU, xem [xuCau].
     */
    internal fun chamTheoClaude(
        context: Context,
        gate: GateStore,
        baiId: String?,
        giaTri: Any?,
        chupLai: List<String> = emptyList()
    ): String {
        val id = baiId?.trim().orEmpty()
        if (id.isEmpty()) return "Lệnh thiếu mã bài, máy không chấm."
        if (gate.baiDangCho().none { it.id == id }) {
            return "Bài này không còn chờ duyệt nên máy không chấm nữa."
        }
        val pham = KhaiChoCham.lay(context, id)
        val ket = ChamTheoClaude.banCham(context, giaTri, pham)
            ?: return "Lệnh thiếu danh sách câu, máy không chấm."
        ApprovalService.chamTheoClaude(context, id, ket, pham, chupLai)
        return "Đã nhận kết quả Claude, tablet đang chấm. Số phút báo trên Telegram."
    }

    /**
     * Ba Huy mo mot de thi in san cho con, xem [Lenh.MO_DE_THI]. De mo ra nam o trang Luyen
     * tap nhu moi de Giai de; con bam vao, bam Bat dau thi dong ho moi chay.
     */
    internal fun moDeThi(context: Context, ma: String?): String {
        val maDe = ma?.trim().orEmpty()
        if (maDe.isEmpty()) return "Lệnh thiếu mã đề, máy không mở đề nào."
        val kq = vn.huytl.homeworkgate.data.GiaiDe.moDeThi(context, maDe, choBa = true)
        val de = kq.de ?: return kq.loi ?: "Máy chưa mở được đề $maDe."
        val con = context.getString(R.string.child_name)
        // Kem ten mon (1/10/2026): Toan va KHTN cung co "Đề giữa kì 1 số 2".
        val ten = "${de.ten} ${vn.huytl.homeworkgate.data.GiaiDe.tenMon(de.mon)}"
        return if (de.daBatDau) "$con đang làm $ten."
        else "Đã mở $ten (${de.cauIds.size} câu, ${de.phutGoiY} phút). $con vào Luyện tập để làm."
    }

    /**
     * Ba Huy mo nhieu de thi mot lan, xem [Lenh.MO_CAC_DE_THI]. Moi de di qua dung
     * [vn.huytl.homeworkgate.data.GiaiDe.moDeThi] nhu lenh mo mot de, roi gop cau tra loi:
     * "Đã mở 3 đề Toán: Đề giữa kì 1 số 6, Đề cuối kì 1 số 1, Đề cuối kì 1 số 3." Mo duoc dung
     * mot de thi tra loi y nhu [moDeThi] (co so cau, so phut). De khong mo duoc thi ghi them ly do
     * cua tung de, de Ba Huy khong phai doan de nao da len trang Luyen tap.
     *
     * Ma trung trong danh sach thi chi mo mot lan. Ten mon chi ghi mot lan khi moi de cung mon
     * (hop "Xem đề" la cua mot mon nen thuong la vay), khong thi ghi sau tung de.
     */
    internal fun moCacDeThi(context: Context, giaTri: Any?, bayGio: Long = System.currentTimeMillis()): String {
        val cacMa = (giaTri as? List<*>).orEmpty().mapNotNull { (it as? String)?.trim()?.takeIf { m -> m.isNotEmpty() } }.distinct()
        if (cacMa.isEmpty()) return "Lệnh thiếu mã đề, máy không mở đề nào."
        val gd = vn.huytl.homeworkgate.data.GiaiDe
        val con = context.getString(R.string.child_name)
        val ketQua = cacMa.map { gd.moDeThi(context, it, choBa = true, bayGio = bayGio) }
        val moi = ketQua.mapNotNull { it.de }.filter { !it.daBatDau }
        val dangLam = ketQua.mapNotNull { it.de }.filter { it.daBatDau }
        val loi = ketQua.mapNotNull { kq -> kq.loi.takeIf { kq.de == null } }
        if (moi.size == 1 && dangLam.isEmpty() && loi.isEmpty()) {
            val de = moi.single()
            return "Đã mở ${de.ten} ${gd.tenMon(de.mon)} (${de.cauIds.size} câu, ${de.phutGoiY} phút). $con vào Luyện tập để làm."
        }
        val motMon = (moi + dangLam).map { it.mon }.distinct().singleOrNull()
        fun ten(de: vn.huytl.homeworkgate.kho.DeGiai) = if (motMon != null) de.ten else "${de.ten} ${gd.tenMon(de.mon)}"
        val cau = mutableListOf<String>()
        if (moi.isNotEmpty()) {
            val mon = motMon?.let { " ${gd.tenMon(it)}" }.orEmpty()
            cau += "Đã mở ${moi.size} đề$mon: ${moi.joinToString(", ") { ten(it) }}."
        }
        if (dangLam.isNotEmpty()) cau += "$con đang làm ${dangLam.joinToString(", ") { ten(it) }}."
        if (loi.isNotEmpty()) cau += "Không mở được ${loi.size} đề: ${loi.joinToString(" ")}"
        return cau.joinToString(" ")
    }

    /**
     * Ba Huy dong mot de thi con chua bat dau, xem [Lenh.DONG_DE_THI] va
     * [vn.huytl.homeworkgate.data.GiaiDe.dongDeThi]. Cau tra loi noi ro tablet se khong tu mo lai
     * de do, de Ba Huy khong tuong de se quay lai sau het han.
     */
    internal fun dongDeThi(context: Context, ma: String?): String {
        val maDe = ma?.trim().orEmpty()
        if (maDe.isEmpty()) return "Lệnh thiếu mã đề, máy không đóng đề nào."
        val kq = vn.huytl.homeworkgate.data.GiaiDe.dongDeThi(context, maDe)
        val de = kq.de ?: return kq.loi ?: "Máy chưa đóng được đề $maDe."
        return "Đã đóng ${de.ten} ${vn.huytl.homeworkgate.data.GiaiDe.tenMon(de.mon)}. " +
            "Tablet không tự mở lại đề này."
    }

    /**
     * Bat tat Tailscale, go loi khong day, go loi USB tu nhom "Truy cập từ xa" o the Cai dat cua
     * Bang dieu khien (anh Huy chot 5/11/2026), hay chi doc lai tinh trang ([TuXa.XEM]). Cung
     * cac ham voi ba lenh Telegram /tailscale, /goloi, /goloiusb, xem guard/TruyCapTuXa.
     *
     * Tra ve chuoi rong, khong ghi traLoi: cau do chi hien o the Gio choi, ma luc nay Ba Huy
     * dang o the Cai dat. Tinh trang ghi vao hop/tuxa ngay luc nhan lenh, roi lan nua khi viec
     * cham xong (Tailscale noi, tim cong go loi). Cau bao chi ghi khi viec khong thanh
     * ([TruyCapTuXa.Bao.loi]): viec thanh thi cong tac ben kia da gat theo tinh trang moi.
     */
    private fun tuXa(context: Context, viec: String, bat: Boolean): String {
        val ung = context.applicationContext
        DongBo.xoaTinTuXa(ung)
        val sau: (TruyCapTuXa.Bao) -> Unit = { bao ->
            if (bao.loi) DongBo.baoTuXa(ung, viec, bao.chu)
            DongBo.dayTuXa(ung)
        }
        val bao = when (viec) {
            TuXa.XEM -> null
            TuXa.TAILSCALE ->
                if (bat) TruyCapTuXa.batTailscale(ung, false, sau)
                else TruyCapTuXa.tatTailscale(ung, false)
            TuXa.GO_LOI ->
                if (bat) TruyCapTuXa.batGoLoiKhongDay(ung, false, sau)
                else TruyCapTuXa.tatGoLoiKhongDay(ung)
            TuXa.GO_LOI_USB -> TruyCapTuXa.goLoiUsb(ung, bat)
            else -> TruyCapTuXa.Bao("Tablet không hiểu việc \"$viec\".", loi = true)
        }
        if (viec == TuXa.TAILSCALE || viec == TuXa.GO_LOI || viec == TuXa.GO_LOI_USB) {
            DayLog.add(ung, "Ba Huy ${if (bat) "bật" else "tắt"} ${TruyCapTuXa.ten(viec)} từ xa")
        }
        bao?.takeIf { it.loi }?.let { DongBo.baoTuXa(ung, viec, it.chu) }
        DongBo.dayTuXa(ung)
        // Tat Tailscale thi app Tailscale ngat sau mot hai giay: doc ngay luc nay van thay dia
        // chi 100.x, cong tac ben kia khong gat. Doc lai lan nua sau khi no ngat.
        if (viec == TuXa.TAILSCALE && !bat) {
            Handler(Looper.getMainLooper()).postDelayed({ DongBo.dayTuXa(ung) }, CHO_TAILSCALE_NGAT_MS)
        }
        return ""
    }

    private const val CHO_TAILSCALE_NGAT_MS = 3_000L

    /**
     * Ba Huy cho con nghi hoc mot ngay ngoai lich, hay bo ngay nghi da cho. Xem [Lenh.NGHI_HOC]
     * va [vn.huytl.homeworkgate.data.NgayNghi.ngayThem].
     *
     * Moi lan ghi thi bo luon cac ngay da qua: danh sach chi can tu hom nay tro di, va trang
     * thai gui sang dien thoai khong phai keo theo ngay cu. Ngay da nghi san theo lich (chu
     * nhat, le, Tet) thi khong ghi them, noi ro ngay do nghi vi dau.
     *
     * @param ngayChu ngay dang yyyyMMdd. @param nghi false la bo ngay nghi do.
     */
    internal fun nghiHoc(
        context: Context,
        ngayChu: String,
        nghi: Boolean,
        now: Long = System.currentTimeMillis()
    ): String {
        val cal = docNgay(ngayChu) ?: return "Lệnh thiếu ngày, máy không đổi gì."
        val ngay = NgayNghi.soNgay(cal)
        val homNay = NgayNghi.soNgay(
            Calendar.getInstance().apply { timeInMillis = now }
        )
        val ten = "${ThoiKhoaBieu.tenThu(cal.get(Calendar.DAY_OF_WEEK))} " +
            "%02d/%02d".format(cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1)
        val con = context.getString(R.string.child_name)
        val prefs = Prefs.get(context)
        val cu = prefs.ngayNghiThem.filter { it >= homNay }.toSet()

        if (!nghi) {
            prefs.ngayNghiThem = cu - ngay
            // Laptop cung bo khoa gio di hoc theo ngay nghi them (anh Huy chot 14/11/2026).
            runCatching { Laptop.ghiNghiHoc(context) }
            if (ngay !in cu) return "Ngày $ten không có trong danh sách cho nghỉ."
            DayLog.add(context, "Ba Huy bỏ ngày nghỉ học $ten")
            return "Đã bỏ ngày nghỉ $ten, ngày đó tablet chặn giờ học như thường."
        }
        if (ngay < homNay) return "Ngày $ten đã qua, máy không đổi gì."
        NgayNghi.tenTheoLich(cal)?.let {
            // Chu nhat ma Ba Huy bat khoa gio di hoc (KhoaHoc, 14/11/2026) thi cho nghi duoc: lich
            // coi chu nhat la ngay nghi, nhung may van khoa theo gio Ba Huy dat.
            val chuNhatCoKhoa = cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY &&
                !KhoaHoc.nghiTheoLich(cal) && prefs.khoaHoc[Calendar.SUNDAY]?.bat == true
            if (!chuNhatCoKhoa) return "Ngày $ten đã nghỉ sẵn theo lịch ($it), máy không đổi gì."
        }
        prefs.ngayNghiThem = cu + ngay
        runCatching { Laptop.ghiNghiHoc(context) }
        if (ngay in cu) return "Ngày $ten đã cho nghỉ rồi."
        DayLog.add(context, "Ba Huy cho $con nghỉ học $ten")
        return "Đã cho $con nghỉ học $ten: không chặn giờ học, không nhắc soạn tập."
    }

    /** Ngay dang yyyyMMdd thanh Calendar luc 0 gio. null la sai dang hay ngay khong co that. */
    private fun docNgay(chu: String): Calendar? {
        val so = chu.trim().takeIf { it.length == 8 }?.toIntOrNull() ?: return null
        val cal = GregorianCalendar(so / 10_000, so / 100 % 100 - 1, so % 100)
        // GregorianCalendar tu lan "31/02" sang thang sau: so lai de bo ngay khong co that.
        return cal.takeIf { NgayNghi.soNgay(it) == so }
    }

    /**
     * Ba Huy bo cau sai khoi danh sach can sua cua con, khong cong phut. Xem [Lenh.BO_SUA]
     * va [vn.huytl.homeworkgate.data.BoSua].
     *
     * Ghi nhat ky de Le Hoa (va Ba Huy khi xem lai) biet dong "câu cần sửa" ngan di vi dau.
     */
    internal fun boSua(context: Context, giaTri: Any?): String {
        val danhSach = (giaTri as? List<*>).orEmpty().mapNotNull { m ->
            val o = m as? Map<*, *> ?: return@mapNotNull null
            val ma = (o["ma"] as? String)?.trim().orEmpty()
            if (ma.isEmpty()) null else ma to (o["de"] as? String).orEmpty()
        }
        if (danhSach.isEmpty()) return "Lệnh thiếu danh sách câu, máy không bỏ câu nào."
        val kq = vn.huytl.homeworkgate.data.BoSua.boTheoMa(context, danhSach)
        val khongThay = if (kq.khongThay.isEmpty()) "" else {
            " Câu ${kq.khongThay.joinToString(", ")} không còn chờ sửa."
        }
        if (kq.daBo.isEmpty()) return "Không có câu nào để bỏ.$khongThay"
        val ke = kq.daBo.joinToString(", ")
        DayLog.add(context, "Ba Huy bỏ câu $ke khỏi danh sách cần sửa")
        return "Đã bỏ câu $ke khỏi danh sách cần sửa, không cộng phút.$khongThay"
    }

    /**
     * Ba Huy tu xu cac cau Claude doc chua chac hay khong ghi so dong. Xem [Lenh.XU_CAU].
     *
     * Bang dieu khien gui lai nguyen ban cham cua Claude, cau nao Ba Huy xu thi da doi: chac
     * la true, dung va soDong theo Ba Huy, cau can chup lai thi chupLai la true. Nen o day di
     * dung duong [chamTheoClaude]: mot luat tinh phut, mot cho ghi so. Cau chup lai thi nhan
     * con chup lai, khong tinh la sai.
     *
     * Loi nhan "Ba Huy nhờ chụp lại câu ..." do ApprovalService viet, sau cung, khi cham xong.
     * Truoc 1/10/2026 ham nay tu ghi cau do ngay luc nhan lenh, nhung phan cham chay sau trong
     * service roi ghi loi nhan cua no de len: con khong thay loi nho chup lai o dau ca, cac cau
     * khac dung het thi chi thay "Bài tốt!".
     */
    internal fun xuCau(
        context: Context,
        gate: GateStore,
        baiId: String?,
        giaTri: Any?
    ): String {
        val cac = ((giaTri as? Map<*, *>)?.get("cac") ?: giaTri) as? List<*>
        val chupLai = cac.orEmpty().mapNotNull { it as? Map<*, *> }
            .filter { it["chupLai"] as? Boolean == true }
            .mapNotNull { (it["ma"] as? String)?.trim()?.takeIf { m -> m.isNotEmpty() } }
        hienCauChupLai(context, gate, baiId, giaTri, chupLai)
        val tra = chamTheoClaude(context, gate, baiId, giaTri, chupLai)
        DayLog.add(context, "Ba Huy tự xử câu chưa chắc của bài" +
            if (chupLai.isEmpty()) "" else ", nhờ chụp lại ${chupLai.joinToString(", ")}")
        return tra
    }

    /**
     * Cau Ba Huy nho chup lai ([chupLai], ma Claude) thoi an khoi danh sach can sua cua con, xem
     * [CauChuaRo]: con thay cau do va bam nop lai tren the bai. Chi khi bai con cho, tuc la lenh
     * XU_CAU con duoc cham. Tach rieng de kiem thu goi thang, khong phai bat ApprovalService.
     */
    internal fun hienCauChupLai(
        context: Context,
        gate: GateStore,
        baiId: String?,
        giaTri: Any?,
        chupLai: List<String>
    ) {
        val id = baiId?.trim().orEmpty()
        if (chupLai.isEmpty() || gate.baiDangCho().none { it.id == id }) return
        ChamTheoClaude.banCham(context, giaTri, KhaiChoCham.lay(context, id))?.cac.orEmpty()
            .filter { it.maGoc.ifBlank { it.ma }.trim() in chupLai }
            .forEach { CauChuaRo.bo(context, SoCaiBai.khoaCua(it)) }
    }

    /**
     * Ket qua Claude doc vo dan do, tu Bang dieu khien ban cu. Xem [Lenh.DOC_VO].
     *
     * Tu 30/9/2026 may doc khong duoc thi con tu go ngay tren tablet, khong con tam vo nao cho
     * Ba Huy nho Claude doc, nen lenh nay khong con cho nao de ghi. Tra loi cho ro thay vi im
     * lang, de Ba Huy biet vi sao.
     */
    internal fun docVo(context: Context): String =
        "Tablet không còn nhận kết quả đọc vở: từ 30/9/2026 máy đọc không được thì " +
            "${context.getString(R.string.child_name)} tự gõ vở dặn dò trên tablet."

    /**
     * Dua tin cua co giao vao kho tin tren tablet, roi bao len. Y het lenh /tinco ben
     * Telegram, chung ca cau tra loi.
     *
     * [luc] la luc Ba Huy bam gui tren dien thoai. Lenh nay duoc phep den muon - xem
     * cho bo lenh qua cu o [lam] - nen gio tablet nhan co the la sang hom sau, ma man
     * Tin cua co thi ghi gio gui.
     */
    internal fun tinCo(context: Context, chu: String, luc: Long): String {
        if (chu.isBlank()) return "Tin rỗng, không đưa lên."
        KhoTinCuaCo(context).them(chu, luc)
        ChuongTin.baoTinCuaCo(context)
        return "Đã đưa lên tablet rồi."
    }

    /**
     * Vi sao khong cap duoc. Trong gio ngu thi noi rieng: truoc 30/10/2026 luc do Cho choi
     * ngay cung khong cap duoc, ma cau cu van bao bam no. Tu ngay do nut Cho trong gio ngu
     * giu phut toi sang, xem [cho].
     */
    private fun khongCapDuoc(context: Context): String {
        val prefs = Prefs.get(context)
        val tu = prefs.hardStopMinuteOfDay
        val den = prefs.gioDayMinuteOfDay
        val gate = GateStore(context)
        if (gate.trongGioNgu()) {
            return "Không cấp được: đang trong giờ ngủ " +
                "%02d:%02d-%02d:%02d.".format(tu / 60, tu % 60, den / 60, den % 60)
        }
        return "Không cấp được lúc này, tablet vừa đổi trạng thái. Bấm lại lần nữa."
    }

    /**
     * Doi mot muc cau hinh.
     *
     * Dien thoai khong ghi thang vao ban sao cau hinh tren Firestore; no gui lenh
     * qua day. Nho the, moi gia tri deu di qua dung mot cho kiem tra, va con so hien
     * ben kia luon la con so that dang chay chu khong phai con so vua mong muon.
     */
    internal fun doiCaiDat(context: Context, ten: String, giaTri: Any?): String {
        val prefs = Prefs.get(context)
        val so = (giaTri as? Number)?.toInt()

        val cau = when (ten) {
            // Bang dieu khien ban cu con dong "Moi lan duyet". So phut mac dinh da bo
            // (27/9/2026): nut duyet nao cung ghi so phut cu the.
            "phutMacDinh" -> return "Số phút mặc định đã bỏ, nút duyệt nào cũng ghi số phút."
            // Bang dieu khien ban cu con dong "Tối đa mỗi ngày". Tran ngay da bo (29/9/2026):
            // moi phan co tran rieng, khong con mot so chung de chinh.
            "tranPhutMoiNgay" -> return "Trần mỗi ngày đã bỏ: mỗi phần có trần riêng, tối đa ${LuatCongGio.TRAN_NGAY} phút một ngày."
            "gioNgu" -> {
                val v = so?.coerceIn(0, 24 * 60 - 1) ?: return "Thiếu giờ."
                prefs.hardStopMinuteOfDay = v
                // Bao thuc canh moc di ngu phai doi theo, khong thi no con danh
                // thuc theo gio cu cho den lan khoi dong may sau.
                vn.huytl.homeworkgate.guard.MocGio.datLai(context)
                "Giờ ngủ giờ là %02d:%02d.".format(v / 60, v % 60)
            }
            "gioDay" -> {
                val v = so?.coerceIn(0, 24 * 60 - 1) ?: return "Thiếu giờ."
                prefs.gioDayMinuteOfDay = v
                "Giờ dậy giờ là %02d:%02d.".format(v / 60, v % 60)
            }
            "khoaCaiDat" -> {
                val v = giaTri as? Boolean ?: return "Giá trị không phải bật/tắt."
                prefs.lockSystemSettings = v
                if (v) "Đã khoá màn Cài đặt của máy." else "Đã mở màn Cài đặt của máy."
            }
            // Bang dieu khien ban cu con cong tac "Chấm bài bằng AI trên tablet". Tu
            // 28/9/2026 tablet khong con may cham nao de bat: bai nao cung do Claude cham.
            "chamBangAi" -> return "Tablet không còn tự chấm, bài nào cũng chấm bằng Claude."
            "appChoPhep" -> {
                prefs.allowedPackages = danhSach(giaTri)
                "Danh sách app dùng khi hết giờ chơi: ${prefs.allowedPackages.size} app."
            }
            "appMoiLuc" -> {
                prefs.moiLucPackages = danhSach(giaTri)
                "Danh sách app dùng mọi lúc: ${prefs.moiLucPackages.size} app."
            }
            "appChan" -> {
                prefs.blockedPackages = danhSach(giaTri)
                "Danh sách app chặn hẳn: ${prefs.blockedPackages.size} app."
            }
            // Bang dieu khien co muc nay tu 27/9/2026. Truoc do chi sua tren tablet.
            "appNhac" -> {
                prefs.nhacPackages = danhSach(giaTri)
                "Danh sách app được nghe nền: ${prefs.nhacPackages.size} app."
            }
            // Gui lai danh sach cung la cach Ba Huy bat lai VPN vua bi app khac chiem,
            // nen quen dau bi da va xet lai ngay ca khi danh sach khong doi.
            "appCatMang" -> {
                prefs.catMangPackages = danhSach(giaTri)
                CatMangVpn.boCoBiDa(context)
                CatMangVpn.dongBo(context)
                val so = prefs.catMangPackages.size
                if (so > 0 && !CatMangVpn.daChoPhep(context)) {
                    "Danh sách app cắt mạng khi bị khoá: $so app. Tablet chưa cho phép " +
                        "VPN nên chưa cắt được: vào Cài đặt của app Nộp bài trên tablet, " +
                        "bấm dòng cảnh báo VPN, bấm Xong rồi chọn OK."
                } else {
                    "Danh sách app cắt mạng khi bị khoá: $so app."
                }
            }
            "appAi" -> {
                prefs.aiPackages = danhSach(giaTri)
                "Danh sách app AI ghi câu hỏi: ${prefs.aiPackages.size} app."
            }
            // Mot phut choi doi duoc may phut xem phim tren laptop (7/10/2026), xem Laptop. Cau
            // tra loi hien tren Bang dieu khien; tu 9/10/2026 ghi "phút xem phim" thay "phút
            // Netflix" (anh Huy chot, laptop xem ca YouTube). Ten khoa tiLeNetflix giu nguyen.
            "tiLeNetflix" -> {
                val v = so?.takeIf { it in 1..10 } ?: return "Tỉ lệ phải là số từ 1 đến 10."
                prefs.tiLeNetflix = v
                "1 phút chơi giờ đổi được $v phút xem phim."
            }
            "gioiHanApp" -> {
                @Suppress("UNCHECKED_CAST")
                val m = giaTri as? Map<String, Number> ?: return "Giá trị không đúng dạng."
                m.forEach { (goi, p) -> GioiHanApp.datHan(context, goi, p.toInt()) }
                "Đã đổi giới hạn cho ${m.size} app."
            }
            // Tiet kiem pin (5/11/2026), xem TietKiemPin. Doi xong thi ap ngay: dang tat man hinh
            // du lau ma vua bat thi tiet kiem luon, vua tat thi hoan lai luon.
            // Gio di hoc cua tablet theo tung thu (anh Huy chot 14/11/2026), xem KhoaHoc. Gio
            // cua laptop la bo rieng, Bang dieu khien ghi thang vao laptop/{maNha}.
            Duong.F_KHOA_HOC -> {
                val (moi, loi) = KhoaHoc.tuLenh(giaTri, prefs.khoaHoc)
                if (moi == null) return loi ?: "Giá trị không đúng dạng."
                prefs.khoaHoc = moi
                "Giờ đi học của tablet: ${KhoaHoc.moTa(moi)}."
            }
            // The nhac hien truoc gio khoa bao nhieu phut (anh Huy chot 29/12/2026), 0 la khong nhac.
            Duong.F_NHAC_DI_HOC -> {
                val v = so?.takeIf { it in Duong.CAC_MUC_NHAC_DI_HOC } ?: return "Số phút không có trong danh sách."
                prefs.nhacDiHoc = v
                if (v == 0) "Không nhắc trước giờ đi học."
                else "Nhắc trước giờ đi học $v phút."
            }
            // Khoang Le Hoa tu lay phut tu quy (anh Huy chot 28/12/2026), xem GioLayQuy.
            Duong.F_GIO_LAY_QUY -> {
                val (moi, loi) = GioLayQuy.tuLenh(giaTri, prefs.gioLayQuy)
                if (moi == null) return loi ?: "Giá trị không đúng dạng."
                prefs.gioLayQuy = moi
                "${GioLayQuy.moTa(moi)}."
            }
            // Muc toi da tung phan kiem gio va phan tram chung (anh Huy chot 29/12/2026), xem MucKiemGio.
            MucKiem.TEN -> {
                val (moi, cauTra) = MucKiemGio.tuLenh(giaTri, prefs.mucKiemGio)
                if (moi == null) return cauTra
                prefs.mucKiemGio = moi
                cauTra
            }
            // Mo phan lop 9 (30/11/2026, Ba Huy chot), xem kho/Lop. Nhat ky ghi "Ba Huy mở phần lớp 9."
            // trong Lop.datMoLop9, nen tra ve truoc dong "Ba Huy đổi cài đặt" chung o cuoi ham.
            Duong.F_MO_LOP9 -> {
                val v = giaTri as? Boolean ?: return "Giá trị không phải bật/tắt."
                vn.huytl.homeworkgate.kho.Lop.datMoLop9(context, v)
                DongBo.dayCaiDat(context)
                return vn.huytl.homeworkgate.kho.Lop.cauTinhTrang(v)
            }
            CaiDatPin.BAT -> {
                val v = giaTri as? Boolean ?: return "Giá trị không phải bật/tắt."
                prefs.pinBat = v
                TietKiemPin.apDung(context)
                if (v) "Đã bật tự động tiết kiệm pin." else "Đã tắt tự động tiết kiệm pin."
            }
            CaiDatPin.PHUT -> {
                val v = so?.takeIf { it in CaiDatPin.CAC_MUC_PHUT } ?: return "Số phút không có trong danh sách."
                prefs.pinPhut = v
                TietKiemPin.apDung(context)
                if (v == 0) "Tắt màn hình là bật Tiết kiệm pin ngay."
                else "Tắt màn hình $v phút thì bật Tiết kiệm pin."
            }
            CaiDatPin.PHUT_DUNG -> {
                val v = so?.takeIf { it in CaiDatPin.CAC_MUC_PHUT_DUNG } ?: return "Số phút không có trong danh sách."
                prefs.pinPhutDung = v
                TietKiemPin.apDung(context)
                "Tắt màn hình $v phút thì tạm dừng app."
            }
            CaiDatPin.APPS -> {
                prefs.tamDungPackages = danhSach(giaTri)
                TietKiemPin.apDung(context)
                "Danh sách app tạm dừng khi tắt màn hình: ${prefs.tamDungPackages.size} app."
            }
            else -> return "Không có mục cài đặt tên $ten."
        }

        DayLog.add(context, "Ba Huy đổi cài đặt: $cau")
        // Ghi lai ban sao ngay, khong doi nhip tim: man Cai dat ben dien thoai dang
        // mo, va con so cu nam do them mot phut la Ba Huy bam lai lan nua.
        DongBo.dayCaiDat(context)
        return cau
    }

    /**
     * Go hai nut Duyet / Khong duyet nam duoi tin nop bai ben Telegram.
     *
     * Xu ly bai bang app Bang dieu khien thi ben Telegram khong biet gi, va hai cai
     * nut cu van nam nguyen duoi anh. Bam vao do sau nay khong cap gio hai lan -
     * [vn.huytl.homeworkgate.telegram.ApprovalService] kiem tra bai con trong hang
     * cho khong roi moi lam - nhung no tra ve "Yeu cau nay cu roi", ma doc cau do
     * trong luc dang tim xem bai da duyet chua thi roi tri. Go han cho sach.
     *
     * Ham goi no dang chay o luong chinh, trong callback cua Firestore, nen phai nem
     * sang luong nen: goi mang o luong chinh la NetworkOnMainThreadException. Nem
     * xong thi quen di - go khong duoc cung chi thua hai cai nut chet.
     */
    private fun goNutBenTelegram(context: Context, messageId: Long) {
        if (messageId == 0L) return
        val prefs = Prefs.get(context)
        if (prefs.botToken.isBlank() || prefs.parentChatId == 0L) return
        thread(isDaemon = true) {
            runCatching {
                TelegramClient(prefs.botToken).clearReplyMarkup(prefs.parentChatId, messageId)
            }
        }
    }

    private fun danhSach(giaTri: Any?): Set<String> =
        (giaTri as? List<*>).orEmpty().filterIsInstance<String>().toSet()
}
