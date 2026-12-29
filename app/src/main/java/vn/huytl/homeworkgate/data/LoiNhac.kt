package vn.huytl.homeworkgate.data

import vn.huytl.homeworkgate.dongbo.Duong
import java.util.Calendar

enum class LoaiNhac {
    /** Man chan che kin man hinh trong suot buoi hoc. */
    CHAN,
    SAP_DI_HOC,
    SOAN_VO,
    DANG_GIO_HOC
}

data class LoiNhac(
    val loai: LoaiNhac,
    val tieuDe: String,
    val chiTiet: String,
    /** Gap thi dai nhac to len va nam li, khong tu thu lai. */
    val gap: Boolean,
    /** Buoi hoc lien quan, de man soan vo biet liet ke mon nao. */
    val buoi: BuoiHoc?,
    /** Ma buoi hoc, dung lam khoa luu da soan hay chua. */
    val maBuoi: String?,
    /** So giay con lai toi moc buong may. Chi co khi dang dem tung giay, con lai la -1. */
    val giayConLai: Int = -1,
    /** Voi man chan: moc het chan, phut tinh tu 00:00. */
    val phutHetChan: Int = -1
)

/**
 * Khoang dang (hay sap) bi chan vi gio di hoc: mot thu trong tuan, tu [tu] toi [toi] phut tinh tu
 * 0 gio, theo gio Ba Huy dat ([KhoaHoc], 14/11/2026). [buoi] la buoi hoc trong lich nam trong
 * khoang ma chua tan, de man chan ke mon can mang va noi gio vao hoc; null khi khong co (Ba Huy
 * khoa ngay khong co tiet nao, hay qua gio tan ma van trong khoang).
 */
data class KhoangHoc(val thu: Int, val tu: Int, val toi: Int, val buoi: BuoiHoc?)

/**
 * Tinh xem ngay luc nay co gi dang treo khong.
 *
 * App khong tu keu, no cho Le Hoa mo may roi moi hien. Nen ham nay duoc goi moi lan
 * Le Hoa mo khoa may, va dinh ky trong luc Le Hoa dang dung may.
 */
object TinhLoiNhac {

    /**
     * Duoi nguong nay thi coi la gap: the doi mau, dem tung giay, khong tu rut. Khong chinh duoc tren
     * dien thoai; Ba Huy dat nhac truoc 15 phut thi the vua hien la gap luon.
     */
    private const val GAP_KHI_CON_PHUT = 15

    /** Tim toi da bao nhieu ngay toi de ra buoi hoc ke tiep. */
    private const val TIM_TOI_DA_NGAY = 14

    /**
     * @param soBaiCho so bai trong vo dan do han dung mot buoi, xem [NhacBai]. Loi nhac soan
     *   tap ke kem so bai, de soan tap thi nho ca bai phai nop (Ba Huy chon 30/9/2026).
     * @param nhacDiHocPhut the nhac sap di hoc hien truoc gio khoa bao nhieu phut, 0 la khong nhac
     *   (ca doan dem tung giay cuoi cung), xem [Prefs.nhacDiHoc]. Truoc 29/12/2026 la 60 viet cung.
     */
    fun tinh(
        now: Calendar,
        maBuoiDaSoan: Set<String>,
        batManChan: Boolean = false,
        buoiDuocMoSom: String = "",
        nhacDiHocPhut: Int = Duong.NHAC_DI_HOC_MAC_DINH,
        soBaiCho: (Calendar, BuoiHoc) -> Int = { _, _ -> 0 }
    ): LoiNhac? {
        val phutHienTai = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        // Man chan xet truoc het: no phu tu moc buong may toi luc tan hoc, rong
        // hon moi truong hop khac.
        if (batManChan) {
            khoangTrongGioChan(now, phutHienTai)?.let { k ->
                val ma = maKhoa(now)
                if (ma != buoiDuocMoSom) {
                    return LoiNhac(
                        loai = LoaiNhac.CHAN,
                        tieuDe = "Tới giờ đi học rồi",
                        chiTiet = k.buoi?.let {
                            "${moTaBuoi(it).replaceFirstChar { c -> c.uppercase() }}, " +
                                "vào học ${gioPhut(it.phutVaoHoc)}"
                        } ?: "Máy khoá tới ${gioPhut(k.toi)}",
                        gap = true,
                        buoi = k.buoi,
                        maBuoi = ma,
                        phutHetChan = k.toi
                    )
                }
            }
        }

        // Dang ngoi trong lop ma mo may
        dangTrongGioHoc(now, phutHienTai)?.let { buoi ->
            return LoiNhac(
                loai = LoaiNhac.DANG_GIO_HOC,
                tieuDe = "Giờ này đang có tiết ${buoi.monTheoTiet[tietDangHoc(buoi, phutHienTai)] ?: ""}".trim(),
                chiTiet = "Hôm nay nghỉ học à?",
                gap = false,
                buoi = null,
                maBuoi = null
            )
        }

        // Sap toi gio khoa di hoc. Tu 14/11/2026 dem toi gio khoa Ba Huy dat cho thu do ([KhoaHoc]),
        // khong dem toi moc buong may trong ban lich nua: bao "con 10 phut" ma 10 phut sau may
        // khong khoa thi Le Hoa thoi tin loi nhac. Thu Ba Huy tat khoa thi khong bao.
        // Chua toi moc nhac, hay Ba Huy chon khong nhac, thi xet tiep loi nhac soan tap ben duoi.
        if (nhacDiHocPhut > 0) khoaKeTiep(now)?.let { (calKhoa, k) ->
            val phutToiKhoa = phutConLai(now, calKhoa, k.tu)
            if (phutToiKhoa > nhacDiHocPhut) return@let
            val gap = phutToiKhoa <= GAP_KHI_CON_PHUT
            // Vao nguong gap thi dem tung giay, cho Le Hoa thay thoi gian dang chay
            // chu khong phai mot con so dung yen.
            val giay = if (gap) giayConLaiToi(now, calKhoa, k.tu) else -1
            val tieuDe = when {
                // Vao nguong gap thi hien phut:giay, cho Le Hoa thay dong ho dang chay.
                // Mot con so phut dung yen thi Le Hoa van tuong minh con nhieu thoi gian.
                giay > 0 -> "Còn ${dinhDangPhutGiay(giay)} nữa phải chuẩn bị đi học"
                phutToiKhoa > 0 -> "Còn $phutToiKhoa phút nữa phải chuẩn bị đi học"
                else -> "Tới giờ chuẩn bị đi học rồi"
            }
            val buoi = buoiTrongKhoang(k.thu, k.tu, k.toi, k.tu)
            return LoiNhac(
                loai = LoaiNhac.SAP_DI_HOC,
                tieuDe = tieuDe,
                chiTiet = buoi?.let { "Vào học lúc ${gioPhut(it.phutVaoHoc)}, ${moTaBuoi(it)}" }
                    ?: "Máy khoá lúc ${gioPhut(k.tu)}",
                gap = gap,
                buoi = buoi,
                maBuoi = maKhoa(calKhoa),
                giayConLai = giay
            )
        }

        // Chua soan tap cho buoi chieu ke tiep. Buoi sang khong nhac soan, xem [buoiCanSoan]: buoi
        // ke tiep la sang thu hai (the duc) thi toi chu nhat nhac soan cho chieu thu hai.
        val (calSoan, buoiSoan) = buoiCanSoan(now) ?: return null
        val maSoan = maBuoi(calSoan, buoiSoan)
        if (maSoan !in maBuoiDaSoan) {
            val soMon = buoiSoan.monCanSoan.size

            // Buoi khong co mon nao mang vo va cung khong co the duc thi khong co
            // viec gi de nhac ca. Im lang, dung bay ra mot loi nhac rong.
            if (soMon == 0 && !buoiSoan.coTheDuc) return null

            // Noi dung mon nao ra mon nay. Truoc day buoi chi co the duc van bao
            // "soan tap vo" roi them "khong phai mang vo", doc nhu app hong.
            val tieuDe = if (soMon == 0) {
                "${moTaBuoi(buoiSoan).replaceFirstChar { it.uppercase() }} có tiết học thể dục"
            } else {
                "Soạn tập cho ${moTaBuoi(buoiSoan)}"
            }
            val soBai = soBaiCho(calSoan, buoiSoan)
            val chiTiet = when {
                soMon == 0 -> "Chuẩn bị đồ thể dục"
                else -> buildString {
                    append("$soMon môn cần mang")
                    if (soBai > 0) append(", $soBai bài phải làm")
                    if (buoiSoan.coTheDuc) append(", và nhớ đồ thể dục")
                }
            }
            return LoiNhac(
                loai = LoaiNhac.SOAN_VO,
                tieuDe = tieuDe,
                chiTiet = chiTiet,
                gap = false,
                buoi = buoiSoan,
                maBuoi = maSoan
            )
        }

        return null
    }

    /**
     * Khoang dang bi chan vi gio di hoc ngay luc nay, theo gio Ba Huy dat cho thu do ([KhoaHoc]),
     * chua tinh cong tac va mo som (xem [khoangDangChan]).
     *
     * Truoc 14/11/2026 khoang nay la tu moc buong may trong ban lich toi luc tan buoi, moi buoi
     * mot khoang (thu hai chan 8:45-10:45 roi 11:30-17:00). Gio moi thu mot khoang Ba Huy dat.
     */
    fun khoangTrongGioChan(now: Calendar, phutHienTai: Int): KhoangHoc? {
        val k = KhoaHoc.ngayKhoa(now) ?: return null
        if (phutHienTai < k.tu || phutHienTai >= k.toi) return null
        val thu = now.get(Calendar.DAY_OF_WEEK)
        return KhoangHoc(thu, k.tu, k.toi, buoiTrongKhoang(thu, k.tu, k.toi, phutHienTai))
    }

    /**
     * Khoang dang thuc su bi chan ngay luc nay, hoac null neu khong chan.
     *
     * Khac [khoangTrongGioChan] o cho da tinh ca hai duong tat: cong tac chan bi
     * tat han, va hom nay Ba Huy da cho mo som. De o day chu khong de moi noi tu
     * ghep lai ba dieu kien, vi ghep thieu mot cai la hai cho trong app tra loi
     * khac nhau cho cung mot cau hoi "co dang chan khong".
     */
    fun khoangDangChan(
        now: Calendar,
        batManChan: Boolean,
        buoiDuocMoSom: String
    ): KhoangHoc? {
        if (!batManChan) return null
        val phut = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val k = khoangTrongGioChan(now, phut) ?: return null
        return if (maKhoa(now) == buoiDuocMoSom) null else k
    }

    /**
     * Buoi hoc trong lich cua thu [thu] nam trong khoang [tu]-[toi] ma chua tan luc [phut]. Thu hai
     * khoa 8:45-17:00: 9:00 la buoi sang (the duc), 11:00 la buoi chieu.
     */
    private fun buoiTrongKhoang(thu: Int, tu: Int, toi: Int, phut: Int): BuoiHoc? =
        ThoiKhoaBieu.buoiHocCua(thu).firstOrNull {
            it.phutTanHoc > maxOf(phut, tu) && it.phutVaoHoc < toi
        }

    /** Gio khoa di hoc gan nhat chua toi, cung voi ngay cua no; tim toi [TIM_TOI_DA_NGAY] ngay. */
    private fun khoaKeTiep(now: Calendar): Pair<Calendar, KhoangHoc>? {
        val phutHienTai = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        for (lui in 0 until TIM_TOI_DA_NGAY) {
            val cal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, lui) }
            val k = KhoaHoc.ngayKhoa(cal) ?: continue
            if (lui == 0 && k.tu <= phutHienTai) continue
            return cal to KhoangHoc(cal.get(Calendar.DAY_OF_WEEK), k.tu, k.toi, null)
        }
        return null
    }

    /**
     * Ma cua khoang khoa di hoc trong mot ngay, "20261116-HOC": khoa cua mo som ([Prefs.buoiDuocMoSom])
     * va cua loi nhac sap di hoc. Moi ngay mot khoang nen ma theo ngay. Truoc 14/11/2026 la ma buoi
     * ("20261116-CHIEU"); ma cu con trong Prefs thi khong khop ma nao, nhu chua mo som.
     */
    fun maKhoa(cal: Calendar): String = "%04d%02d%02d-HOC".format(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )

    /** So giay tu bay gio toi mot moc trong ngay. */
    private fun giayConLaiToi(now: Calendar, calBuoi: Calendar, phutTrongNgay: Int): Int {
        val moc = (calBuoi.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, phutTrongNgay / 60)
            set(Calendar.MINUTE, phutTrongNgay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return ((moc.timeInMillis - now.timeInMillis) / 1000L).toInt().coerceAtLeast(0)
    }

    /** Buoi hoc dang dien ra ngay luc nay, neu co. */
    private fun dangTrongGioHoc(now: Calendar, phutHienTai: Int): BuoiHoc? {
        if (NgayNghi.laNgayNghi(now)) return null
        return ThoiKhoaBieu.buoiHocCua(now.get(Calendar.DAY_OF_WEEK))
            .firstOrNull { phutHienTai >= it.phutVaoHoc && phutHienTai < it.phutTanHoc }
    }

    private fun tietDangHoc(buoi: BuoiHoc, phutHienTai: Int): Int =
        buoi.monTheoTiet.keys.sorted().lastOrNull {
            phutHienTai >= ThoiKhoaBieu.gioTiet(buoi.buoi, it)
        } ?: buoi.tietDau

    /**
     * Buoi hoc gan nhat chua dien ra, cung voi ngay cua no.
     *
     * Bo qua ngay nghi le va chu nhat. Tim toi hai tuan de Le Hoa vuot qua duoc ky
     * nghi Tet dai.
     */
    fun buoiKeTiep(now: Calendar): Pair<Calendar, BuoiHoc>? = buoiKeTiep(now) { true }

    /**
     * Buoi chieu gan nhat chua dien ra: buoi phai soan tap (Ba Huy chot 2/10/2026).
     *
     * Buoi sang chi co the duc (thu hai) va Tin hoc (thu sau), khong mon nao can soan vo, nen loi
     * nhac soan tap, man Soan tap va dong "Soạn tập cho ..." o man chinh deu bo qua buoi sang va
     * nhac cho buoi chieu ke tiep. Loi nhac chuan bi di hoc va man chan cua buoi sang van theo
     * [buoiKeTiep]: sang thu hai van phai buong may di hoc the duc.
     */
    fun buoiCanSoan(now: Calendar): Pair<Calendar, BuoiHoc>? = buoiKeTiep(now) { it.buoi == Buoi.CHIEU }

    private fun buoiKeTiep(now: Calendar, loc: (BuoiHoc) -> Boolean): Pair<Calendar, BuoiHoc>? {
        val phutHienTai = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        for (lui in 0 until TIM_TOI_DA_NGAY) {
            val cal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, lui) }
            if (NgayNghi.laNgayNghi(cal)) continue

            val cacBuoi = ThoiKhoaBieu.buoiHocCua(cal.get(Calendar.DAY_OF_WEEK)).filter(loc)
            val buoi = if (lui == 0) {
                cacBuoi.firstOrNull { it.phutVaoHoc > phutHienTai }
            } else {
                cacBuoi.firstOrNull()
            }
            if (buoi != null) return cal to buoi
        }
        return null
    }

    /** So phut tu bay gio toi mot moc trong ngay [calBuoi]. */
    private fun phutConLai(now: Calendar, calBuoi: Calendar, phutTrongNgay: Int): Int {
        val moc = (calBuoi.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, phutTrongNgay / 60)
            set(Calendar.MINUTE, phutTrongNgay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return ((moc.timeInMillis - now.timeInMillis) / 60_000L).toInt()
    }

    fun maBuoi(cal: Calendar, buoi: BuoiHoc): String = "%04d%02d%02d-%s".format(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
        buoi.buoi.name
    )

    fun moTaBuoi(buoi: BuoiHoc): String {
        val ten = if (buoi.buoi == Buoi.SANG) "sáng" else "chiều"
        return "$ten ${ThoiKhoaBieu.tenThu(buoi.thu)}"
    }

    fun gioPhut(phut: Int): String = "%02d:%02d".format(phut / 60, phut % 60)

    /** Doi giay thanh dang phut:giay, vi du 512 giay ra 8:32. */
    fun dinhDangPhutGiay(giay: Int): String = "%d:%02d".format(giay / 60, giay % 60)
}
