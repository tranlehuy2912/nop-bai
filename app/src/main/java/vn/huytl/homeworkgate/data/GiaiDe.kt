package vn.huytl.homeworkgate.data

import android.content.Context
import android.util.Log
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import vn.huytl.homeworkgate.R
import vn.huytl.homeworkgate.kho.CauHoi
import vn.huytl.homeworkgate.kho.DeGiai
import vn.huytl.homeworkgate.kho.DeThi
import vn.huytl.homeworkgate.kho.Ghep
import vn.huytl.homeworkgate.kho.KhoBai
import vn.huytl.homeworkgate.kho.Lop
import vn.huytl.homeworkgate.kho.NganHang
import vn.huytl.homeworkgate.kho.PhanHoc
import vn.huytl.homeworkgate.kho.TraLoi

/**
 * Giai de: may lay cau sach bai tap ra thanh mot de, Le Hoa lam mot mach co dong ho.
 *
 * VI SAO CO. Le Hoa khong co sach bai tap giay, nen co giao khong giao cau SBT nao ma
 * hon mot nghin ba tram cau SBT nap ngay 26/9/2026 nam im. Ngay 27/9/2026 Ba Huy chon
 * dung chung de lam hai viec: bai on (lam them, luyen cho hay vap - xem
 * [LamTrenMay.cauLamThem], [LamTrenMay.cauLuyen]) va de kiem tra o day. Ten "Giải đề"
 * la Ba Huy dat, de khong lan voi dong "Kiểm tra bài" cua the hoc thuoc tren man chinh.
 *
 * BON LOAI DE:
 *  - [LOAI_TUAN]: sang thu Bay, moi mon co SBT mot de, on cac bai lop vua hoc. Lop hoc
 *    xong mot chuong Toan thi de tuan do la muc "Ôn tập chương" cua SBT, von da la mot
 *    de kiem tra chuong. De de do toi thu Bay sau.
 *  - [LOAI_KIEM_TRA]: vo dan do hay tin cua co bao sap kiem tra Toan, KHTN thi mo mot de
 *    on dung may bai do, toi het ngay kiem tra. Doc lich bang [LichKiemTra].
 *  - [LOAI_DE_THI] (tu 30/9/2026): mot de thi in san nguyen ven ([DeThi]), giu thu tu va
 *    ten cac phan nhu to de. Tu mo khi lop hoc toi pham vi cua de, moi mon mot de (tu
 *    1/10/2026 co ca de Toan, KHTN, pham vi tinh theo tung phan), con mo them duoc bang tay
 *    o trang Luyen tap, va Ba Huy mo tu Bang dieu khien. Xem [taoDeThi], [moDeThi].
 *  - [LOAI_SGK] (tu 2/10/2026): bai tap SGK con tu chon o dong "Làm bài tập trong SGK" cua
 *    trang Luyen tap (chon bai, chon cau), lam va nop nhu mot de nhung khong co dong ho, khong
 *    co tin Telegram (Ba Huy chi doc nhat ky). Thay cho lam vo roi chup: Ba Huy chot bai SGK
 *    Toan, KHTN, Tieng Anh lam tren may. Cau phai viet (khong co ban phim ghep) nam trong de
 *    cho chup sau khi nop, xem [taoBaiSgk], [cauPhaiVietChuaGui].
 * Hai loai dau va de thi tu mo thi khong ai phai bam ra.
 *
 * CACH LAM (tu 29/9/2026). Ca de lam tren may bang ban phim ghep, khong chup phan tu luan
 * nua (Le Hoa bo qua moi bai bat viet). Con bam Bat dau thi dong ho chay; moi cau mot khung
 * ghep co sao rieng, bam Kiem tra sai thi mat sao ngay trong de - cung luat sao voi bai lam
 * them, xem [LuatGhep]. Bam Nop bai thi moi cau ghi so, cong phut. Het gio van nop duoc,
 * tin cho Ba Huy ghi lam bao lau (Ba Huy chon ngay 27/9/2026). Thoat ra vao lai thi sao
 * tung cau giu nguyen ([luotCua]): khong co cach nao thoat ra de lay lai sao. Con dong ho thi
 * dung luc thoat ra, vao lai chay tiep (Ba Huy chon ngay 1/10/2026): "lam bao lau" la luc con
 * ngoi o man de, xem [DongHoDe].
 *
 * GIO CHOI tinh y het bai lam them: moi sao mot phut, chung tran
 * [LuatCongGio.TRAN_TREN_MAY], phan vuot tran vao Quỹ giờ chơi. Diem cua de khong doi ra
 * phut nao them.
 *
 * DIEM la tong sao con dat duoc luc nop tren tong sao toi da cua de (Ba Huy chot 29/9/2026).
 * Cau chua xong luc nop tinh 0 sao, va 24 gio sau mo lam lai nhu moi cau khac.
 *
 * CAU NAO DUOC VAO DE. Chi cau lam duoc tren may (co "ghep"), chua tung lam, khong nam
 * trong de khac con han, cung mot quyen. Moi de co it nhat mot cau khong phai trac nghiem.
 * De cu (truoc 29/9/2026, [DeGiai.trenMay] = false) van chay theo luat cu cho toi het han.
 *
 * THEO LOP DANG HOC (Ba Huy chot 30/11/2026). De tuan, de on kiem tra va de thi tu mo lay sach, bai
 * da hoc, bo de cua lop dang hoc ([Lop.dangHoc]): mo phan lop 9 thi chi ra de lop 9. Le Hoa van mo
 * tay duoc de thi lop 8 o trang Luyen tap (nut "Lớp 8"). Tat phan lop 9 thi de lop 9 dang mo, da
 * xong, danh sach de thi gui Bang dieu khien deu an ([dangMo], [xongHomNay], [tinhTrangDeThi]),
 * nhung van nam trong kho: bat lai la thay lai.
 */
object GiaiDe {

    const val LOAI_TUAN = "TUAN"
    const val LOAI_KIEM_TRA = "KIEM_TRA"
    const val LOAI_DE_THI = "DE_THI"
    const val LOAI_SGK = "SGK"

    /**
     * De thi mo ra ma con chua bat dau thi giu bay nhieu ngay. Het han ma chua nop thi luot
     * sau [taoDeThi] mo lai chinh de do, nen con so nay chi don nhung dong cu, khong lam mat
     * de nao.
     */
    private const val NGAY_GIU_DE_THI = 30

    /** De tuan mo luc bay nhieu gio sang thu Bay. */
    const val GIO_MO_DE_TUAN = 6

    /** De on truoc kiem tra khong doc ra ngay thi de bay nhieu ngay tinh tu dong chu. */
    private const val NGAY_GIU_KHONG_RO = 3

    /** De da bat dau thi het han van cho nop them bay nhieu gio. */
    private const val GIO_NOP_MUON = 24

    /** Tin cua co trong bay nhieu ngay qua thi con doc lich kiem tra. */
    private const val NGAY_DOC_TIN = 4

    /** Ranh gioi giua hai cau trong tin cua co: xuong dong, hay dau ket cau roi dau cach. */
    private val CAU_TIN = Regex("""\n|(?<=[.!?;])\s+""")

    /** Co de: bay nhieu cau trac nghiem, bay nhieu bai tu luan, toi da bay nhieu y tu luan. */
    private const val SO_TN_KHTN = 8
    private const val SO_BAI_TL_KHTN = 2
    private const val SO_TN_CHUONG = 4
    private const val SO_BAI_TL_CHUONG = 3
    private const val SO_BAI_TL_TOAN = 4
    private const val TOI_DA_Y_TU_LUAN = 6

    /** De tuan Tieng Anh: bay nhieu cau chon, bay nhieu cau ghep (tu, cau, doan). */
    private const val SO_TN_ANH = 10
    private const val SO_BAI_TL_ANH = 6

    /** Cau it hon chung nay thi khong ra de: ba cau khong phai mot bai kiem tra. */
    private const val TOI_THIEU_CAU = 3

    /** De tuan lay cac bai trong bay nhieu bai gan moc nhat cua moi phan. */
    private const val SO_BAI_GAN_MOC = 3

    /** Moi cau trac nghiem mot phut ruoi, moi y tu luan nam phut; lam tron len boi cua nam. */
    private const val GIAY_MOI_TN = 90
    private const val PHUT_MOI_Y_TU_LUAN = 5

    private const val MOT_NGAY = 24 * 60 * 60_000L
    private const val MOT_NAM = 365 * MOT_NGAY

    // -------------------------------------------------------------- ra de

    /**
     * Mo cac de den luc: de tuan va de on truoc kiem tra. Chay bao nhieu lan cung vay,
     * vi moi nguon ra de mang mot khoa rieng - xem [DeGiai.khoa].
     *
     * Goi tu man chinh moi lan mo, sau khi con luu vo dan do, va khi co tin cua co moi.
     * Chay ngoai luong giao dien: doc ca kho SBT ra mot lan, chung mot phan muoi giay.
     *
     * @return cac de vua mo lan nay.
     */
    fun taoNeuCan(context: Context, bayGio: Long = System.currentTimeMillis()): List<DeGiai> {
        val moi = mutableListOf<DeGiai>()
        val lop = Lop.dangHoc(context)
        runCatching {
            MON.forEach { mon -> taoDeTuan(context, mon, bayGio, lop)?.let { moi += it } }
            moi += taoDeKiemTra(context, bayGio, lop)
        }.onFailure { Log.w(TAG, "ra de hong: ${it.message}") }
        // Rieng mot runCatching: de thi hong (file de loi) khong duoc keo de tuan theo.
        runCatching { moi += taoDeThi(context, bayGio) }
            .onFailure { Log.w(TAG, "mo de thi hong: ${it.message}") }
        moi.forEach { de ->
            val ten = if (de.loai == LOAI_DE_THI) "${tenDe(de)} (${de.ten})" else tenDe(de)
            DayLog.add(context, "Máy ra đề $ten: ${de.cauIds.size} câu, khoảng ${de.phutGoiY} phút")
        }
        return moi
    }

    /** Ba mon co sach bai tap lam tren may. */
    val MON = listOf(LichKiemTra.TOAN, LichKiemTra.KHTN, PhanHoc.TIENG_ANH)

    /**
     * Ten mon cho dong chu ngan: "Toán", "KHTN", "Tiếng Anh", "Sử - Địa". Ten day du "Lịch sử - Địa
     * lý" khong vua nut mon o trang Luyen tap khi tablet dung doc (nam nut chia nhau 900dp).
     */
    fun tenMon(mon: String): String = when (mon) {
        LichKiemTra.KHTN -> "KHTN"
        PhanHoc.LSDL -> "Sử - Địa"
        else -> mon
    }

    /** Moc thu Bay cua tuan chua [bayGio]: thu Bay gan nhat da qua [GIO_MO_DE_TUAN] gio. */
    fun mocTuan(bayGio: Long): LocalDateTime {
        val luc = LocalDateTime.ofInstant(Instant.ofEpochMilli(bayGio), ZoneId.systemDefault())
        var thuBay = luc.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
            .atTime(GIO_MO_DE_TUAN, 0)
        if (thuBay.isAfter(luc)) thuBay = thuBay.minusWeeks(1)
        return thuBay
    }

    private fun taoDeTuan(context: Context, mon: String, bayGio: Long, lop: Int = Lop.LOP_8): DeGiai? {
        val moc = mocTuan(bayGio)
        // Lop 9 them duoi lop vao khoa (30/11/2026): tuan Ba Huy mo phan lop 9 sau khi de tuan lop
        // 8 da ra thi van ra them de lop 9. Lop 8 giu khoa cu.
        val khoa = "tuan:${moc.toLocalDate()}:$mon" + if (lop == Lop.LOP_8) "" else ":$lop"
        val kho = KhoBai.get(context)
        if (kho.cacDeTu(moc.epochMs() - MOT_NGAY).any { it.khoa == khoa }) return null
        if (PhanHoc.baiDaHoc(context, mon, lop).isNullOrEmpty()) return null

        val chon = chonCauTuan(context, mon, bayGio, lop) ?: return null
        val de = dung(
            mon = mon, loai = LOAI_TUAN, khoa = khoa, chon = chon, bayGio = bayGio,
            hetHan = moc.plusWeeks(1).epochMs()
        )
        return de.takeIf { kho.themDe(it) }
    }

    private fun taoDeKiemTra(context: Context, bayGio: Long, lop: Int = Lop.LOP_8): List<DeGiai> {
        val nguon = buildList {
            // Moi trang vo con dong de nhac, khong chi trang luu sau cung (30/9/2026): vo thu
            // Hai bao "thứ năm kiểm tra", thu Ba con chup vo moi, ma lan kiem tra van o do.
            NhacBai.docTrang(context).forEach { tr ->
                tr.cacDong.filterNot { it.laBaiTap }.forEach { add(it.chu to tr.ngay) }
            }
            KhoTinCuaCo(context).danhSach()
                .filter { bayGio - it.luc < NGAY_DOC_TIN * MOT_NGAY }
                .forEach { tin ->
                    // Tin nhom lop hay gom nhieu viec trong mot doan ("Mai kiểm tra Toán.
                    // Thứ năm nộp bài KHTN."): doc tung cau, khong thi mon cua cau nay
                    // dinh vao lan kiem tra cua cau kia.
                    tin.noiDung.split(CAU_TIN).forEach { dong -> add(dong to ngayCua(tin.luc)) }
                }
        }
        val kho = KhoBai.get(context)
        val cacDe = kho.cacDeTu(bayGio - 30 * MOT_NGAY)
        val daCo = cacDe.map { it.khoa }.toSet()
        // Mot buoi kiem tra ma vo dan do va tin cua co cung bao thi chi mot de on.
        val buoiDaCo = cacDe.filter { it.loai == LOAI_KIEM_TRA && it.ngayKiemTra.isNotBlank() }
            .map { it.mon to it.ngayKiemTra }.toMutableSet()
        return nguon.flatMap { (dong, ngay) -> LichKiemTra.doc(dong, ngay).map { it to ngay } }
            .mapNotNull { (kt, ngay) ->
                val khoa = "kt:$ngay:${kt.mon}:${kt.chu.hashCode()}"
                if (khoa in daCo) return@mapNotNull null
                val buoi = kt.ngay?.let { kt.mon to it.toString() }
                if (buoi != null && buoi in buoiDaCo) return@mapNotNull null
                val ngayHet = kt.ngay ?: ngay.plusDays(NGAY_GIU_KHONG_RO.toLong())
                val hetHan = ngayHet.plusDays(1).atStartOfDay().epochMs()
                if (hetHan <= bayGio) return@mapNotNull null
                val chon = chonCauKiemTra(context, kt, bayGio, lop) ?: return@mapNotNull null
                dung(
                    mon = kt.mon, loai = LOAI_KIEM_TRA, khoa = khoa, chon = chon, bayGio = bayGio,
                    hetHan = hetHan, ghiChu = kt.chu, ngayKiemTra = kt.ngay?.toString().orEmpty()
                ).takeIf { kho.themDe(it) }?.also { if (buoi != null) buoiDaCo += buoi }
            }
    }

    // -------------------------------------------------------------- de thi in san

    /**
     * Tu mo de thi khi lop da hoc du pham vi cua de. Ba Huy chot ngay 30/9/2026: lop hoc toi
     * dau thi coi nhu sap kiem tra moi de toi do. Tu 2/10/2026 con danh dau tung bai da hoc
     * ([PhanHoc.baiDaHoc]), nen de chi mo khi MOI bai ma de hoi toi deu da danh dau: de Toan,
     * KHTN la cac bai SGK cac cau lam tren may cham toi ([DeThi.De.cacBai]), de Anh la Unit 1
     * toi Unit cuoi cua de. Xem [thieuPhamVi]. Truoc ngay do (1/10 - 2/10/2026) de mo khi moc
     * "hoc toi" cua tung phan vuot bai cao nhat de cham toi; con danh dau cach quang (Bai 1-5
     * va Bai 10) thi luat cu coi ca Bai 6-9 la da hoc. Phan de khong co cau nao thi khong xet:
     * de giua ki 1 KHTN chi co cau Hoa, nen khong doi con danh dau bai Li, Sinh.
     *
     * MOI MON MOT DE. Ba de giua ki 1 Tieng Anh cung toi Unit 3; mo ca ba mot luc la con thay
     * ba dong 45 phut mot luc. Mon nao dang co de thi mo (chua nop) thi mon do khong mo them,
     * va de tiep theo cua mon mo tu hom sau ngay con nop de truoc cua chinh mon do. Truoc
     * 1/10/2026 chi co de Anh nen luat la "moi luc mot de"; Ba Huy chon tach theo mon de tuan
     * thi con on duoc ca ba mon. Gio choi khong tang theo so de: Giai de chung tran
     * [LuatCongGio.TRAN_TREN_MAY] voi bai lam tren may, phan vuot vao quy. Trong mot mon, uu
     * tien de pham vi rong nhat trong so da toi ([DeThi.De.doRong]) - de cua lan kiem tra sap
     * toi - roi theo thu tu trong file.
     *
     * De da nop mot lan thi khong tu mo lai. Con muon lam lai thi bam o trang Luyen tap
     * ([moDeThi]); de het han ma chua nop thi luot nay mo lai. De Ba Huy da dong ([dongDeThi])
     * cung khong tu mo lai, cho toi khi co nguoi mo tay.
     *
     * Phan co cau trong de ma con chua chon moc thi de chua mo: trang Luyen tap to do dong chon
     * moc roi. Phan de khong co cau thi khong xet, nhu noi o tren.
     *
     * @return cac de vua mo, moi mon toi da mot de. Rong khi khong co gi de mo.
     */
    fun taoDeThi(context: Context, bayGio: Long = System.currentTimeMillis()): List<DeGiai> {
        // Chi de cua lop dang hoc tu mo (Ba Huy chot 30/11/2026). "Moi mon mot de" tinh trong lop do:
        // de lop 8 Le Hoa mo tay dang do khong chan de lop 9 cung mon.
        val lop = Lop.dangHoc(context)
        val tatCa = DeThi.tatCa(context).filter { it.lop == lop }
        if (tatCa.isEmpty()) return emptyList()
        val cuaLop = { de: DeGiai -> Lop.cuaNguon(de.nguon) == lop }
        val monDangMo = dangMo(context, bayGio).filter { it.loai == LOAI_DE_THI && cuaLop(it) }.map { it.mon }.toSet()
        val daNop = cacDeThiDaNop(context, bayGio).filter(cuaLop)
        val moc = docMoc(context)
        // De Ba Huy da dong ([dongDeThi], 8/12/2026) thi khong tu mo lai, mo tay thi duoc.
        val daDong = cacDeDaDong(context)
        return tatCa.map { it.mon }.distinct().mapNotNull { mon ->
            if (mon in monDangMo) return@mapNotNull null
            val nopMon = daNop.filter { it.mon == mon }
            val nopCuoi = nopMon.maxOfOrNull { it.nopLuc }
            if (nopCuoi != null && ngayCua(nopCuoi) == ngayCua(bayGio)) return@mapNotNull null
            val maDaNop = nopMon.mapNotNull { maDeThi(it) }.toSet()
            val chon = tatCa
                .filter { it.mon == mon && it.ma !in maDaNop && it.ma !in daDong && thieuPhamVi(it, moc).isEmpty() }
                // sortedByDescending giu thu tu cu giua hai de cung pham vi: thu tu trong file.
                .sortedByDescending { it.doRong }
                .firstOrNull() ?: return@mapNotNull null
            taoTuDeThi(context, chon, bayGio)
        }
    }

    /**
     * Cac bai lop da hoc luc nay, moi mon mot tap ([PhanHoc.baiDaHoc]: Tieng Anh la so Unit,
     * null la mon chua chon). Doc mot lan cho ca danh sach de, roi dung [thieuPhamVi] ban
     * khong can Context, de test dung tap gia duoc. [daHoc] la lop 8, [daHoc9] la lop 9
     * (30/11/2026): de xet bai da hoc cua lop cua de.
     */
    class MocHoc(val daHoc: Map<String, Set<Int>?>, val daHoc9: Map<String, Set<Int>?> = emptyMap()) {
        fun cua(mon: String, lop: Int = Lop.LOP_8): Set<Int>? = if (lop == Lop.LOP_9) daHoc9[mon] else daHoc[mon]
    }

    /** Ngu van co de tu lop 9 (de vao lop 10), nen doc ca bai da hoc Ngu van. */
    private val MON_DE_THI = MON + PhanHoc.NGU_VAN

    fun docMoc(context: Context): MocHoc = MocHoc(
        MON_DE_THI.associateWith { PhanHoc.baiDaHoc(context, it) },
        MON_DE_THI.associateWith { PhanHoc.baiDaHoc(context, it, Lop.LOP_9) }
    )

    /**
     * Phan pham vi cua de ma lop chua danh dau la da hoc.
     *
     * @param cacSo bai (de Anh: Unit) de hoi toi ma chua danh dau, theo thu tu.
     * @param laUnit de Tieng Anh.
     * @param chuaChon mon chua chon bai da hoc lan nao; luc do [cacSo] la ca pham vi cua de.
     */
    data class Thieu(val cacSo: List<Int>, val laUnit: Boolean, val chuaChon: Boolean = false)

    /**
     * Cac bai (de Anh: Unit) cua pham vi de, tang dan: de Anh la Unit 1 toi Unit cuoi cua de
     * ([DeThi.De.denUnit]), de Toan, KHTN la cac bai SGK ma cau cham toi ([DeThi.De.cacBai]).
     */
    fun phamViSo(de: DeThi.De): List<Int> =
        if (de.laTiengAnh) (1..de.denUnit).toList() else de.cacBai.sorted()

    /**
     * Phan pham vi lop chua danh dau. Rong la de da du pham vi, mo duoc. Danh sach co nhieu nhat
     * mot phan tu: tu 2/10/2026 bai da hoc tinh theo mon chu khong theo tung phan, nhung kieu
     * danh sach giu cho cac cho dang hoi [List.isEmpty].
     */
    fun thieuPhamVi(de: DeThi.De, moc: MocHoc): List<Thieu> {
        val daHoc = moc.cua(de.mon, de.lop)
        val can = phamViSo(de)
        val thieu = if (daHoc == null) can else can.filter { it !in daHoc }
        if (thieu.isEmpty()) return emptyList()
        return listOf(Thieu(thieu, de.laTiengAnh, chuaChon = daHoc == null))
    }

    fun thieuPhamVi(context: Context, de: DeThi.De): List<Thieu> = thieuPhamVi(de, docMoc(context))

    /**
     * "thiếu Bài 4, 11–12", "thiếu Unit 2–3", hay "chưa chọn bài đã học". Cho dong de khoa o
     * trang Luyen tap va hang de thi o Bang dieu khien: dien thoai ghep thanh "chưa tới phạm
     * vi: thiếu Bài 4, 11–12", nen chu nay viet thuong.
     */
    fun moTaThieu(cac: List<Thieu>): String = cac.joinToString("; ") { t ->
        if (t.chuaChon) "chưa chọn bài đã học"
        else "thiếu ${if (t.laUnit) "Unit" else "Bài"} ${PhanHoc.gon(t.cacSo)}"
    }

    /**
     * "Bài 1–4, 6, 10–12" (Toan, KHTN: moi bai cau trong de cham toi), "Unit 1–3" (Tieng Anh).
     * Dien thoai ghep thanh "Mở khi lớp học Bài 1–4, 6, 10–12". Truoc 2/10/2026 chu nay la
     * bai cao nhat cua tung phan ("Đại số tới Bài 6, Hình học tới Bài 12").
     */
    fun moTaPhamVi(de: DeThi.De): String =
        (if (de.laTiengAnh) "Unit " else "Bài ") + PhanHoc.gon(phamViSo(de))

    /**
     * Cau noi khi mot de chua du pham vi: "Đề giữa kì 1 số 7 mở khi đã học Bài 1–4, 6, 10–12.
     * Còn thiếu Bài 3, 10–12." Cho hop o trang Luyen tap va loi cua [moDeThi].
     */
    fun cauDeKhoa(de: DeThi.De, thieu: List<Thieu>): String {
        val phamVi = "${de.ten} mở khi đã học ${moTaPhamVi(de)}."
        val t = thieu.firstOrNull() ?: return phamVi
        return if (t.chuaChon) "$phamVi Môn này chưa chọn bài đã học."
        else "$phamVi Còn ${moTaThieu(thieu)}."
    }

    /** Bon ky cua de thi thu theo thu tu hien o trang Luyen tap: ma ky, ten ky. */
    val CAC_KY = listOf("GK1" to "giữa kỳ I", "CK1" to "cuối kỳ I", "GK2" to "giữa kỳ II", "CK2" to "cuối kỳ II")

    /** Ky de thi vao lop 10 TP.HCM (Ba Huy chot 30/11/2026), sau bon ky trong khu mon lop 9. */
    val KY_VAO_10 = DeThi.KY_VAO_10 to "vào lớp 10"

    /** Mon co de thi vao lop 10 TP.HCM: Toan, Ngu van, Tieng Anh. */
    private val MON_VAO_10 = setOf(LichKiemTra.TOAN, PhanHoc.NGU_VAN, PhanHoc.TIENG_ANH)

    /**
     * Cac ky cua khu mon [mon] o lop [lop] tren trang Luyen tap. Lop 8 bon ky nhu truoc. Lop 9 them
     * ky vao lop 10 cho Toan, Ngu van, Tieng Anh; Ngu van lop 9 chi co ky do (khong co de giua ki,
     * cuoi ki Ngu van).
     */
    fun cacKy(mon: String, lop: Int): List<Pair<String, String>> = when {
        lop != Lop.LOP_9 -> CAC_KY
        mon == PhanHoc.NGU_VAN -> listOf(KY_VAO_10)
        mon in MON_VAO_10 -> CAC_KY + KY_VAO_10
        else -> CAC_KY
    }

    /**
     * Ky cua mot de thi theo ma de: "TGK1-2" ra "GK1", "CK1-7" ra "CK1", "TV10-1" ra "V10". Khong
     * doc ra thi "". Cach doc nam o [DeThi.kyCuaMa] (30/11/2026), de [DeThi.phutMacDinh] dung chung.
     */
    fun kyCua(de: DeThi.De): String = DeThi.kyCuaMa(de.ma)

    /** So cua de trong ky, theo duoi ma de: "KGK1-5" ra "5". */
    fun soDe(de: DeThi.De): String = de.ma.substringAfterLast('-')

    /** Ket qua mo mot de thi bang tay: de da mo, hay cau noi vi sao khong mo. */
    data class MoDeThi(val de: DeGiai?, val loi: String?)

    /**
     * Mo mot de thi bang tay: Le Hoa bam o trang Luyen tap, hay Ba Huy bam o Bang dieu khien
     * (lenh [vn.huytl.homeworkgate.dongbo.Lenh.MO_DE_THI]).
     *
     * De dang mo thi tra lai chinh de do, khong mo de thu hai. De da nop thi mo lai duoc tu
     * hom sau: lam lai la luot moi cua tung cau, va sao chi cong phan hon lan tot nhat nhu moi
     * cau lam lai ([LamTrenMay.ghi]). Le Hoa chi mo duoc de da toi pham vi ([thieuPhamVi]); Ba
     * Huy mo duoc moi de, ke ca de chua toi pham vi. Mo tay khong xet "moi mon mot de" cua
     * [taoDeThi]: nguoi bam biet minh dang mo them mot de.
     *
     * @param choBa lenh cua Ba Huy: bo qua pham vi.
     */
    fun moDeThi(
        context: Context,
        ma: String,
        choBa: Boolean,
        bayGio: Long = System.currentTimeMillis()
    ): MoDeThi {
        val dt = DeThi.theoMa(context, ma) ?: return MoDeThi(null, "Máy không có đề $ma.")
        // Tat phan lop 9 thi khong de lop 9 nao mo duoc, ke ca lenh cua Ba Huy (30/11/2026): Bang dieu
        // khien luc do khong thay de lop 9 nao, lenh mang ma lop 9 chi co the la lenh cu.
        if (dt.lop !in Lop.cacLopMo(context)) return MoDeThi(null, "Phần lớp ${dt.lop} chưa mở trên tablet.")
        dangMo(context, bayGio).firstOrNull { maDeThi(it) == ma }?.let { return MoDeThi(it, null) }
        if (!choBa) {
            val thieu = thieuPhamVi(context, dt)
            if (thieu.isNotEmpty()) return MoDeThi(null, cauDeKhoa(dt, thieu))
        }
        val nopCuoi = cacDeThiDaNop(context, bayGio).filter { maDeThi(it) == ma }.maxOfOrNull { it.nopLuc }
        if (nopCuoi != null && ngayCua(nopCuoi) == ngayCua(bayGio)) {
            return MoDeThi(null, "${dt.ten} vừa làm hôm nay, từ mai mới làm lại được.")
        }
        val de = taoTuDeThi(context, dt, bayGio) ?: return MoDeThi(null, "Máy chưa dựng được ${dt.ten}.")
        // Mo tay mot de Ba Huy da dong thi de do lai la de thuong: lan sau tablet tu mo duoc.
        boDaDong(context, ma)
        val ai = if (choBa) "Ba Huy mở" else "${context.getString(R.string.child_name)} tự mở"
        DayLog.add(context, "$ai ${tenDe(de)} (${de.ten}): ${de.cauIds.size} câu, ${de.phutGoiY} phút")
        return MoDeThi(de, null)
    }

    /** Ket qua dong mot de thi: de vua dong, hay cau noi vi sao khong dong. */
    data class DongDeThi(val de: DeGiai?, val loi: String?)

    /**
     * Ba Huy dong mot de thi dang mo ma Le Hoa chua bam Bat dau (lenh
     * [vn.huytl.homeworkgate.dongbo.Lenh.DONG_DE_THI], Ba Huy chot 8/12/2026).
     *
     * VI SAO CO. Truoc ngay do Ba Huy mo duoc bao nhieu de cung duoc ([moDeThi] khong xet "moi
     * mon mot de"), nhung khong dong duoc de nao: mo nham thi de nam o trang Luyen tap toi het
     * [NGAY_GIU_DE_THI] ngay, va trong luc do [taoDeThi] khong tu mo de nao cho mon do.
     *
     * DONG LA GI. Ghi han cua de thanh [bayGio]: de chua bat dau thi [dangMo] bo ngay, cau cua de
     * ra lai Luyen tap ([KhoBai.cauTrongDeConHan] xet han), va dong van nam trong kho nhu moi de
     * het han khac (khong xoa, nhu [GiaiDe] xu moi de cu). Roi ghi ma de vao so de da dong
     * ([cacDeDaDong]) de [taoDeThi] khong mo lai chinh de do; mo tay lai thi [moDeThi] xoa ma khoi
     * so. Khong dong de con da bam Bat dau: Ba Huy chot khong bo phan con dang lam do.
     *
     * Con dang o man de (chua bam Bat dau) luc Ba Huy dong: [batDau] doc lai de tu kho, thay het
     * han thi khong bat dau, man de bao roi dong lai. Khong doc lai thi ban de cu trong man ghi
     * de len, tra lai han cu, va de vua dong song lai ma khong ai biet.
     */
    fun dongDeThi(context: Context, ma: String, bayGio: Long = System.currentTimeMillis()): DongDeThi {
        val dt = DeThi.theoMa(context, ma) ?: return DongDeThi(null, "Máy không có đề $ma.")
        val ten = "${dt.ten} ${tenMon(dt.mon)}"
        val mo = dangMo(context, bayGio).filter { maDeThi(it) == ma }
        if (mo.isEmpty()) return DongDeThi(null, "$ten không đang mở trên tablet, không có gì để đóng.")
        val con = context.getString(R.string.child_name)
        if (mo.any { it.daBatDau }) return DongDeThi(null, "$con đã bắt đầu làm $ten, không đóng được.")
        val kho = KhoBai.get(context)
        mo.forEach { kho.luuDe(it.copy(hetHan = bayGio)) }
        sp(context).edit().putStringSet(K_DA_DONG, cacDeDaDong(context) + ma).commit()
        DayLog.add(context, "Ba Huy đóng ${tenDe(mo.first())} (${dt.ten}), tablet không tự mở lại đề này")
        return DongDeThi(mo.first(), null)
    }

    /**
     * Ma cac de thi Ba Huy da dong ma chua ai mo tay lai ([dongDeThi]). Nam o file prefs rieng
     * [FILE_DE_DONG], khong them cot vao KhoBai: them cot phai tang phien ban CSDL, ma cai lai ban
     * cu len may ao la app chet vi SQLite khong cho ha phien ban. File nay ngoai file prefs chinh
     * nen DongBo khong tu nghe: lenh dong de da day trang thai sau khi lam, con [moDeThi] di cung
     * luc de moi mo nen trang thai cung len theo de do.
     */
    fun cacDeDaDong(context: Context): Set<String> =
        sp(context).getStringSet(K_DA_DONG, null)?.toSet().orEmpty()

    private fun boDaDong(context: Context, ma: String) {
        val cu = cacDeDaDong(context)
        if (ma in cu) sp(context).edit().putStringSet(K_DA_DONG, cu - ma).commit()
    }

    internal const val FILE_DE_DONG = "de_thi_da_dong"
    internal const val K_DA_DONG = "cac_ma"

    private fun sp(context: Context) =
        context.applicationContext.getSharedPreferences(FILE_DE_DONG, Context.MODE_PRIVATE)

    /**
     * Tinh trang cua mot de thi, cho trang Luyen tap va cho Bang dieu khien.
     *
     * @param trangThai [TT_KHOA] chua toi pham vi, [TT_SAN] mo duoc, [TT_MO] dang mo chua bat
     *   dau, [TT_DANG] dang lam, [TT_XONG] da nop va khong dang mo.
     * @param dangMo de dang mo cua de thi nay, neu co.
     * @param lanCuoi lan nop gan nhat, neu co: diem cua de.
     * @param thieu phan pham vi lop chua danh dau la da hoc ([thieuPhamVi]), rong khi da du
     *   pham vi. Co ca khi de dang mo hay da nop: Ba Huy mo truoc pham vi thi van noi duoc la
     *   con thieu gi.
     * @param daDong Ba Huy da dong de nay ([dongDeThi]) va chua ai mo tay lai: tablet khong tu
     *   mo lai de do (8/12/2026).
     */
    data class TinhTrangDeThi(
        val de: DeThi.De,
        val trangThai: String,
        val dangMo: DeGiai?,
        val lanCuoi: DeGiai?,
        val thieu: List<Thieu> = emptyList(),
        val daDong: Boolean = false
    )

    const val TT_KHOA = "KHOA"
    const val TT_SAN = "SAN"
    const val TT_MO = "MO"
    const val TT_DANG = "DANG"
    const val TT_XONG = "XONG"

    /**
     * Moi de cua moi mon, theo thu tu bo de roi thu tu trong file. Chi de cua lop dang mo
     * ([Lop.cacLopMo], 30/11/2026): tat phan lop 9 thi trang Luyen tap va Bang dieu khien khong
     * thay de lop 9 nao.
     */
    fun tinhTrangDeThi(context: Context, bayGio: Long = System.currentTimeMillis()): List<TinhTrangDeThi> {
        val lopMo = Lop.cacLopMo(context)
        val cac = DeThi.tatCa(context).filter { it.lop in lopMo }
        if (cac.isEmpty()) return emptyList()
        val moc = docMoc(context)
        val mo = dangMo(context, bayGio).filter { it.loai == LOAI_DE_THI }
        val daNop = cacDeThiDaNop(context, bayGio)
        val daDong = cacDeDaDong(context)
        return cac.map { dt ->
            val dangMoCua = mo.firstOrNull { maDeThi(it) == dt.ma }
            val lanCuoi = daNop.filter { maDeThi(it) == dt.ma }.maxByOrNull { it.nopLuc }
            val thieu = thieuPhamVi(dt, moc)
            val tt = when {
                dangMoCua != null -> if (dangMoCua.daBatDau) TT_DANG else TT_MO
                lanCuoi != null -> TT_XONG
                thieu.isEmpty() -> TT_SAN
                else -> TT_KHOA
            }
            TinhTrangDeThi(dt, tt, dangMoCua, lanCuoi, thieu, daDong = dt.ma in daDong)
        }
    }

    /**
     * Ghi nhat ky ngay khi con mo hinh an cua mot bai de thi (Ba Huy chot 1/10/2026): "Lê Hòa
     * xem hình gợi ý Bài 3, Đề thi thử Toán (Đề giữa kì 1 số 2)", cung kieu cac dong mo, bat
     * dau, nop de thi trong nhat ky. Bam "Nhờ trợ giúp" khong tru sao, nen
     * dong nay la cach duy nhat Ba Huy biet con da nho hinh.
     *
     * Moi ngay moi dong chi mot lan. Thoat ra vao lai thi hinh an lai, con bam lai thi hinh
     * hien lai nhung khong ghi them: nhat ky ngay chi giu [DayLog] 40 dong, bam di bam lai
     * muoi lan la day lui mat cac dong cap gio, ra de cua buoi do. Ba Huy can biet con da
     * xem, khong can dem so lan.
     *
     * @param dayDu lan bam thu hai: hinh day du, co the lo loi giai.
     */
    fun ghiXemHinh(context: Context, de: DeThi.De, muc: DeThi.Muc, dayDu: Boolean) {
        val con = context.getString(R.string.child_name)
        val loai = if (dayDu) "hình đầy đủ" else "hình gợi ý"
        val dong = "$con xem $loai ${DeThi.tenBai(muc)}, Đề thi thử ${tenMon(de.mon)} (${de.ten})"
        if (DayLog.today(context).lines().any { it.endsWith(dong) }) return
        DayLog.add(context, dong)
    }

    /** Ma de thi ("GK1-1") cua mot de loai [LOAI_DE_THI], nam trong khoa. Loai khac thi null. */
    fun maDeThi(de: DeGiai): String? =
        if (de.loai == LOAI_DE_THI) de.khoa.split(":").getOrNull(1) else null

    private fun cacDeThiDaNop(context: Context, bayGio: Long): List<DeGiai> =
        KhoBai.get(context).cacDeTu(bayGio - MOT_NAM).filter { it.loai == LOAI_DE_THI && it.daNop }

    /**
     * Dung mot [DeGiai] tu khung de thi: moi cau lam tren may theo dung thu tu in, gio lam bai
     * cua de. Khoa mang ma de va luc mo, nen mo lai cung mot de (lam lai) la mot dong moi.
     */
    private fun taoTuDeThi(context: Context, dt: DeThi.De, bayGio: Long): DeGiai? {
        val kho = KhoBai.get(context)
        val theoId = kho.cacCauTheoId(dt.cauIds).associateBy { it.id }
        val cac = dt.cauIds.mapNotNull { theoId[it] }.filter { hopLe(it) }
        if (cac.size < TOI_THIEU_CAU) return null
        val de = DeGiai(
            id = "de-" + UUID.randomUUID().toString().take(8),
            mon = dt.mon,
            nguon = dt.nguon,
            loai = LOAI_DE_THI,
            khoa = "dethi:${dt.ma}:$bayGio",
            ten = dt.ten,
            cauIds = cac.map { it.id },
            phutGoiY = dt.phut,
            saoToiDa = tongSao(cac),
            taoLuc = bayGio,
            hetHan = bayGio + NGAY_GIU_DE_THI * MOT_NGAY,
            ghiChu = dt.ma
        )
        return de.takeIf { kho.themDe(it) }
    }

    /** Ket qua chon cau: quyen, ten pham vi, cac cau theo thu tu hien. */
    private class Chon(val nguon: String, val ten: String, val cac: List<CauHoi>)

    private fun dung(
        mon: String,
        loai: String,
        khoa: String,
        chon: Chon,
        bayGio: Long,
        hetHan: Long,
        ghiChu: String = "",
        ngayKiemTra: String = ""
    ) = DeGiai(
        id = "de-" + UUID.randomUUID().toString().take(8),
        mon = mon,
        nguon = chon.nguon,
        loai = loai,
        khoa = khoa,
        ten = chon.ten,
        cauIds = chon.cac.map { it.id },
        phutGoiY = phutGoiY(chon.cac),
        saoToiDa = tongSao(chon.cac),
        taoLuc = bayGio,
        hetHan = hetHan,
        ghiChu = ghiChu,
        ngayKiemTra = ngayKiemTra
    )

    /**
     * Cau cua de tuan.
     *
     * Toan: lop vua hoc xong mot chuong ma muc "Ôn tập chương" cua chuong do chua co cau
     * nao tung ra thi lay muc do. Con lai lay cac bai gan moc cua moi phan.
     */
    private fun chonCauTuan(context: Context, mon: String, bayGio: Long, lop: Int = Lop.LOP_8): Chon? {
        val tuDo = cauTuDo(context, mon, bayGio, lop)
        if (mon == PhanHoc.TIENG_ANH) {
            testVuaToi(context, bayGio, lop)?.let { ten ->
                val cua = cauCuaMuc(context, mon, ten, bayGio, lop)
                if (cua.size >= TOI_THIEU_CAU) return Chon(cua.first().nguon, ten, cua)
            }
        }
        if (mon == LichKiemTra.TOAN) {
            chuongVuaXong(context, bayGio, lop)?.let { onTap ->
                val cua = tuDo.filter { it.bai == onTap }
                ghep(cua, soTn = SO_TN_CHUONG, soBaiTl = SO_BAI_TL_CHUONG, uuTien = listOf(onTap))
                    ?.let { return Chon(it.first().nguon, onTap, it) }
            }
        }
        val khoang = NganHang.boDoKhoangCach(context, mon, lop)
        val baiGan = tuDo.map { it.bai }.distinct()
            .filter { khoang(it) < SO_BAI_GAN_MOC }
            .sortedBy(khoang)
        return chonTheoBai(tuDo, mon, baiGan)
            // Bai gan moc da het cau: lui ve moi bai da hoc, gan moc truoc.
            ?: chonTheoBai(tuDo, mon, tuDo.map { it.bai }.distinct().sortedBy(khoang))
    }

    /** Cau cua de on truoc kiem tra: dung may bai, may chuong dong chu nhac toi. */
    private fun chonCauKiemTra(context: Context, kt: LichKiemTra.KiemTra, bayGio: Long, lop: Int = Lop.LOP_8): Chon? {
        val kho = KhoBai.get(context)
        val han = bayGio - MOT_NAM
        val daNop = kho.cacCauDaNop(han)
        val trongDe = kho.cauTrongDeConHan(bayGio)
        // Lop co the kiem tra ca bai chua chon lam moc: co noi thi co biet, nen khong cat
        // theo moc o day. Chi bo cau da nop va cau dang nam trong de khac.
        val tatCa = NganHang.sachBaiTapCua(kt.mon, lop).flatMap { kho.cacCauCuaNguon(it.nguon) }
            .filter { hopLe(it) && it.id !in daNop && it.id !in trongDe }
        val cacBai = when {
            kt.cacBai.isNotEmpty() -> tatCa.map { it.bai }.distinct()
                .filter { PhanHoc.soBai(it) in kt.cacBai }
            kt.chuong != null -> tatCa.filter { soChuong(it.chuong) == kt.chuong }
                .map { it.bai }.distinct()
            else -> emptyList()
        }
        if (cacBai.isNotEmpty()) {
            return chonTheoBai(tatCa, kt.mon, cacBai.sortedByDescending { PhanHoc.soBai(it) ?: 0 })
        }
        // Dong chu khong noi bai nao ("tiết sau kiểm tra 15 phút"): on cac bai gan moc.
        return chonCauTuan(context, kt.mon, bayGio, lop)
    }

    /**
     * Bai Test Yourself cua sach bai tap Tieng Anh ma lop vua hoc toi (xong Unit 3, 6, 9 hay
     * 12) va chua cau nao cua no tung ra. Dung nhu muc "Ôn tập chương" cua SBT Toan: tuan do
     * de tuan la nguyen bai Test Yourself (Ba Huy dong y ngay 29/9/2026).
     */
    private fun testVuaToi(context: Context, bayGio: Long, lop: Int = Lop.LOP_8): String? {
        val daHoc = PhanHoc.baiDaHoc(context, PhanHoc.TIENG_ANH, lop) ?: return null
        val unit = daHoc.maxOrNull() ?: return null
        if (unit < 3) return null
        val ten = "Test Yourself ${unit / 3}"
        val kho = KhoBai.get(context)
        val daDung = kho.cacCauDaNop(bayGio - MOT_NAM) + kho.cacDeTu(bayGio - MOT_NAM).flatMap { it.cauIds }
        val cua = NganHang.sachBaiTapCua(PhanHoc.TIENG_ANH, lop).flatMap { kho.cacCauCuaNguon(it.nguon) }
            .filter { it.bai == ten }
        return ten.takeIf { cua.isNotEmpty() && cua.none { it.id in daDung } }
    }

    /** Moi cau lam duoc tren may cua mot muc (mot bai, mot Test Yourself), theo thu tu in. */
    private fun cauCuaMuc(context: Context, mon: String, bai: String, bayGio: Long, lop: Int = Lop.LOP_8): List<CauHoi> {
        val kho = KhoBai.get(context)
        val trongDe = kho.cauTrongDeConHan(bayGio)
        return NganHang.sachBaiTapCua(mon, lop).flatMap { kho.cacCauCuaNguon(it.nguon) }
            .filter { it.bai == bai && hopLe(it) && it.id !in trongDe }
    }

    /**
     * Cau SBT co the vao de: trong cac bai lop da hoc (ca muc on tap chuong cua chuong
     * da hoc xong), lam duoc tren may, chua tung nop, khong nam trong de khac con han.
     */
    private fun cauTuDo(context: Context, mon: String, bayGio: Long, lop: Int = Lop.LOP_8): List<CauHoi> {
        val daHoc = PhanHoc.baiDaHoc(context, mon, lop) ?: return emptyList()
        val kho = KhoBai.get(context)
        val daNop = kho.cacCauDaNop(bayGio - MOT_NAM)
        val trongDe = kho.cauTrongDeConHan(bayGio)
        val cacCau = NganHang.sachBaiTapCua(mon, lop).flatMap { kho.cacCauCuaNguon(it.nguon) }
        val chuongXong = chuongDaXong(cacCau, daHoc)
        return cacCau.filter { c ->
            val so = PhanHoc.soBai(c.bai)
            (if (so != null) so in daHoc else c.chuong in chuongXong) &&
                hopLe(c) && c.id !in daNop && c.id !in trongDe
        }
    }

    /**
     * Cau hop le cho mot de: lam duoc tren may (co "ghep", khong bi "bo_may"). Tu 29/9/2026
     * moi kieu cau deu lam tren may, ke ca dung/sai tung y va noi cot.
     */
    private fun hopLe(c: CauHoi): Boolean =
        c.lamTrenMay && c.dang != "KHONG_TINH" && c.id !in KHONG_RA_DE

    /** Cau chon mot phuong an (kieu CHON): xep vao phan trac nghiem cua de. */
    private fun laChon(c: CauHoi): Boolean = c.ghep.contains("\"kieu\":\"CHON\"")

    /**
     * Cau sach in loi so lieu, luc chep dap an ngay 27/9/2026 da doi chieu ma khong gan
     * duoc voi mot dap an chac chan. Lam them van ra (may cham theo cach lam), nhung
     * khong vao de: diem cua de phai tin duoc.
     *  - sbtkhtn8:6.7: 0,06 mol NaOH va 3,21 g ket tua giai ra x khoang 1,5, sach ghi 3.
     *  - sbtkhtn8:29.11c: tinh theo he so no cua sat ra khoang 45 do, sach ghi khoang 30.
     *  - Trac nghiem 8 trang 54 Toan tap mot: khong phuong an nao dung.
     */
    private val KHONG_RA_DE = setOf(
        "sbtkhtn8:6.7",
        "sbtkhtn8:29.11c",
        "sbttoan8t1:Trắc nghiệm 8 (tr.54)"
    )

    /** Cac chuong ma moi bai trong chuong lop deu da hoc. */
    private fun chuongDaXong(cacCau: List<CauHoi>, daHoc: Set<Int>): Set<String> =
        cacCau.groupBy { it.chuong }
            .filter { (_, cau) ->
                val so = cau.mapNotNull { PhanHoc.soBai(it.bai) }
                so.isNotEmpty() && so.all { it in daHoc }
            }.keys

    /**
     * Muc "Ôn tập chương" cua chuong Toan lop vua hoc xong, neu muc do chua co cau nao
     * tung ra (trong de hay da nop). null la khong co chuong nao nhu vay.
     */
    private fun chuongVuaXong(context: Context, bayGio: Long, lop: Int = Lop.LOP_8): String? {
        val daHoc = PhanHoc.baiDaHoc(context, LichKiemTra.TOAN, lop) ?: return null
        val kho = KhoBai.get(context)
        val cacCau = NganHang.sachBaiTapCua(LichKiemTra.TOAN, lop).flatMap { kho.cacCauCuaNguon(it.nguon) }
        val xong = chuongDaXong(cacCau, daHoc)
        val daDung = kho.cacCauDaNop(bayGio - MOT_NAM) +
            kho.cacDeTu(bayGio - MOT_NAM).flatMap { it.cauIds }
        return cacCau.filter { it.chuong in xong && PhanHoc.soBai(it.bai) == null }
            .groupBy { it.bai }
            .filter { (_, cau) -> cau.none { it.id in daDung } }
            .keys.lastOrNull()
    }

    /**
     * Chon cau trong cac bai [cacBai], theo thu tu uu tien, mot quyen.
     *
     * Quyen la quyen cua bai uu tien nhat. Trac nghiem va bai tu luan rai deu qua cac bai:
     * moi vong lay mot cau cua moi bai, bai dau truoc.
     */
    private fun chonTheoBai(tuDo: List<CauHoi>, mon: String, cacBai: List<String>): Chon? {
        if (cacBai.isEmpty()) return null
        val nguon = tuDo.firstOrNull { it.bai == cacBai.first() }?.nguon ?: return null
        val cua = tuDo.filter { it.nguon == nguon && it.bai in cacBai }
        val cac = ghep(
            cua,
            soTn = when (mon) {
                LichKiemTra.KHTN -> SO_TN_KHTN
                PhanHoc.TIENG_ANH -> SO_TN_ANH
                else -> SO_TN_CHUONG
            },
            soBaiTl = when (mon) {
                LichKiemTra.KHTN -> SO_BAI_TL_KHTN
                PhanHoc.TIENG_ANH -> SO_BAI_TL_ANH
                else -> SO_BAI_TL_TOAN
            },
            uuTien = cacBai
        ) ?: return null
        val tenBai = cacBai.filter { b -> cac.any { it.bai == b } }
        return Chon(nguon, keTenBai(tenBai, mon), cac)
    }

    /**
     * Ghep mot de tu cac cau cua mot quyen: toi da [soTn] trac nghiem, [soBaiTl] bai tu
     * luan (mot bai gom ca cac y a, b, c cua no), khong qua [TOI_DA_Y_TU_LUAN] y. null
     * khi khong du [TOI_THIEU_CAU] cau hay khong co cau tu luan nao.
     *
     * Trac nghiem xep truoc, tu luan sau, deu theo thu tu in trong sach.
     */
    private fun ghep(cua: List<CauHoi>, soTn: Int, soBaiTl: Int, uuTien: List<String>): List<CauHoi>? {
        val theoBai = uuTien.associateWith { b -> cua.filter { it.bai == b } }
        val tn = xoay(theoBai.mapValues { (_, c) -> c.filter(::laChon) }, soTn)
        val baiToan = theoBai.mapValues { (_, c) ->
            c.filterNot(::laChon).groupBy { goc(it.ma) }.values.toList()
        }
        val tl = mutableListOf<List<CauHoi>>()
        var soY = 0
        var vong = 0
        while (tl.size < soBaiTl) {
            var them = false
            for (b in uuTien) {
                val nhom = baiToan[b]?.getOrNull(vong) ?: continue
                if (tl.size >= soBaiTl) break
                if (soY + nhom.size > TOI_DA_Y_TU_LUAN) continue
                tl += nhom
                soY += nhom.size
                them = true
            }
            if (!them) break
            vong++
        }
        if (tl.isEmpty()) return null
        val cac = tn.sortedBy { it.thuTu } + tl.flatten().sortedBy { it.thuTu }
        return cac.takeIf { it.size >= TOI_THIEU_CAU }
    }

    /** Moi vong lay mot phan tu cua moi nhom, nhom dau truoc, toi du [soLuong]. */
    private fun <T> xoay(nhom: Map<String, List<T>>, soLuong: Int): List<T> {
        val ra = mutableListOf<T>()
        var vong = 0
        while (ra.size < soLuong) {
            var them = false
            for (cac in nhom.values) {
                val x = cac.getOrNull(vong) ?: continue
                ra += x
                them = true
                if (ra.size >= soLuong) break
            }
            if (!them) break
            vong++
        }
        return ra
    }

    /** "1.28a" ra "1.28", "Ôn cuối năm 4a" ra "Ôn cuối năm 4": cac y cua cung mot bai. */
    private fun goc(ma: String): String = MA_CO_Y.find(ma)?.groupValues?.get(1) ?: ma

    /** "2.26d" la y d cua cau 2.26. Dung mot lan cho moi cau luc ra de, nen dung san mot lan. */
    private val MA_CO_Y = Regex("""^(.*\d)[a-z]$""")

    /** "Chương IV. Định lí Thalès" ra 4. */
    private fun soChuong(ten: String): Int? {
        // Cung mot cach doc voi lich kiem tra ([LichKiemTra.laMa]): hai ben phai ra cung
        // mot so thi "kiểm tra chương III" moi khop cau cua chuong do.
        val t = Regex("""Chương\s+([IVX]+|\d+)""").find(ten)?.groupValues?.get(1) ?: return null
        val tong = t.toIntOrNull() ?: LichKiemTra.laMa(t.lowercase()) ?: return null
        return tong
    }

    /**
     * "Bài 3, 4, 5", "Unit 1, Unit 2" (Tieng Anh), hay ten muc on tap.
     *
     * Tieng Anh ke ten ngan cua tung muc chu khong ke so: [PhanHoc.soBai] doc "Unit 2. Life
     * in the countryside" ra 2 va "Test Yourself 1" ra 3, nen truoc ngay 29/9/2026 toi de
     * Tieng Anh mang ten "Bài 1, 2".
     */
    private fun keTenBai(cacBai: List<String>, mon: String): String {
        val so = cacBai.mapNotNull { PhanHoc.soBai(it) }
        if (so.size != cacBai.size) return cacBai.joinToString(", ")
        if (mon == PhanHoc.TIENG_ANH) {
            return cacBai.sortedBy { PhanHoc.soBai(it) }.joinToString(", ") { it.substringBefore(".").trim() }
        }
        return "Bài " + so.sorted().joinToString(", ")
    }

    /**
     * Gio goi y, lam tron len boi cua nam phut, trong khoang 10 toi 60: cau chon mot phut
     * ruoi, cau khac mot phut moi sao (sao di theo so dong loi giai).
     */
    fun phutGoiY(cac: List<CauHoi>): Int {
        val giay = cac.sumOf { c ->
            val sao = Ghep.doc(c.ghep)?.sao ?: 1
            if (laChon(c)) GIAY_MOI_TN else sao * 60
        }
        val phut = (giay + 59) / 60
        return (((phut + 4) / 5) * 5).coerceIn(10, 60)
    }

    /** Tong sao toi da cua cac cau, ghi vao de luc tao. */
    private fun tongSao(cac: List<CauHoi>): Int = cac.sumOf { Ghep.doc(it.ghep)?.sao ?: 0 }

    // ------------------------------------------------------------ bai tap SGK

    /**
     * Bai tap SGK mo ra giu bay nhieu nam, tuc la toi khi con nop. Ba Huy chon ngay 2/10/2026
     * cho mo duoc nhieu bai cung luc: bai do xep dau man Chon bai de lam tiep, khong tu dong.
     * Han that thi phai co, vi de con han moi giu cau cua no khoi Luyen tap va de khac
     * ([KhoBai.cauTrongDeConHan]).
     */
    private const val NAM_GIU_BAI_SGK = 10

    /**
     * Mo mot bai tap SGK tu cac cau con vua chon ([vn.huytl.homeworkgate.ui.BaiSgkActivity]).
     *
     * De bat dau ngay luc tao: khong co the huong dan, khong co dong ho ([DeGiai.phutGoiY] la 0),
     * con vao la lam. Sao, Kiem tra, Nop bai y nhu de lam tren may; nop thi cong phut theo sao,
     * chung tran [LuatCongGio.TRAN_TREN_MAY] (Ba Huy chot 2/10/2026).
     *
     * @param cacBai ten cac bai con da chon, de dat ten de ("SGK Toán 8 tập một · Bài 2, 3").
     * @param cauIds moi cau con chon, theo thu tu in. Cau co ban phim ghep lam tren may; cau
     *   phai viet ([cauPhaiViet]) van nam trong de, de chup sau khi nop. Sao toi da chi tinh
     *   cau lam tren may, nen [nop] va [GiaiDe.diem] tu bo qua cau phai viet.
     * @return null khi khong cau nao lam duoc tren may: man chon cau mo thang camera.
     */
    fun taoBaiSgk(
        context: Context,
        sach: NganHang.Sach,
        cacBai: List<String>,
        cauIds: List<String>,
        bayGio: Long = System.currentTimeMillis()
    ): DeGiai? {
        val kho = KhoBai.get(context)
        val theoId = kho.cacCauTheoId(cauIds).associateBy { it.id }
        val cac = cauIds.distinct().mapNotNull { theoId[it] }
        val sao = tongSao(cac.filter { LamTrenMay.muc(context, it) != null })
        if (sao <= 0) return null
        val de = DeGiai(
            id = "de-" + UUID.randomUUID().toString().take(8),
            mon = sach.mon,
            nguon = sach.nguon,
            loai = LOAI_SGK,
            khoa = "sgk:${sach.nguon}:$bayGio",
            ten = "${sach.ten} · ${keTenBai(cacBai, sach.mon)}",
            cauIds = cac.map { it.id },
            phutGoiY = 0,
            saoToiDa = sao,
            taoLuc = bayGio,
            hetHan = bayGio + NAM_GIU_BAI_SGK * MOT_NAM,
            batDau = bayGio
        )
        return de.takeIf { kho.themDe(it) }
    }

    /**
     * Bai tap SGK con dang lam do (chua nop) cua [mon], moi nhat truoc; [nguon] khac null thi chi
     * cua quyen do. Cho dau man Chon bai va dong "Làm bài tập trong SGK" o trang Luyen tap.
     */
    fun baiSgkDangLam(
        context: Context,
        mon: String,
        nguon: String? = null,
        bayGio: Long = System.currentTimeMillis(),
        lop: Int? = null
    ): List<DeGiai> =
        KhoBai.get(context).cacDeConHan(bayGio).filter {
            it.loai == LOAI_SGK && !it.daNop && it.mon == mon && (nguon == null || it.nguon == nguon) &&
                (lop == null || Lop.cuaNguon(it.nguon) == lop)
        }.sortedByDescending { it.taoLuc }

    /** Cau phai viet cua bai SGK: cau con chon ma khong lam duoc tren may, chup sau khi nop. */
    fun cauPhaiViet(context: Context, de: DeGiai): List<CauHoi> =
        cacCau(context, de).filter { LamTrenMay.muc(context, it) == null }

    /**
     * Cau phai viet chua gui anh. Da gui la cau nam trong mot bai chup dang cho cham
     * ([KhaiChoCham.cauChoCham]), hay da co dong so cai tu luc nop de (da cham, dung hay sai: sai
     * thi con nop lai o man Ket qua nhu moi bai chup). Bai chup gui hong thi cau lai hien, de con
     * chup lai. Rong la khong con gi phai chup.
     */
    fun cauPhaiVietChuaGui(context: Context, de: DeGiai): List<CauHoi> {
        val viet = cauPhaiViet(context, de)
        if (viet.isEmpty() || !de.daNop) return viet
        val cho = KhaiChoCham.cauChoCham(context)
        val daCham = KhoBai.get(context).cacCauDaNop(de.nopLuc)
        return viet.filter { it.id !in cho && it.id !in daCham }
    }

    // ------------------------------------------------------------ doc de

    /**
     * Cac de con viec cho con: chua nop, hay da nop trac nghiem ma chua gui tu luan. De da
     * bat dau thi het han van cho nop them [GIO_NOP_MUON] gio.
     *
     * Khong ke bai tap SGK ([LOAI_SGK]): bai do chi o "Làm bài tập trong SGK" ([baiSgkDangLam]),
     * khong len man chinh hay cac dong de cua trang Luyen tap.
     */
    fun dangMo(context: Context, bayGio: Long = System.currentTimeMillis()): List<DeGiai> {
        // De cua lop chua mo (lop 9 khi cong tac tat) khong hien, 30/11/2026.
        val lopMo = Lop.cacLopMo(context)
        return KhoBai.get(context).cacDeConHan(bayGio - GIO_NOP_MUON * 60 * 60_000L).filter { de ->
            val conHan = de.hetHan > bayGio ||
                (de.daBatDau && de.hetHan + GIO_NOP_MUON * 60 * 60_000L > bayGio)
            de.loai != LOAI_SGK && conHan && Lop.cuaNguon(de.nguon) in lopMo && !xongViecCuaCon(context, de)
        }.sortedBy { it.hetHan }
    }

    /**
     * De da cham xong trong ngay hom nay, de man chinh hien dong da xong kem diem. Khong ke bai
     * tap SGK, cung ly do voi [dangMo].
     */
    fun xongHomNay(context: Context, bayGio: Long = System.currentTimeMillis()): List<DeGiai> {
        val homNay = ngayCua(bayGio)
        val kho = KhoBai.get(context)
        val lopMo = Lop.cacLopMo(context)
        // Xet ngay truoc: daCoDiem doc cau cua de tu kho, ma phan lon de khong xong hom nay.
        return (kho.cacDeTu(bayGio - 30 * MOT_NGAY) + kho.cacDeConHan(bayGio - 2 * MOT_NGAY))
            .distinctBy { it.id }
            .filter { de ->
                de.loai != LOAI_SGK && ngayCua(maxOf(de.nopLuc, de.chamLuc)) == homNay &&
                    Lop.cuaNguon(de.nguon) in lopMo && daCoDiem(context, de)
            }
    }

    fun theoId(context: Context, id: String): DeGiai? = KhoBai.get(context).deTheoId(id)

    fun cacCau(context: Context, de: DeGiai): List<CauHoi> {
        val theoId = KhoBai.get(context).cacCauTheoId(de.cauIds).associateBy { it.id }
        return de.cauIds.mapNotNull { theoId[it] }
    }

    /** Con da lam het phan cua minh chua: nop trac nghiem, va gui tu luan neu de co. */
    fun xongViecCuaCon(context: Context, de: DeGiai): Boolean {
        if (!de.daNop) return false
        if (de.trenMay) return true
        return daGuiThat(context, de) || cacCau(context, de).none { !it.bamTrenMay }
    }

    /** De da co diem ca hai phan chua. Ba duyet tu luan ma khong cham cung tinh la xong. */
    fun daCoDiem(context: Context, de: DeGiai): Boolean {
        if (!de.daNop) return false
        if (de.trenMay) return true
        val coTuLuan = cacCau(context, de).any { !it.bamTrenMay }
        return !coTuLuan || de.tlDung >= 0 || baDuyetKhongCham(context, de)
    }

    // ------------------------------------------------ bai nop cua phan tu luan

    /*
     * Phan tu luan di nhu mot bai nop thuong, nhung chi duong cham ([nhanTuLuan]) moi ghi
     * diem. Bai ra khoi hang cho bang duong khac thi truoc day de ket o "da gui, chua cham"
     * mai mai: khong diem, khong nut chup lai, bien khoi man chinh. Gio (Ba Huy chon ngay
     * 27/9/2026):
     * - Con huy, Ba Huy khong duyet, bai roi hang luc qua ngay: de mo lai nut chup tu luan.
     * - Ba Huy duyet ma khong cham: de dong, chi co diem trac nghiem.
     *
     * Nho bai nao la tu luan cua de nao trong prefs rieng, khong them cot vao KhoBai: xet
     * "bai con cho khong" luc doc, nen duong nao lam bai roi hang cung ra dung mot ket qua.
     */

    private fun spBai(context: Context) =
        context.applicationContext.getSharedPreferences("giai_de_bai", Context.MODE_PRIVATE)

    /** Ghi ma bai nop cua phan tu luan. Goi ngay sau khi bai vao hang cho. */
    fun ghiBaiTuLuan(context: Context, deId: String, baiId: String) {
        spBai(context).edit().putString("bai_$deId", baiId).remove("duyet_$deId").apply()
    }

    /** Ba Huy duyet bai [baiId]. Bai do la tu luan cua mot de chua cham thi dong de lai. */
    fun baDuyetBai(context: Context, baiId: String) {
        val sp = spBai(context)
        val deId = sp.all.entries.firstOrNull { it.key.startsWith("bai_") && it.value == baiId }
            ?.key?.removePrefix("bai_") ?: return
        val de = KhoBai.get(context).deTheoId(deId) ?: return
        if (de.tlDung >= 0) return
        sp.edit().putBoolean("duyet_$deId", true).apply()
        DayLog.add(context, tomTat(context, de))
    }

    /** Ba Huy da duyet phan tu luan cua [de] ma khong cham. */
    fun baDuyetKhongCham(context: Context, de: DeGiai): Boolean =
        de.tlDung < 0 && spBai(context).getBoolean("duyet_${de.id}", false)

    /**
     * Phan tu luan da gui va con dung: da cham, ba da duyet, hay bai con nam trong hang
     * cho. Bai roi hang ma khong ai cham hay duyet thi la chua gui, de con chup lai.
     * De gui tu ban truoc (chua nho ma bai) thi giu nhu cu.
     */
    fun daGuiThat(context: Context, de: DeGiai): Boolean {
        if (!de.daGuiTuLuan) return false
        if (de.tlDung >= 0 || baDuyetKhongCham(context, de)) return true
        val baiId = spBai(context).getString("bai_${de.id}", null) ?: return true
        return GateStore(context).baiDangCho().any { it.id == baiId }
    }

    /**
     * Diem cua de. De lam tren may: tong sao dat duoc tren tong sao toi da. De cu: so cau
     * dung tren tong so cau, phan chua cham tinh la chua dung.
     */
    fun diem(context: Context, de: DeGiai): Pair<Int, Int> =
        if (de.trenMay) de.saoDat.coerceAtLeast(0) to de.saoToiDa
        else (de.tnDung.coerceAtLeast(0) + de.tlDung.coerceAtLeast(0)) to de.cauIds.size

    // ------------------------------------------------------------ de lam tren may

    /**
     * Trang thai sao cua mot cau trong de dang lam. Luu trong [DeGiai.chon], moi cau mot khoi
     * JSON: s sao con, l so lan sai, x xong, d dung, t dang thu them, h hien loi giai, a cau
     * tra loi, w cac phuong an da chon sai ([LuatGhep.Luot.saiDaChon]). Chua co thi la luot moi
     * du sao. Truong b (da bot phim nhieu) cua ban truoc 2/10/2026 khong doc nua: muc mo phim
     * nhieu tinh tu l, xem [LuatGhep.mucMo].
     */
    fun luotCua(de: DeGiai, cauId: String, saoToiDa: Int): LuatGhep.Luot {
        val o = runCatching { org.json.JSONObject(de.chon[cauId].orEmpty()) }.getOrNull()
            ?: return LuatGhep.Luot(saoToiDa)
        return LuatGhep.Luot(
            saoToiDa = saoToiDa,
            sao = o.optInt("s", saoToiDa).coerceIn(0, saoToiDa),
            lanSai = o.optInt("l"),
            thuThem = o.optBoolean("t"),
            xong = o.optBoolean("x"),
            dung = o.optBoolean("d"),
            hienLoiGiai = o.optBoolean("h"),
            saiDaChon = LuotDangLam.docDanhSach(o.optJSONArray("w"))
        )
    }

    /** Cau tra loi con da ghep o mot cau cua de, ghi vao so luc nop. */
    fun traLoiCua(de: DeGiai, cauId: String): String =
        runCatching { org.json.JSONObject(de.chon[cauId].orEmpty()).optString("a") }.getOrDefault("")

    /** Ghi trang thai sao cua mot cau sau moi lan bam Kiem tra, de thoat ra vao lai van giu. */
    fun luuLuot(context: Context, de: DeGiai, cauId: String, luot: LuatGhep.Luot, traLoi: String): DeGiai {
        if (de.daNop) return de
        val o = org.json.JSONObject()
            .put("s", luot.sao).put("l", luot.lanSai).put("x", luot.xong).put("d", luot.dung)
            .put("t", luot.thuThem).put("h", luot.hienLoiGiai).put("a", traLoi)
            .put("w", org.json.JSONArray(luot.saiDaChon))
        val moi = de.copy(chon = de.chon + (cauId to o.toString()))
        KhoBai.get(context).luuDe(moi)
        return moi
    }

    /**
     * Ket qua nop mot de lam tren may. [phutCap] la phut cua tran ngay, DA GOM [phutGiu] (phan
     * nop luc gio ngu, giu toi sang), y nhu [LamTrenMay.Ghi]; tong phut con duoc la phutCap cong
     * [phutQuy].
     */
    data class KetQuaNop(
        val de: DeGiai,
        val saoDat: Int,
        val saoToiDa: Int,
        val phutCap: Int,
        val phutQuy: Int,
        val phutGiu: Int
    )

    /**
     * Con bam Nop bai o de lam tren may: moi cau ghi so va cong phut theo luat sao. Cau chua
     * xong tinh la het luot, 0 sao; 24 gio sau cau do mo lam lai nhu moi cau khac.
     */
    fun nop(context: Context, de: DeGiai, bayGio: Long = System.currentTimeMillis()): KetQuaNop {
        if (de.daNop) return KetQuaNop(de, de.saoDat.coerceAtLeast(0), de.saoToiDa, 0, 0, 0)
        val sgk = de.loai == LOAI_SGK
        val loai = if (sgk) LamTrenMay.Loai.SGK else LamTrenMay.Loai.GIAI_DE
        // Cau phai viet cua bai SGK khong co khung ghep (muc null) nen bo qua o day: chung di
        // duong chup anh sau khi nop, xem [cauPhaiVietChuaGui].
        val ghi = cacCau(context, de).mapNotNull { c ->
            val m = LamTrenMay.muc(context, c) ?: return@mapNotNull null
            val l = luotCua(de, c.id, m.ghep.sao)
            val xong = if (l.xong) l else l.copy(xong = true, dung = false)
            LamTrenMay.ghi(context, m, xong, traLoiCua(de, c.id), loai, deId = de.id, bayGio = bayGio)
        }
        val sao = ghi.sumOf { it.sao }
        // Chot dong ho truoc khi ghi luc nop: [DongHoDe.roi] bo qua de da nop.
        DongHoDe.roi(context, de, bayGio)
        // Bai SGK het han ngay luc nop: han muoi nam chi de giu bai dang lam do. De con han thi
        // cau cua no nam ngoai Luyen tap ([KhoBai.cauTrongDeConHan]), ma cau sai trong bai phai
        // ra lai o Luyen tap sau 24 gio nhu moi cau khac.
        val moi = de.copy(nopLuc = bayGio, saoDat = sao, hetHan = if (sgk) bayGio else de.hetHan)
        KhoBai.get(context).luuDe(moi)
        val phut = ghi.sumOf { it.phutCap }
        val quy = ghi.sumOf { it.phutQuy }
        // Bai SGK khong nhan tin Telegram (Ba Huy chi doc nhat ky, chot 2/10/2026), nen dong nhat
        // ky ghi luon so phut va cau con phai chup.
        val them = if (!sgk) "" else buildString {
            append(", +$phut phút")
            if (quy > 0) append(" (vào quỹ $quy phút)")
            val viet = cauPhaiViet(context, moi).size
            if (viet > 0) append(", còn $viet câu phải viết chụp ảnh")
        }
        DayLog.add(context, tomTat(context, moi) + them)
        return KetQuaNop(moi, sao, de.saoToiDa, phut, quy, ghi.sumOf { it.phutGiu })
    }

    /**
     * "Giải đề Toán", "Ôn kiểm tra KHTN", "Đề thi thử Tiếng Anh", "Làm bài tập trong SGK · Toán". De
     * lop 9 them so lop sau ten mon ("Đề thi thử Toán 9", 30/11/2026), de nhat ky va man chinh noi
     * ro lop khi Le Hoa lam ca hai lop.
     */
    fun tenDe(de: DeGiai): String {
        val mon = tenMon(de.mon) + if (Lop.cuaNguon(de.nguon) == Lop.LOP_8) "" else " ${Lop.cuaNguon(de.nguon)}"
        return when (de.loai) {
            LOAI_KIEM_TRA -> "Ôn kiểm tra $mon"
            LOAI_DE_THI -> "Đề thi thử $mon"
            // Ba Huy chon ngay 2/10/2026, trung ten dong o trang Luyen tap.
            LOAI_SGK -> "Làm bài tập trong SGK · $mon"
            else -> "Giải đề $mon"
        }
    }

    // ------------------------------------------------------------ lam de

    /**
     * Con bam Bat dau. Doc lai de tu kho truoc khi ghi (8/12/2026): Ba Huy co the vua dong de
     * thi ([dongDeThi]) trong luc man de dang mo. De thi het han ma chua bat dau thi tra lai
     * nguyen de, [DeGiai.daBatDau] van false, va man de tu bao roi dong. Loai de khac giu nhu
     * truoc: khong ai dong duoc chung tu xa.
     */
    fun batDau(context: Context, de: DeGiai, bayGio: Long = System.currentTimeMillis()): DeGiai {
        if (de.daBatDau) return de
        val kho = KhoBai.get(context)
        val hienTai = kho.deTheoId(de.id) ?: de
        if (hienTai.daBatDau) return hienTai
        if (hienTai.loai == LOAI_DE_THI && hienTai.hetHan <= bayGio) return hienTai
        val moi = hienTai.copy(batDau = bayGio)
        kho.luuDe(moi)
        DongHoDe.batDau(context, de.id, bayGio)
        return moi
    }

    /** Con bam mot chu o cau trac nghiem. Bam lai dung chu do la bo chon. */
    fun chon(context: Context, de: DeGiai, cauId: String, chu: String): DeGiai {
        if (de.daNop) return de
        val cu = de.chon[cauId]
        val moi = de.copy(chon = if (cu == chu) de.chon - cauId else de.chon + (cauId to chu))
        KhoBai.get(context).luuDe(moi)
        return moi
    }

    /** Ket qua phan trac nghiem luc con bam Nop bai. */
    data class KetQuaTracNghiem(
        val de: DeGiai,
        val dung: Int,
        val tong: Int,
        /** So phut da cong. 0 khi trac nghiem khong ra phut, hay khong cap duoc. */
        val phut: Int,
        /**
         * Co cau dung ma khong cong duoc phut nao: hom nay het phan lam them, het han muc
         * ngay, hay dang gio ngu. Cau dung luc do chua ghi so, ngay khac lam lai van tinh.
         */
        val khongCapDuoc: Boolean
    )

    /**
     * Con bam Nop bai: cham trac nghiem bang dap an sach, ghi so, cap gio.
     *
     * Ghi so y het [vn.huytl.homeworkgate.telegram.ApprovalService] lam voi bai chup: cau
     * sai luon ghi, de con con duong sua; cau dung chi ghi khi gio da vao tay con that,
     * khong thi ngay khac lam lai cau do van duoc tinh. Diem cua de thi luon ghi, vi no
     * noi con lam duoc gi chu khong phai con duoc bao nhieu phut.
     *
     * Cau khong chon chu nao tinh la sai: het gio chua lam cung la chua lam duoc.
     *
     * @param capGio cap [phut] vao cong, tra ve false khi khong cap duoc. Man hinh truyen
     *   vao cach cap cua no, giong man Kiem tra bai; test truyen mot ham gia.
     */
    fun nopTracNghiem(
        context: Context,
        de: DeGiai,
        bayGio: Long = System.currentTimeMillis(),
        capGio: (Int) -> Boolean
    ): KetQuaTracNghiem {
        if (de.daNop) {
            val tn = cacCau(context, de).filter { it.bamTrenMay }
            return KetQuaTracNghiem(de, de.tnDung.coerceAtLeast(0), tn.size, 0, false)
        }
        val tn = cacCau(context, de).filter { it.bamTrenMay }
        val dung = tn.filter { de.chon[it.id] == it.dapAn }.map { it.id }.toSet()
        // De cu (truoc 29/9/2026): trac nghiem mot phut mot cau, chung tran lam bai tren may.
        val phut = LuatGhep.chiaTran(
            dung.size * LuatCongGio.PHUT_MOI_CAU_TRAC_NGHIEM,
            SoCaiBai.phutTrenMayHomNay(context, bayGio),
            LuatCongGio.TRAN_TREN_MAY
        ).first
        val daCap = phut > 0 && capGio(phut)
        val phutCua = if (daCap) LuatCongGio.chiaDeuTheoMa(dung.toList(), phut) else emptyMap()

        val kho = KhoBai.get(context)
        val daGhi = mutableListOf<TraLoi>()
        tn.forEach { c ->
            val laDung = c.id in dung
            if (laDung && !daCap) return@forEach
            if (kho.daXong(c.id, bayGio - MOT_NAM)) return@forEach
            val chon = de.chon[c.id].orEmpty()
            val dong = TraLoi(
                cauId = c.id,
                mon = c.mon,
                ma = c.ma,
                de = c.de,
                ketQua = chon,
                baiLam = listOf(if (chon.isEmpty()) "Chưa chọn" else "Chọn $chon"),
                dung = laDung,
                phut = phutCua[c.id] ?: 0,
                nhanXet = "",
                luc = bayGio,
                deId = de.id,
                trenMay = true,
                sao = if (laDung) 1 else 0,
                saoToiDa = 1
            )
            kho.ghiTraLoi(dong)
            daGhi += dong
        }
        runCatching { vn.huytl.homeworkgate.dongbo.DongBo.daySoCai(context, daGhi) }

        DongHoDe.roi(context, de, bayGio)
        val moi = de.copy(nopLuc = bayGio, tnDung = dung.size)
        kho.luuDe(moi)
        return KetQuaTracNghiem(moi, dung.size, tn.size, if (daCap) phut else 0, dung.isNotEmpty() && !daCap)
    }

    /** Phan tu luan da chup va gui di cham. Goi tu man chup luc gui. */
    fun daGuiTuLuan(context: Context, deId: String, bayGio: Long = System.currentTimeMillis()) {
        val kho = KhoBai.get(context)
        val de = kho.deTheoId(deId) ?: return
        // Gui lai sau khi bai truoc roi hang (xem [daGuiThat]) thi ghi lai luc gui.
        if (de.daGuiTuLuan && daGuiThat(context, de)) return
        kho.luuDe(de.copy(guiLuc = bayGio))
    }

    /**
     * Phan tu luan cham xong. Goi tu [vn.huytl.homeworkgate.telegram.ApprovalService]
     * sau khi ghi so, ca duong AI cham lan duong Claude cham.
     *
     * Chi dem cau trong de, lan cham DAU TIEN: lan nop lai de sua cau sai khong di qua day,
     * vi no khong mang ma de. Cham lai lan hai cho cung phan tu luan (Ba Huy nho Claude
     * cham lai) thi lay ket qua moi, van la lan lam dau cua con.
     *
     * @return dong tom tat cho tin Telegram, null khi [deId] khong con de nao.
     */
    fun nhanTuLuan(
        context: Context,
        deId: String,
        daCham: List<CauCham>,
        bayGio: Long = System.currentTimeMillis()
    ): String? {
        val kho = KhoBai.get(context)
        val de = kho.deTheoId(deId) ?: return null
        val tl = cacCau(context, de).filter { !it.bamTrenMay }.map { it.id }.toSet()
        // Gop voi ket qua da co, khong thay het: lan cham sau (con chup lai phan tu luan,
        // hay bai sua) chi mang nhung cau chua tra gio, thay het thi diem cua lan dau mat.
        val ket = de.ketTuLuan + daCham.filter { tl.contains(it.cauId.orEmpty()) }
            .associate { it.cauId.orEmpty() to it.dung }
        val moi = de.copy(
            tlDung = ket.count { it.value },
            chamLuc = bayGio,
            guiLuc = if (de.guiLuc > 0) de.guiLuc else bayGio,
            ketTuLuan = ket
        )
        kho.luuDe(moi)
        val tomTat = tomTat(context, moi)
        DayLog.add(context, tomTat)
        return tomTat
    }

    /**
     * Mot dong ve de cho Ba Huy: "Giải đề Toán (Bài 3, 4, 5): đúng 7/10 câu (trắc nghiệm
     * 4/4, tự luận 3/6), làm 32 phút, gợi ý 30 phút".
     */
    fun tomTat(context: Context, de: DeGiai): String {
        if (de.trenMay) {
            // Bai tap SGK khong co dong ho: khong ghi "làm bao lâu".
            val lam = if (de.daBatDau && de.daNop && de.loai != LOAI_SGK) {
                (DongHoDe.daLamMs(context, de) / 60_000L).toInt()
            } else -1
            val gio = when {
                lam < 0 -> ""
                lam > de.phutGoiY -> ", làm $lam phút (gợi ý ${de.phutGoiY}, quá ${lam - de.phutGoiY} phút)"
                else -> ", làm $lam phút (gợi ý ${de.phutGoiY})"
            }
            val ket = if (de.daNop) "${de.saoDat.coerceAtLeast(0)}/${de.saoToiDa} sao" else "chưa nộp"
            return "${tenDe(de)} (${de.ten}${ngayKiemTra(de)}): $ket$gio"
        }
        val cac = cacCau(context, de)
        val tn = cac.count { it.bamTrenMay }
        val tl = cac.size - tn
        val phan = buildList {
            if (tn > 0) add("trắc nghiệm ${de.tnDung.coerceAtLeast(0)}/$tn")
            if (tl > 0) add(
                when {
                    de.tlDung >= 0 -> "tự luận ${de.tlDung}/$tl"
                    baDuyetKhongCham(context, de) -> "tự luận ba duyệt, không chấm"
                    else -> "tự luận chưa chấm"
                }
            )
        }
        val dung = de.tnDung.coerceAtLeast(0) + de.tlDung.coerceAtLeast(0)
        val lam = if (de.daBatDau && de.daNop) (DongHoDe.daLamMs(context, de) / 60_000L).toInt() else -1
        val gio = when {
            lam < 0 -> ""
            lam > de.phutGoiY -> ", làm $lam phút (gợi ý ${de.phutGoiY}, quá ${lam - de.phutGoiY} phút)"
            else -> ", làm $lam phút (gợi ý ${de.phutGoiY})"
        }
        val tong = if (daCoDiem(context, de)) "đúng $dung/${cac.size} câu" else "đã nộp"
        return "${tenDe(de)} (${de.ten}${ngayKiemTra(de)}): $tong (${phan.joinToString(", ")})$gio"
    }

    /** ", kiểm tra ngày 2/10" cho de on truoc kiem tra da doc ra ngay. Rong voi de khac. */
    fun ngayKiemTra(de: DeGiai): String {
        if (de.loai != LOAI_KIEM_TRA || de.ngayKiemTra.isBlank()) return ""
        val d = runCatching { LocalDate.parse(de.ngayKiemTra) }.getOrNull() ?: return ""
        return ", kiểm tra ngày ${d.dayOfMonth}/${d.monthValue}"
    }

    private fun ngayCua(ms: Long): LocalDate =
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

    private fun LocalDateTime.epochMs(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private const val TAG = "GiaiDe"
}
