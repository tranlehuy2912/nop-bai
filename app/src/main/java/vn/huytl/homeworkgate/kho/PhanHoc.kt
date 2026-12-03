package vn.huytl.homeworkgate.kho

import android.content.Context

/**
 * Cac phan hoc cua tung mon, va cac bai lop da hoc cua moi mon.
 *
 * VI SAO CO PHAN. Truong day KHTN ba phan Hoa, Li, Sinh song song voi ba giao vien, va Toan
 * hai phan Dai so, Hinh hoc cung day song song (Ba Huy chot 30/9/2026). Bai cua hai phan
 * Toan khong lien nhau trong sach: Dai so la Chuong I, II (Bai 1-9) va VI, VII (Bai 21-29),
 * Hinh hoc la Chuong III, IV (Bai 10-17) va IX, X (Bai 33-39). Hai chuong Thong ke (Bai 18-20)
 * va Xac suat (Bai 30-32) tinh theo Dai so. Nen moi phan la mot danh sach khoang
 * [Phan.cacKhoang], khong phai mot khoang. Ma phan KHTN trung ma bo the cung phan
 * ([Phan.boThe]).
 *
 * BAI DA HOC THEO MON, CHON NHIEU BAI (Ba Huy chot 2/10/2026). Tu 25/9 toi 2/10/2026 moi
 * phan mot moc "lop da hoc toi Bai N" (Tieng Anh mot moc "toi Unit N"), va moi bai tu bai
 * dau toi Bai N la da hoc. Lop khong luon hoc dung thu tu sach, va Toan, KHTN thi con phai
 * doi nam moc o nam dong. Nay moi mon mot tap bai con tu danh dau ([baiDaHoc], luu o
 * [HocToi]), mot dong dau moi khu mon o trang Luyen tap. Phan van can: trang Luyen tap tach
 * dong Luyen tap theo phan ([vn.huytl.homeworkgate.data.LamTrenMay.cauLamThem]), va "bai gan
 * moc" de ra cau tinh trong tung phan ([mocCuaPhan]): Bai 9 cua Hoa va Bai 15 cua Li deu la
 * bai lop vua hoc.
 */
object PhanHoc {

    const val TOAN = "Toán"
    const val KHTN = "Khoa học tự nhiên"
    const val TIENG_ANH = "Tiếng Anh"

    /**
     * Ngu van lam tren may tu 12/10/2026 (Ba Huy chot). Khong chia phan; bai Van mang ten van
     * ban ("Lá cờ thêu sáu chữ vàng"), so bai nam o ten chuong ("Bài 1. Câu chuyện của lịch sử"),
     * xem [soBaiCua].
     */
    const val NGU_VAN = "Ngữ văn"

    /**
     * Lich su va Dia li lam tren may tu 29/11/2026 (Ba Huy chot): mot mon, hai phan nhu Toan,
     * chi lam tren may nhu Ngu van. Ten mon giu dung chu cua thoi khoa bieu ("Lịch sử - Địa lý",
     * [vn.huytl.homeworkgate.data.LichMacDinh], [vn.huytl.homeworkgate.data.NhacBai],
     * [vn.huytl.homeworkgate.ui.MatMon]): man khai bai lay ten mon tu lich, khac mot chu la dong
     * mon do khong thay sach nao.
     *
     * SACH DANH SO BAI HAI LAN: phan Lich su Bai 1-19, phan Dia li lai tu Bai 1 toi Bai 12. Tap
     * bai da hoc ([HocToi]) la mot tap so cua ca mon, nen Bai N cua Dia li tinh la so 100 + N
     * ([CONG_SO_BAI], [soBaiCua]). Ten bai trong file van dung chu in ("Bài 1. Vị trí địa lí...").
     */
    const val LSDL = "Lịch sử - Địa lý"

    /**
     * Quyen danh so bai lai tu dau trong cung mot mon: so bai cong them bay nhieu de khong trung
     * quyen dung truoc. Dia li 8 ([LSDL]), va Dia li 9 khai san ngay 30/11/2026 theo cung luat.
     */
    private val CONG_SO_BAI = mapOf("lsdl8dl" to 100, "lsdl9dl" to 100)

    /** So cong them cho so bai in cua quyen [nguon], xem [CONG_SO_BAI]. */
    fun congSoBai(nguon: String): Int = CONG_SO_BAI[nguon] ?: 0

    /** Bo tu vung cua mon Tieng Anh lop 8, xem [BoTuVung]. Lop khac xem [boTiengAnh]. */
    const val BO_TIENG_ANH = "anh8"

    /** Bo tu vung Tieng Anh cua lop [lop] (30/11/2026): "anh8", "anh9". */
    fun boTiengAnh(lop: Int): String =
        BoTuVung.BO.firstOrNull { it.mon == TIENG_ANH && it.lop == lop }?.bo ?: BO_TIENG_ANH

    data class Phan(
        /** Trung ma bo the cung phan. Phan Sinh khong co bo. */
        val ma: String,
        val mon: String,
        val ten: String,
        /** Ten ngan cho dong mo ta gop ca mon: "Hoá", "Lí", "Sinh". */
        val tenNgan: String,
        /** Ten phan sau ten mon o trang Luyen tap: "Luyện tập Toán Đại số", "Luyện tập KHTN Hoá học". */
        val tenDai: String,
        /** Cac khoang so bai cua phan, theo so in trong SGK. */
        val cacKhoang: List<IntRange>,
        /** Quyen SGK de lay ten cac bai cho hop chon. */
        val sgk: List<String>,
        /** Bo the hoc thuoc cua phan, null khi phan khong co bo nao (Sinh). */
        val boThe: String? = null,
        /**
         * So chuong cua phan, cho muc khong mang so bai ("Ôn tập chương III", "Luyện tập chung"):
         * cau o do van phai roi vao mot dong Luyen tap, xem [phanCuaCau].
         */
        val cacChuong: Set<Int> = emptySet(),
        /** Lop cua phan (30/11/2026), xem [Lop]. Khong ghi la lop 8. */
        val lop: Int = Lop.LOP_8
    ) {
        fun chua(so: Int): Boolean = cacKhoang.any { so in it }

        /** Cac so bai cua phan tu bai dau toi [den], theo thu tu sach. */
        fun cacSoToi(den: Int): List<Int> = cacKhoang.flatMap { it }.filter { it <= den }

        /** Moi so bai cua phan, theo thu tu sach. */
        val cacSo: List<Int> get() = cacKhoang.flatMap { it }
    }

    /**
     * KHOANG BAI CAC PHAN LOP 9, theo muc luc sach Ket noi tri thuc (doc ngay 30/11/2026, ghi o
     * ghep-nhap/lop9/MUC_LUC.md ngoai git). Toan 9, Lich su va Dia li 9 la ban tai ban 2026; KHTN 9
     * chi tim duoc ban mau thang 12/2023, nen khi Le Hoa co sach giay thi so lai muc luc (anh Huy chup,
     * KE_HOACH_LOP9 muc 2). Gom mot cho cho de sua: doi thi sua o day va o [CHUONG_LOP9], roi chay
     * Lop9Test.
     *
     * Khoang sai thi cau roi vao phan khac hay khong vao phan nao, nen phai dung truoc khi nap SGK,
     * SBT lop 9. Dong Luyen tap cua mot phan chi hien khi phan co cau
     * ([vn.huytl.homeworkgate.ui.LuyenTapActivity] bo dong tong 0).
     *  - Toan 9 (32 bai, trang mo chuong nao cung in nhan phan): Dai so gom ca Thong ke (Chuong VII)
     *    va Xac suat (Chuong VIII) nhu lop 8, tuc Chuong I-III (Bai 1-10), VI-VIII (Bai 18-26); Hinh
     *    hoc Chuong IV, V (Bai 11-17), IX, X (Bai 27-32).
     *  - KHTN 9 (51 bai): sach xep Vat li truoc (Chuong I-V, Bai 2-17), roi Hoa (Chuong VI-X, Bai
     *    18-35, ke ca Chuong X khai thac tai nguyen tu vo Trai Dat), roi Sinh (Chuong XI-XIV, Bai
     *    36-51). Bai 1 la bai mo dau, khong thuoc chuong nao: tinh vao phan dung dau sach nhu lop 8
     *    (lop 8 bai mo dau vao Hoa vi Hoa dung dau), o day la Vat li; trang Bai 1 cung in mau cua Li.
     *  - Lich su 9: Bai 1-21 (Chuong 1-7). Dia li 9 danh lai so tu 1: Bai 1-21 (Chuong 1-3), cong
     *    100 ([CONG_SO_BAI]). Ba chu de chung nam o quyen lsdl9cd, khong vao phan nao.
     *
     * Hai bang nay phai dung TRUOC [TAT_CA] trong file: object khoi tao thuoc tinh theo thu tu viet,
     * dat sau thi luc dung [TAT_CA] chung con null.
     */
    private val KHOANG_LOP9: Map<String, List<IntRange>> = mapOf(
        "toan9ds" to listOf(1..10, 18..26),
        "toan9hh" to listOf(11..17, 27..32),
        "khtn9li" to listOf(1..17),
        "khtn9hoa" to listOf(18..35),
        "khtn9sinh" to listOf(36..51),
        "lsdl9ls" to listOf(1..21),
        "lsdl9dl" to listOf(101..121)
    )

    /** So chuong cua cac phan lop 9, cung nguon voi [KHOANG_LOP9]. Xem [Phan.cacChuong]. */
    private val CHUONG_LOP9: Map<String, Set<Int>> = mapOf(
        "toan9ds" to setOf(1, 2, 3, 6, 7, 8),
        "toan9hh" to setOf(4, 5, 9, 10),
        "khtn9li" to setOf(1, 2, 3, 4, 5),
        "khtn9hoa" to setOf(6, 7, 8, 9, 10),
        "khtn9sinh" to setOf(11, 12, 13, 14)
    )

    /**
     * KHTN 8 Ket noi tri thuc: Chuong I, II la Hoa (Bai 1-12, ke ca bai mo dau ve hoa
     * chat va thiet bi thi nghiem), Chuong III toi VI la Li (Bai 13-29), Chuong VII,
     * VIII la Sinh (Bai 30-47).
     */
    val TAT_CA = listOf(
        Phan(
            "toan8ds", TOAN, "Toán 8 Đại số", "Đại số", "Đại số", listOf(1..9, 18..32),
            listOf("toan8t1", "toan8t2"), boThe = "toan8ct", cacChuong = setOf(1, 2, 5, 6, 7, 8)
        ),
        Phan(
            "toan8hh", TOAN, "Toán 8 Hình học", "Hình học", "Hình học", listOf(10..17, 33..39),
            listOf("toan8t1", "toan8t2"), boThe = "toan8ct", cacChuong = setOf(3, 4, 9, 10)
        ),
        Phan(
            "khtn8hoa", KHTN, "KHTN 8 phần Hoá học", "Hoá", "Hoá học", listOf(1..12),
            listOf("khtn8"), "khtn8hoa", cacChuong = setOf(1, 2)
        ),
        Phan(
            "khtn8li", KHTN, "KHTN 8 phần Vật lí", "Lí", "Vật lí", listOf(13..29),
            listOf("khtn8"), "khtn8li", cacChuong = setOf(3, 4, 5, 6)
        ),
        Phan(
            "khtn8sinh", KHTN, "KHTN 8 phần Sinh học", "Sinh", "Sinh học", listOf(30..47),
            listOf("khtn8"), cacChuong = setOf(7, 8)
        ),
        // Lich su va Dia li 8 Ket noi tri thuc (29/11/2026). Moi phan mot quyen trong kho; so bai
        // Dia li cong 100 ([CONG_SO_BAI]). Khong ghi cacChuong: hai phan deu co Chuong 1, 2..., va
        // muc khong mang so bai (Chu de chung) chi lam o "Làm bài tập trong SGK".
        Phan(
            "lsdl8ls", LSDL, "Lịch sử 8", "Sử", "Lịch sử", listOf(1..19), listOf("lsdl8ls")
        ),
        Phan(
            "lsdl8dl", LSDL, "Địa lí 8", "Địa", "Địa lí", listOf(101..112), listOf("lsdl8dl")
        ),
        // ---- LOP 9 (30/11/2026, Ba Huy chot). KHOANG BAI LA TAM, xem [KHOANG_LOP9].
        Phan(
            "toan9ds", TOAN, "Toán 9 Đại số", "Đại số", "Đại số", KHOANG_LOP9.getValue("toan9ds"),
            listOf("toan9t1", "toan9t2"), boThe = "toan9ct", cacChuong = CHUONG_LOP9.getValue("toan9ds"),
            lop = Lop.LOP_9
        ),
        Phan(
            "toan9hh", TOAN, "Toán 9 Hình học", "Hình học", "Hình học", KHOANG_LOP9.getValue("toan9hh"),
            listOf("toan9t1", "toan9t2"), boThe = "toan9ct", cacChuong = CHUONG_LOP9.getValue("toan9hh"),
            lop = Lop.LOP_9
        ),
        // Bo the KHTN 9 (02/12/2026) trung ma phan nhu lop 8, xem [BoThe.BO].
        Phan(
            "khtn9li", KHTN, "KHTN 9 phần Vật lí", "Lí", "Vật lí", KHOANG_LOP9.getValue("khtn9li"),
            listOf("khtn9"), "khtn9li", cacChuong = CHUONG_LOP9.getValue("khtn9li"), lop = Lop.LOP_9
        ),
        Phan(
            "khtn9hoa", KHTN, "KHTN 9 phần Hoá học", "Hoá", "Hoá học", KHOANG_LOP9.getValue("khtn9hoa"),
            listOf("khtn9"), "khtn9hoa", cacChuong = CHUONG_LOP9.getValue("khtn9hoa"), lop = Lop.LOP_9
        ),
        Phan(
            "khtn9sinh", KHTN, "KHTN 9 phần Sinh học", "Sinh", "Sinh học", KHOANG_LOP9.getValue("khtn9sinh"),
            listOf("khtn9"), cacChuong = CHUONG_LOP9.getValue("khtn9sinh"), lop = Lop.LOP_9
        ),
        Phan(
            "lsdl9ls", LSDL, "Lịch sử 9", "Sử", "Lịch sử", KHOANG_LOP9.getValue("lsdl9ls"), listOf("lsdl9ls"),
            lop = Lop.LOP_9
        ),
        Phan(
            "lsdl9dl", LSDL, "Địa lí 9", "Địa", "Địa lí", KHOANG_LOP9.getValue("lsdl9dl"), listOf("lsdl9dl"),
            lop = Lop.LOP_9
        )
    )

    /** Cac phan cua mon [mon] o lop [lop], theo thu tu sach. */
    fun cuaMon(mon: String, lop: Int = Lop.LOP_8): List<Phan> = TAT_CA.filter { it.mon == mon && it.lop == lop }

    fun theoMa(ma: String): Phan? = TAT_CA.firstOrNull { it.ma == ma }

    /** Phan chua bai so [so] cua mon [mon] o lop [lop]. */
    fun cuaBai(mon: String, so: Int, lop: Int = Lop.LOP_8): Phan? = cuaMon(mon, lop).firstOrNull { it.chua(so) }

    /** Cac phan dung bo the [bo]: KHTN mot phan, bo Toan hai phan. */
    fun cuaBoThe(bo: String): List<Phan> = TAT_CA.filter { it.boThe == bo }

    /** Ten mon cho dong chu ngan: "Toán", "KHTN", "Tiếng Anh". */
    fun tenNgan(mon: String): String = if (mon == KHTN) "KHTN" else mon

    /**
     * "Bài 12. Muối" ra 12. Muc khong phai mot bai ("Ôn tập chương I", "Luyện tập chung
     * (trang 17)") ra null.
     */
    fun soBai(ten: String): Int? {
        SO_BAI.find(ten)?.groupValues?.get(1)?.toIntOrNull()?.let { return it }
        // Sach Tieng Anh danh so theo Unit. Bai Test Yourself k kiem tra ba Unit truoc no,
        // nen tinh la Unit 3k: lop hoc xong Unit 3 moi co Test Yourself 1.
        SO_UNIT.find(ten)?.groupValues?.get(1)?.toIntOrNull()?.let { return it }
        return SO_TEST.find(ten)?.groupValues?.get(1)?.toIntOrNull()?.let { it * 3 }
    }

    /**
     * So bai cua mot cau, cho moc bai da hoc. Toan, KHTN, Tieng Anh doc tu ten bai; Ngu van doc
     * tu ten chuong vi ten bai la ten van ban, nen muc "Ôn tập học kì I" khong co so va khong vao
     * Luyen tap, nhu "Ôn tập chương" cua Toan. Dia li 8 cong 100 ([congSoBai]): Bai 1 cua Dia li
     * la so 101, khong trung Bai 1 cua Lich su.
     */
    fun soBaiCua(cau: CauHoi): Int? =
        (soBai(cau.bai) ?: if (cau.mon == NGU_VAN) soBai(cau.chuong) else null)
            ?.let { it + congSoBai(cau.nguon) }

    private val SO_BAI = Regex("""^\s*Bài\s+(\d+)\.""")
    private val SO_UNIT = Regex("""^\s*Unit\s+(\d+)\b""")
    private val SO_TEST = Regex("""^\s*Test Yourself\s+(\d+)\b""")

    /** "Chương III. Tứ giác" ra 3. Khong co chu Chuong thi null. */
    fun soChuong(ten: String): Int? {
        val t = SO_CHUONG.find(ten)?.groupValues?.get(1) ?: return null
        t.toIntOrNull()?.let { return it }
        var tong = 0
        var truoc = 0
        for (c in t.reversed()) {
            val gia = when (c) { 'I' -> 1; 'V' -> 5; 'X' -> 10; else -> return null }
            if (gia < truoc) tong -= gia else { tong += gia; truoc = gia }
        }
        return tong.takeIf { it > 0 }
    }

    private val SO_CHUONG = Regex("""Chương\s+([IVX]+|\d+)""")

    /**
     * Phan cua mot cau sach bai tap: theo so bai, khong co so bai ("Ôn tập chương III") thi
     * theo so chuong. null khi mon khong chia phan (Tieng Anh) hay khong doc ra (muc "Bài tập
     * ôn tập cuối năm" khong thuoc chuong nao).
     */
    fun phanCuaCau(cau: CauHoi): Phan? {
        // Lop theo quyen cua cau (30/11/2026): Bai 3 cua Toan 9 thuoc phan lop 9, khong phai lop 8.
        val lop = Lop.cuaNguon(cau.nguon)
        soBaiCua(cau)?.let { return cuaBai(cau.mon, it, lop) }
        val ch = soChuong(cau.chuong) ?: return null
        return cuaMon(cau.mon, lop).firstOrNull { ch in it.cacChuong }
    }

    /** Ten cac bai cua phan, theo thu tu sach, lay tu SGK trong kho. */
    fun cacBai(context: Context, phan: Phan): List<String> =
        phan.sgk.flatMap { ng ->
            NganHang.cacBai(context, ng).map { it.bai }
                .filter { ten -> soBai(ten)?.let { phan.chua(it + congSoBai(ng)) } == true }
        }.distinct()

    /**
     * Cac bai (Tieng Anh: so Unit) lop da hoc cua mot mon, theo dung cac o con danh dau. null
     * khi con chua chon lan nao: luc do ben goi hoi con truoc, khong doan. Tap rong la con noi
     * chua hoc bai nao. Moi lop mot tap rieng (30/11/2026), xem [HocToi].
     */
    fun baiDaHoc(context: Context, mon: String, lop: Int = Lop.LOP_8): Set<Int>? = HocToi.daHoc(context, mon, lop)

    /** Cac bai da hoc cua mot phan, theo lop cua phan. null khi mon chua chon. */
    fun baiDaHocCuaPhan(context: Context, phan: Phan): Set<Int>? =
        baiDaHoc(context, phan.mon, phan.lop)?.filter { phan.chua(it) }?.toSet()

    /**
     * Bai cao nhat da danh dau cua phan: "moc" de xep bai gan lop dang hoc len truoc. null khi
     * mon chua chon hay phan chua co bai nao duoc danh dau.
     */
    fun mocCuaPhan(context: Context, phan: Phan): Int? = baiDaHocCuaPhan(context, phan)?.maxOrNull()

    /** Mon nay (o lop [lop]) con chua chon bai da hoc lan nao. */
    fun chuaChon(context: Context, mon: String, lop: Int = Lop.LOP_8): Boolean = baiDaHoc(context, mon, lop) == null

    /** "1–4, 6, 10–12": cac so lien nhau gop thanh khoang. */
    fun gon(cac: Collection<Int>): String {
        val s = cac.distinct().sorted()
        val ra = mutableListOf<String>()
        var i = 0
        while (i < s.size) {
            var j = i
            while (j + 1 < s.size && s[j + 1] == s[j] + 1) j++
            ra += if (i == j) "${s[i]}" else "${s[i]}–${s[j]}"
            i = j + 1
        }
        return ra.joinToString(", ")
    }

    /** Mot nhom trong hop chon bai: mot chuong SGK (Tieng Anh: ca bo Unit) va cac bai cua no. */
    data class Nhom(val ten: String, val cacBai: List<Pair<Int, String>>)

    /**
     * Cac bai de con danh dau, chia theo chuong, theo thu tu sach. Toan, KHTN lay ten bai trong
     * SGK; Tieng Anh moi Unit cua bo tu vung mot o, kem ten Unit neu sach bai tap co.
     */
    fun cacNhom(context: Context, mon: String, lop: Int = Lop.LOP_8): List<Nhom> {
        if (mon == TIENG_ANH) {
            val tenUnit = NganHang.sachBaiTapCua(TIENG_ANH, lop).flatMap { NganHang.cacBai(context, it.nguon) }
                .mapNotNull { b -> SO_UNIT.find(b.bai)?.groupValues?.get(1)?.toIntOrNull()?.let { it to b.bai } }
                .toMap()
            val cacUnit = KhoBai.get(context).cacTuCua(boTiengAnh(lop)).map { it.unit }.filter { it > 0 }
            val tatCa = (cacUnit + tenUnit.keys).distinct().sorted()
            if (tatCa.isEmpty()) return emptyList()
            return listOf(Nhom("", tatCa.map { u -> u to (tenUnit[u] ?: "Unit $u") }))
        }
        if (mon == NGU_VAN) {
            // Moi tap mot nhom, moi bai lon ("Bài 6. Chân dung cuộc sống") mot o.
            return NganHang.sachGiaoKhoaCua(mon, lop).map { s ->
                val cacBai = NganHang.cacBai(context, s.nguon).map { it.chuong }.distinct()
                    .mapNotNull { ch -> soBai(ch)?.let { it to ch } }
                Nhom(s.ten.substringAfterLast(" ${s.lop} ").replaceFirstChar { it.uppercase() }, cacBai)
            }.filter { it.cacBai.isNotEmpty() }
        }
        val sgk = cuaMon(mon, lop).flatMap { it.sgk }.distinct()
        val ra = mutableListOf<Nhom>()
        val daCo = mutableSetOf<Int>()
        sgk.forEach { ng ->
            NganHang.cacBai(context, ng).forEach { b ->
                val so = (soBai(b.bai) ?: return@forEach) + congSoBai(ng)
                if (!daCo.add(so)) return@forEach
                // Lich su va Dia li: hai phan deu co "Chương 1", nen ten nhom ghi them ten phan.
                val ten = if (mon == LSDL) "${cuaBai(mon, so, lop)?.tenDai ?: ""}: ${b.chuong}" else b.chuong
                if (ra.isEmpty() || ra.last().ten != ten) ra += Nhom(ten, emptyList())
                val cuoi = ra.removeAt(ra.size - 1)
                ra += cuoi.copy(cacBai = cuoi.cacBai + (so to b.bai))
            }
        }
        return ra
    }
}
