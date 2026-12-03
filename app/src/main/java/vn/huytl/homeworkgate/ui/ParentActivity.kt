package vn.huytl.homeworkgate.ui

import android.app.admin.DevicePolicyManager
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import vn.huytl.homeworkgate.R
import vn.huytl.homeworkgate.data.EndReason
import vn.huytl.homeworkgate.data.GateState
import vn.huytl.homeworkgate.data.GateStore
import vn.huytl.homeworkgate.data.NhatKySuDung
import vn.huytl.homeworkgate.data.Prefs
import vn.huytl.homeworkgate.data.TinhLoiNhac
import vn.huytl.homeworkgate.databinding.ActivityParentBinding
import vn.huytl.homeworkgate.dongbo.DongBo
import vn.huytl.homeworkgate.guard.ParentMode
import vn.huytl.homeworkgate.kho.Lop
import vn.huytl.homeworkgate.guard.PhienQuanLy
import vn.huytl.homeworkgate.guard.Permissions
import vn.huytl.homeworkgate.telegram.ApprovalService
import vn.huytl.homeworkgate.telegram.Notifier
import vn.huytl.homeworkgate.telegram.TelegramClient

/**
 * Bang dieu khien cua Ba Huy ngay tren may, cho luc dang cam tablet trong tay va
 * khong muon moc dien thoai ra go lenh Telegram.
 *
 * Vao duoc day nghia la da qua PIN o man chon nguoi dung, nen trong nay khong hoi
 * PIN them nua. Tru hai luc: roi may lau roi quay lai, va Android dung lai trang nay
 * sau khi tat ngam app. Xem [HoiLaiPin].
 */
class ParentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityParentBinding
    private lateinit var prefs: Prefs
    private lateinit var gate: GateStore
    private val hoiLaiPin = HoiLaiPin(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityParentBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = Prefs.get(this)
        gate = GateStore(this)
        chuaThanhHeThong()

        binding.btnDone.setOnClickListener { traMay() }
        binding.swUnlock.setOnCheckedChangeListener { nut, bat ->
            // Chi lam gi khi chinh nguoi dung gat. render() cung dat lai trang thai
            // cong tac, va neu khong loc thi no tu kich hoat lai chinh no.
            if (!nut.isPressed) return@setOnCheckedChangeListener
            if (bat) ParentMode.enable(this) else ParentMode.disable(this)
            // Bao Telegram ngay tai day chu khong o cho nhap PIN: day moi la luc may
            // that su thoi chan. Nhap PIN dung ma khong gat cong tac thi may van khoa.
            Notifier.moToanBo(this, bat)
            ApprovalService.ensureRunning(this)
            render()
        }
        // Mo phan lop 9 (Ba Huy chot 30/11/2026), xem kho/Lop. Loc isPressed nhu cong tac tren:
        // render() dat lai trang thai cong tac thi khong duoc tu kich hoat lai.
        binding.swLop9.setOnCheckedChangeListener { nut, bat ->
            if (!nut.isPressed) return@setOnCheckedChangeListener
            Lop.datMoLop9(this, bat, " trên tablet")
            DongBo.dayCaiDat(this)
            render()
        }
        binding.btnLock.setOnClickListener { dungGioChoi() }
        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SetupActivity::class.java))
        }
        binding.btnAllowUninstall.setOnClickListener { choGoApp() }
        binding.btnNoiDienThoai.setOnClickListener { noiDienThoai() }
        binding.btnMoChan.setOnClickListener { doiManChan() }
        binding.cardThongKe.setOnClickListener {
            startActivity(Intent(this, ThongKeActivity::class.java))
        }
    }

    /**
     * Hien hai dong ma de go sang app Bang dieu khien tren dien thoai Ba Huy.
     *
     * Ma nha la ten cai cho tren Firestore, khong doi bao gio. Ma sau so thi het han
     * sau muoi phut - nho the, mot tam anh chup man hinh nay tu tuan truoc khong con
     * dung duoc de noi mot may la vao nha.
     *
     * Man hinh nay nam sau PIN nen chi Ba Huy mo duoc; du vay van de o day chu khong
     * tu dong ghep khi thay may moi: cai gi cho them mot nguoi quyen dieu khien
     * tablet thi phai co mot lan bam tay.
     */
    private fun noiDienThoai() {
        if (!DongBo.san(this)) {
            toast("Bản app này chưa nối Firebase")
            return
        }
        toast("Đang lấy mã…")
        DongBo.maGhepMoi(this) { maNha, maGhep, loi ->
            if (maNha.isEmpty()) {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Chưa lấy được mã")
                    .setMessage(loi)
                    .setPositiveButton("Xong", null)
                    .show()
                return@maGhepMoi
            }
            val hop = MaterialAlertDialogBuilder(this)
                .setTitle("Nối điện thoại ba Huy")
                .setMessage(
                    "Mở app Bảng điều khiển trên điện thoại, gõ hai dòng này:\n\n" +
                        "Mã nhà:\n$maNha\n\n" +
                        "Mã ghép:\n$maGhep\n\n" +
                        "Mã ghép sống 10 phút. Hết thì bấm lại là ra mã mới."
                )
                .setPositiveButton("Xong", null)
                .apply {
                    if (prefs.isConfigured) setNeutralButton("Gửi sang Telegram ba Huy", null)
                }
                .show()
            // Gui xong van de hop mo: Ba Huy co the dang nhin ma tren man de go.
            hop.getButton(DialogInterface.BUTTON_NEUTRAL)?.let { nut ->
                nut.setOnClickListener {
                    nut.isEnabled = false
                    guiMaGhep(maNha, maGhep) { loi ->
                        if (loi == null) {
                            nut.text = "Đã gửi"
                            toast("Đã gửi hai mã sang Telegram ba Huy.")
                        } else {
                            nut.isEnabled = true
                            toast("Không gửi được: $loi")
                        }
                    }
                }
            }
        }
    }

    /**
     * Gui ma nha va ma ghep sang Telegram cua Ba Huy qua bot, de ben dien thoai cham vao
     * ma la chep, khong phai go tay hai muoi ky tu.
     *
     * KHONG CHEP VAO BO NHO TAM CUA TABLET. Bo nho do Le Hoa dung chung sau khi Ba Huy
     * tra may, ma ai co du hai ma trong muoi phut la ghep duoc mot may vao nha, khoa mo
     * duoc tablet. Tin bot thi chi toi chat cua Ba Huy.
     *
     * Moi ma nam trong mot khung "code" cua Telegram: cham vao la Telegram chep dung ma
     * do. Vi tri khung tinh theo cach ghep chuoi chu khong tim lai ma trong tin, vi ma
     * ghep sau so co the trung mot doan cua ma nha.
     *
     * [xong] nhan null khi gui duoc, hay cau Telegram bao hong.
     */
    private fun guiMaGhep(maNha: String, maGhep: String, xong: (String?) -> Unit) {
        val dau = "Mã nối điện thoại với tablet\n\nMã nhà: "
        val giua = "\nMã ghép: "
        val chu = dau + maNha + giua + maGhep +
            "\n\nChạm vào mã là chép. Mã ghép dùng được 10 phút, một lần."
        fun khungMa(tu: Int, dai: Int) =
            JSONObject().put("type", "code").put("offset", tu).put("length", dai)
        val khung = JSONArray()
            .put(khungMa(dau.length, maNha.length))
            .put(khungMa(dau.length + maNha.length + giua.length, maGhep.length))
        val token = prefs.botToken
        val chatId = prefs.parentChatId
        lifecycleScope.launch {
            val loi = withContext(Dispatchers.IO) {
                runCatching { TelegramClient(token).sendMessage(chatId, chu, entities = khung) }
                    .exceptionOrNull()
            }
            // Loi mang co the kem dia chi goi, ma dia chi do chua token: che di truoc khi hien.
            xong(
                loi?.let {
                    val cau = (it as? TelegramClient.ApiException)?.description
                        ?: it.message ?: "lỗi không rõ"
                    if (token.isEmpty()) cau else cau.replace(token, "…")
                }
            )
        }
    }

    /**
     * Mo hoac chan lai man chan gio di hoc, cho dung buoi dang dien ra.
     *
     * Chi cho dung buoi nay: sang buoi sau man chan lam viec binh thuong tro lai,
     * khong phai nho bat lai. Cong tac bat/tat han nam trong [SetupActivity], vi do
     * la thu dat mot lan; cai o day la viec cua hom nay.
     */
    private fun doiManChan() {
        val now = java.util.Calendar.getInstance()
        val phut = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
            now.get(java.util.Calendar.MINUTE)
        val k = TinhLoiNhac.khoangTrongGioChan(now, phut) ?: return
        val ma = TinhLoiNhac.maKhoa(now)

        if (prefs.buoiDuocMoSom == ma) {
            prefs.buoiDuocMoSom = ""
            toast("Đã chặn lại")
        } else {
            prefs.buoiDuocMoSom = ma
            toast("Đã mở cho hết giờ đi học hôm nay")
        }
        ApprovalService.ensureRunning(this)
        render()
    }

    /** The man chan, chi hien trong khoang dang bi chan. */
    private fun veManChan() {
        val now = java.util.Calendar.getInstance()
        val phut = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
            now.get(java.util.Calendar.MINUTE)
        val k = if (prefs.batManChan) {
            TinhLoiNhac.khoangTrongGioChan(now, phut)
        } else {
            null
        }
        if (k == null) {
            binding.cardManChan.visibility = View.GONE
            return
        }
        binding.cardManChan.visibility = View.VISIBLE

        val daMo = prefs.buoiDuocMoSom == TinhLoiNhac.maKhoa(now)
        binding.txtManChan.text = if (daMo) {
            "Đang mở trong giờ đi học"
        } else {
            "Đang chặn vì tới giờ đi học"
        }
        // Tu 14/11/2026 moi ngay mot khoang khoa Ba Huy dat (KhoaHoc), mo som la mo cho het hom nay.
        binding.txtManChanDetail.text = buildString {
            append("Khoá từ ").append(TinhLoiNhac.gioPhut(k.tu))
            append(" tới ").append(TinhLoiNhac.gioPhut(k.toi)).append(". ")
            append(if (daMo) "Ngày học sau lại chặn bình thường." else "Mở chỉ cho hôm nay.")
        }
        binding.btnMoChan.text = if (daMo) "Chặn lại" else "Mở cho hết hôm nay"
    }

    override fun onResume() {
        super.onResume()
        hoiLaiPin.roiMoi {
            gate.tick()
            render()
        }
    }

    /**
     * Roi khoi trang cau hinh bang duong nao cung phai dong lai nhu nhau.
     *
     * Truoc day chi nut "Xong" moi xoa co da-qua-PIN va dong duong vao Cai dat. Bam
     * nut Back cua he thong thi hai cai do con nguyen: may van cho vao thang trang
     * Cai dat khong hoi PIN, va cua vao Settings con mo them 10 phut nua.
     */
    override fun onDestroy() {
        if (isFinishing) {
            PhienQuanLy.daQuaPin = false
            PhienQuanLy.thoiMoCaiDat()
        }
        super.onDestroy()
    }

    private fun render() {
        // Noi ro day la dong ho cua che do Ba Huy, khong phai gio choi cua Le Hoa.
        // Cau cu "May dang mo het, con 30 phut" de bi doc nham thanh so phut con lai
        // cua dua tre.
        val dangMo = ParentMode.isActive(this)
        binding.swUnlock.isChecked = dangMo
        binding.txtUnlockDetail.text = if (dangMo) {
            // Gach ngang chu khong cham: moTa() tra ve cau bat dau bang chu thuong
            // ("khong dat han..."), sau dau cham thi nhin nhu loi chinh ta.
            "Mọi chặn đang tắt, kể cả Cài đặt — ${ParentMode.moTa(this)}. " +
                "Gạt lại để khoá."
        } else {
            "Gạt để tắt hết chặn khi ba Huy cần dùng máy. " +
                "Vào trang này không tự mở khoá."
        }

        val child = getString(R.string.child_name)
        when {
            gate.state == GateState.PENDING -> {
                val so = gate.soBaiDangCho()
                binding.txtState.text = "$child đang chờ duyệt"
                binding.txtDetail.text = if (so > 1) {
                    "$so bài đã gửi sang Telegram, duyệt từng bài một"
                } else {
                    "Ảnh bài tập đã gửi sang cho ba Huy"
                }
            }
            gate.state == GateState.GRANTED -> {
                binding.txtState.text = "Đã duyệt ${gate.grantedMinutes} phút"
                binding.txtDetail.text = "$child chưa bấm chơi nên chưa tính giờ"
            }
            gate.isOpen() -> {
                binding.txtState.text = "$child đang chơi"
                binding.txtDetail.text = "Còn ${gate.remainingMs() / 60_000 + 1} phút"
            }
            else -> {
                binding.txtState.text = "Máy đang khoá với $child"
                // Khong con tran chung moi ngay (29/9/2026): noi da duyet bao nhieu va quy.
                val quy = vn.huytl.homeworkgate.data.QuyGio.so(this)
                binding.txtDetail.text = "Hôm nay đã duyệt ${gate.phutDaDuyetHomNay()} phút" +
                    if (quy > 0) " · Quỹ giờ chơi $quy phút" else ""
            }
        }

        // Khong co phien nao thi khong co gi de dung: an nut di cho trang con mot
        // nut khoa duy nhat la cai cong tac o tren.
        binding.btnLock.visibility =
            if (gate.state == GateState.LOCKED) View.GONE else View.VISIBLE

        veManChan()
        veThongKe()
        veCanhBao()

        val lop9 = Lop.moLop9(this)
        binding.swLop9.isChecked = lop9
        binding.txtLop9Detail.text = if (lop9) {
            "Đang mở: Luyện tập, nộp bài, đề thi theo lớp 9. Lê Hòa vẫn vào lại được lớp 8. Gạt lại để tắt."
        } else {
            "Đang tắt: máy chỉ có phần lớp 8. Tiến độ lớp 9 vẫn giữ khi tắt."
        }

        binding.txtNote.text = if (Permissions.hasDeviceAdmin(this)) {
            "Đang bật quản trị thiết bị nên không ai gỡ được app, kể cả ba Huy. " +
                "Muốn gỡ thì bấm \"Cho phép gỡ app\" ở trên."
        } else {
            "Quản trị thiết bị đang TẮT — lúc này Lê Hòa cũng gỡ được app. " +
                "Gỡ xong nhớ vào Cài đặt bật lại."
        }
    }

    /**
     * Mot dong ve hom nay con dung may vao viec gi.
     *
     * Chi ba app dau: dong nay de liec, khong phai de doc. Muon day du thi bam vao
     * the, sang [ThongKeActivity] co ca tung khoang gio.
     */
    private fun veThongKe() {
        val cac = NhatKySuDung.theoApp(this, 0)
        if (cac.isEmpty()) {
            binding.txtThongKe.text = "Hôm nay chưa ghi được app nào"
            binding.txtThongKeDetail.text =
                "Máy ghi lại ${getString(R.string.child_name)} mở app nào, " +
                    "từ mấy giờ tới mấy giờ. Bấm để xem cả tuần."
            return
        }
        binding.txtThongKe.text =
            "Hôm nay dùng máy ${NhatKySuDung.moTaDoDai(NhatKySuDung.tongMs(this, 0))}"
        binding.txtThongKeDetail.text = cac.take(3).joinToString(" · ") {
            "${NhatKySuDung.tenApp(this, it.goi)} ${NhatKySuDung.moTaDoDai(it.tongMs)}"
        }
    }

    /**
     * Bang "con thieu gi", giong het ben Cai dat.
     *
     * O day no quan trong hon ca: Ba Huy mo trang nay ra la luc dang cam may trong
     * tay, sua duoc ngay. Truoc day trang nay khong bao gi, chi co mot dong ve
     * quan tri thiet bi o duoi cung.
     */
    private fun veCanhBao() {
        CanhBao.veThe(
            this,
            binding.cardWarning,
            binding.txtWarningTitle,
            binding.boxWarning
        ) { render() }
    }

    /**
     * Bam "Xong": chi dong trang cau hinh, khong doi gi khac.
     *
     * Truoc day cho nay tat luon che do mo may. Dung vao thoi trang nay con la "che
     * do Ba Huy": vao trang la may mo, ra khoi trang la may khoa lai. Gio cong tac
     * "Mo toan bo may" moi la thu quyet dinh, nen ra khoi trang ma tat theo thi Ba
     * Huy vua gat cong tac xong, bam Xong mot cai la may khoa lai ngay - cong tac
     * bat len de lam gi nua.
     *
     * Muon khoa lai thi gat cong tac, hoac bam "Khoa ngay" neu muon cat luon gio
     * choi cua con. Ra khoi day van phai nhap PIN lai lan sau.
     */
    private fun traMay() = HoiLaiPin.veManCon(this)

    /**
     * Cat phien choi cua Le Hoa ngay, mat so phut con lai.
     *
     * Chi lam mot viec nay thoi. Truoc day no tat luon ca che do mo may, tuc la mot
     * nut lam hai viec khac han nhau - va tren trang nay da co san cong tac "Mo toan
     * bo may" de lam viec kia. Dung o lai trang nay de thay ket qua ngay.
     */
    private fun dungGioChoi() {
        gate.endSession(EndReason.PARENT_REVOKED)
        toast("Đã dừng giờ chơi của ${getString(R.string.child_name)}")
        ApprovalService.ensureRunning(this)
        render()
    }

    /**
     * Tat quan tri thiet bi de Android cho go app.
     *
     * Khong tu bat lai duoc: bat quan tri thiet bi bat buoc phai co man hinh he
     * thong cho nguoi dung bam dong y, code khong tu lam thay duoc. Nen o day chi
     * tat, roi bao mot tin len Telegram de ba khong quen mat.
     */
    private fun choGoApp() {
        if (!Permissions.hasDeviceAdmin(this)) {
            startActivity(Permissions.deviceAdminIntent(this))
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Cho phép gỡ app?")
            .setMessage(
                "Tắt quản trị thiết bị thì gỡ được app, nhưng lúc đó " +
                    "${getString(R.string.child_name)} cũng gỡ được. " +
                    "Máy sẽ nhắn Telegram nhắc ba Huy bật lại."
            )
            .setPositiveButton("Tắt") { _, _ ->
                // Go app thi phai vao duoc Cai dat > Ung dung, ma cho do guard chan.
                PhienQuanLy.choMoCaiDat(10)
                val dpm = getSystemService(DevicePolicyManager::class.java)
                dpm.removeActiveAdmin(Permissions.adminComponent(this))
                Notifier.send(
                    this,
                    "Đã tắt quản trị thiết bị theo yêu cầu. Giờ gỡ app được. " +
                        "Gỡ xong nhớ bật lại, không thì máy hở."
                )
                toast("Đã tắt. Vào Cài đặt > Ứng dụng để gỡ.")
                render()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /**
     * Tu Android 15 app ve tran ca man hinh, thuoc tinh statusBarColor trong
     * theme khong con tac dung. Khong chua cho thi dong "Cau hinh" chui len duoi dong ho
     * va pin cua thanh trang thai.
     */
    private fun chuaThanhHeThong() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val thanh = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(top = thanh.top, bottom = thanh.bottom)
            insets
        }
    }

    private fun toast(text: String) =
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}
