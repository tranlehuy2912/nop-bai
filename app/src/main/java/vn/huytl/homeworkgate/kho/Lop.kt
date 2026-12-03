package vn.huytl.homeworkgate.kho

import android.content.Context
import vn.huytl.homeworkgate.data.DayLog
import vn.huytl.homeworkgate.data.Prefs

/**
 * Lop 8 hay lop 9: moi quyen sach, phan hoc, bo the, bo tu, de thi thuoc mot lop, va cong tac
 * "Mở phần lớp 9" quyet lop dang hoc.
 *
 * VI SAO CO (Ba Huy chot 30/11/2026). Le Hoa hoc lop 8 nam 2026-2027; lop 9 can soan du nhu lop 8
 * (SGK, SBT, de kiem tra, the, tu vung, them de thi vao lop 10 TP.HCM), va cac tac tu soan dan
 * trong vai tuan. Du lieu lop 9 nam san trong app nhung chi hien khi Ba Huy bat cong tac, khoang
 * thang 5/2027, khong tu mo theo ngay. Xem ghep-nhap/lop9/KE_HOACH_LOP9.md (ngoai git).
 *
 * LOP 8 LA MAC DINH. Cac khai bao cu ([NganHang.Sach], [PhanHoc.Phan], [BoThe.Bo], [BoTuVung.Bo],
 * [DeThi.De]) khong ghi lop la lop 8, va moi ham doc theo mon nhan them tham so lop mac dinh 8: du
 * lieu, test va cho goi cu chay y nhu truoc. Cho nao can lop 9 thi truyen [dangHoc] (nop bai chup,
 * de tuan, de on kiem tra, de thi tu mo) hay lop dang xem o trang Luyen tap.
 *
 * TAT LA KHONG LO GI CUA LOP 9. Cong tac tat thi khong mot cau, mot de, mot dong nao cua lop 9 hien
 * ra: On tap, cau can sua, de dang mo, danh sach de gui Bang dieu khien deu loc theo [cacLopMo]. Tien
 * do lop 9 (so cai, bai da hoc, de da lam) van giu nguyen, bat lai la thay lai.
 *
 * LOP CUA MOT CAU tinh tu nguon ([cuaNguon]): ma nguon nam o dau id cau ("toan9t1:1.2") va dau id
 * dong so cai. Cau khong thuoc quyen nao (bai chup "Bài khác") la lop 8.
 */
object Lop {

    const val LOP_8 = 8
    const val LOP_9 = 9

    /** Cong tac "Mở phần lớp 9" dang bat. */
    fun moLop9(context: Context): Boolean = Prefs.get(context).moLop9

    /** Lop dang hoc: 9 khi cong tac bat, 8 khi tat. */
    fun dangHoc(context: Context): Int = if (moLop9(context)) LOP_9 else LOP_8

    /** Cac lop duoc hien: lop 8 luon, lop 9 khi cong tac bat. Doc mot lan roi loc ca danh sach. */
    fun cacLopMo(context: Context): Set<Int> = if (moLop9(context)) setOf(LOP_8, LOP_9) else setOf(LOP_8)

    /** Lop cua quyen sach, bo de, bo the hay bo tu mang ma [nguon]. Khong thuoc dau ca thi lop 8. */
    fun cuaNguon(nguon: String): Int =
        NganHang.sachTheoNguon(nguon)?.lop
            ?: BoThe.theoMa(nguon)?.lop
            ?: BoTuVung.theoMa(nguon)?.lop
            ?: LOP_8

    /** Lop cua mot cau (hay dong so cai) theo id "nguon:ma". */
    fun cuaCauId(id: String): Int = cuaNguon(id.substringBefore(':'))

    /**
     * Chu lop sau ten mon: " 9" o lop 9, " 8" o lop 8 khi da mo lop 9, rong khi chua mo (giu nguyen
     * chu cu cua hop chon bai, nhat ky). Vi du "Toán 9: lớp đã học những bài nào?".
     */
    fun nhan(context: Context, lop: Int): String =
        if (lop == LOP_8 && !moLop9(context)) "" else " $lop"

    /**
     * Bat tat phan lop 9 va ghi mot dong nhat ky ("Ba Huy mở phần lớp 9."). [noi] them vao cuoi dong
     * cho biet bam o dau, vi du " trên tablet". Tra ve false khi khong doi gi (da dung nhu vay):
     * khong ghi nhat ky lan hai.
     */
    fun datMoLop9(context: Context, bat: Boolean, noi: String = ""): Boolean {
        val prefs = Prefs.get(context)
        if (prefs.moLop9 == bat) return false
        prefs.moLop9 = bat
        DayLog.add(context, "Ba Huy ${if (bat) "mở" else "tắt"} phần lớp 9$noi.")
        return true
    }

    /** Cau tra loi cho lenh CAIDAT va man phu huynh. */
    fun cauTinhTrang(bat: Boolean): String =
        if (bat) "Đã mở phần lớp 9: Luyện tập, nộp bài, đề thi theo lớp 9, vẫn vào lại được lớp 8."
        else "Đã tắt phần lớp 9: mọi thứ về như lớp 8, tiến độ lớp 9 vẫn giữ."

    // ------------------------------------------------------------ file trong assets

    /**
     * Ten cac file du lieu dang co trong assets, doc mot lan moi tien trinh. Sach lop 9 khai san
     * trong [NganHang.SACH] tu 30/11/2026, nhung file JSON thi cac tac tu soan dan: quyen nao chua
     * co file thi app coi nhu khong co, khong loi, khong hien dong nao.
     */
    @Volatile
    private var cacFile: Set<String>? = null

    /**
     * File gia cho test: test lap cau lop 9 vao kho roi khai file o day de cac man coi nhu quyen da
     * co. null la chi xet file that. Ung dung khong bao gio ghi vao day.
     */
    @Volatile
    internal var fileChoTest: Set<String>? = null

    /** File [duongDan] (tinh tu goc assets, "nganhang/toan9t1.json") co trong app khong. */
    fun coFile(context: Context, duongDan: String): Boolean {
        if (fileChoTest?.contains(duongDan) == true) return true
        val cac = cacFile ?: synchronized(this) {
            cacFile ?: docTenFile(context).also { cacFile = it }
        }
        return duongDan in cac
    }

    private fun docTenFile(context: Context): Set<String> =
        THU_MUC.flatMap { tm ->
            runCatching { context.assets.list(tm).orEmpty().map { "$tm/$it" } }.getOrDefault(emptyList())
        }.toSet()

    private val THU_MUC = listOf("nganhang", "hocthuoc", "tuvung")
}
