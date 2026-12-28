package vn.huytl.homeworkgate

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import vn.huytl.homeworkgate.data.EndReason
import vn.huytl.homeworkgate.data.GateState
import vn.huytl.homeworkgate.data.GateStore
import vn.huytl.homeworkgate.data.LuatCongGio
import vn.huytl.homeworkgate.data.Prefs
import vn.huytl.homeworkgate.data.SangLai
import vn.huytl.homeworkgate.ui.ThanhNgay
import java.util.Calendar

/**
 * Kiem tra phan dem gio, la cho de bi lach nhat va cung la cho neu sai thi khong
 * ai phat hien ra cho den luc dua tre choi ca buoi toi.
 *
 * Chay tren may that hoac may ao vi Prefs dua tren Android Keystore.
 *
 * CAN THAN: [setUp] xoa sach prefs truoc moi ca test, va test chay chung tien trinh
 * voi app that. Chay bo test nay tren mot may dang dung nghia la mat token, chat id
 * va ma PIN tren may do. Chay tren may ao thi khong sao, nhung DUNG chay tren tablet
 * cua Le Hoa; sau khi chay tren may ao thi nap lai cau hinh bang tools/emu.sh seed.
 */
@RunWith(AndroidJUnit4::class)
class GateStoreTest {

    private lateinit var prefs: Prefs
    private lateinit var gate: GateStore

    /** 19:00 ngay 11/9/2026, theo mui gio may. */
    private fun at(hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            set(2026, Calendar.SEPTEMBER, 11, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private val minute = 60_000L

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        prefs = Prefs.get(context)
        // Xoa het de moi ca test bat dau tu con so khong. Day chinh la dong lam mat
        // cau hinh that neu ai do chay bo test nay tren may dang dung.
        prefs.raw().edit().clear().commit()
        prefs.grantMinutes = 60
        prefs.hardStopMinuteOfDay = 21 * 60
        // Khong dat tran ngay nua: tu 29/9/2026 GateStore khong cat theo tran chung, so dem
        // phut trong ngay chi de hien ([LuatCongGio.TRAN_NGAY]).
        gate = GateStore(context)
        // Cac test duoi day tu dua khoang tat man hinh vao, khong hoi man hinh that cua may.
        GateStore.manHinhSangThu = true
    }

    @After
    fun traLaiManHinh() {
        GateStore.manHinhSangThu = null
        GateStore.lanBatThu = null
    }

    @Test
    fun duyet_xong_thi_cho_con_bam_bat_dau_chu_chua_tinh_gio() {
        val now = at(19, 0)
        val granted = gate.approve(now)

        assertEquals(60, granted)
        assertEquals(GateState.GRANTED, gate.state)
        // Diem quan trong nhat cua ca thay doi nay: duyet roi ma dong ho chua chay.
        assertEquals(0L, gate.remainingMs(now, 1_000L))
        assertTrue(!gate.isOpen())
    }

    @Test
    fun bam_bat_dau_thi_dong_ho_moi_chay() {
        val now = at(19, 0)
        gate.approve(now)
        val phut = gate.start(now, nowElapsed = 1_000L)

        assertEquals(60, phut)
        assertEquals(GateState.ACTIVE, gate.state)
        assertEquals(60 * minute, gate.remainingMs(now, 1_000L))
    }

    @Test
    fun ba_duyet_luc_chieu_con_bam_luc_toi_thi_van_du_gio() {
        // Chinh la canh da lam nay sinh viec tach duyet va bat dau: ba duyet luc
        // 15h khi dang o co quan, den 19h con moi ve toi nha.
        gate.approve(at(15, 0))
        val phut = gate.start(at(19, 0), nowElapsed = 1_000L)

        assertEquals(60, phut)
        assertEquals(60 * minute, gate.remainingMs(at(19, 0), 1_000L))
    }

    @Test
    fun thoi_gian_troi_thi_gio_con_lai_giam_theo() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)

        val sau20phut = gate.remainingMs(now + 20 * minute, 1_000L + 20 * minute)
        assertEquals(40 * minute, sau20phut)
    }

    @Test
    fun van_dong_ho_tien_len_thi_phien_het_som() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)

        // Dua tre day dong ho he thong tien 2 gio nhung dong ho tuong doi chi nhich 1 phut.
        val conLai = gate.remainingMs(now + 120 * minute, 1_000L + minute)
        assertEquals(0L, conLai)
    }

    @Test
    fun van_dong_ho_lui_lai_thi_van_tinh_theo_dong_ho_tuong_doi() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)

        // Day dong ho he thong lui 3 gio, nhung dong ho tuong doi da chay 50 phut.
        val conLai = gate.remainingMs(now - 180 * minute, 1_000L + 50 * minute)
        assertEquals(10 * minute, conLai)
    }

    @Test
    fun day_lui_dong_ho_giua_phien_thi_tick_cat_phien() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        gate.tick(now, 1_000L)

        val reason = gate.tick(now - 10 * minute, 1_000L + minute)
        assertEquals(EndReason.CLOCK_TAMPER, reason)
        assertEquals(GateState.LOCKED, gate.state)
    }

    @Test
    fun khoi_dong_lai_may_giua_phien_thi_tam_dung_va_giu_phan_chua_choi() {
        // Anh Huy chot 28/12/2026, truoc do khoi dong lai la cat phien.
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 600_000L)
        assertNull(gate.tick(now + 10 * minute, 600_000L + 10 * minute))

        // Sau reboot dong ho tuong doi bat dau lai tu gan 0. May tat 20 phut, khong tinh la choi.
        val len = now + 30 * minute
        assertEquals(0L, gate.remainingMs(len, 5_000L))
        assertNull(gate.tick(len, 5_000L))
        assertEquals(GateState.PAUSED, gate.state)
        assertEquals(50, gate.pausedMinutes())
        // Nghi giu: bat man hinh khong tu chay, Le Hoa bam Choi tiep.
        assertEquals(false, gate.dungViTatManHinh())
        assertEquals(10 * minute, gate.msDaChoiHomNay(len, 5_000L))
        assertEquals(50, gate.resume(len + minute, nowElapsed = 65_000L))
        assertEquals(49 * minute, gate.remainingMs(len + 2 * minute, 125_000L))
    }

    @Test
    fun khoi_dong_lai_roi_de_man_khoa_lau_van_biet_la_da_khoi_dong_lai() {
        // Phien bat dau luc may moi len 3 phut. Khoi dong lai, 5 phut sau app moi chay: dong ho
        // tuong doi da vuot moc cu, chi con so lan khoi dong noi that.
        GateStore.lanBatThu = 7
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 3 * minute)
        gate.tick(now + 20 * minute, 23 * minute)

        GateStore.lanBatThu = 8
        assertEquals(40, gate.giuQuaKhoiDongLai(now + 26 * minute, 5 * minute))
        assertEquals(GateState.PAUSED, gate.state)
        assertNull(gate.giuQuaKhoiDongLai(now + 26 * minute, 5 * minute))
    }

    @Test
    fun tat_may_dang_hoang_thi_giu_dung_tung_giay() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 10 * minute)
        gate.tick(now + minute, 11 * minute)
        // Nhip vua ghi xong, 7 giay sau may tat: KhoaJokers ghi lan chot.
        gate.ghiNhip(now + minute + 7_000L, 11 * minute + 7_000L, chac = true)
        gate.tick(now + 5 * minute, 5_000L)
        assertEquals(59 * minute - 7_000L, gate.pausedMs())
    }

    @Test
    fun khoi_dong_lai_ma_mo_len_da_toi_gio_ngu_thi_het_phien() {
        val now = at(20, 30)
        gate.approve(now)
        gate.start(now, nowElapsed = 10 * minute)
        gate.tick(now + 10 * minute, 20 * minute)
        assertEquals(EndReason.REBOOT, gate.tick(at(21, 10), 5_000L))
        assertEquals(GateState.LOCKED, gate.state)
        assertEquals(10 * minute, gate.msDaChoiHomNay(at(21, 11), minute))
    }

    @Test
    fun bam_bat_dau_sat_gio_nghi_thi_chi_con_phan_con_lai() {
        gate.approve(at(20, 50))
        // Duyet 60 phut nhung bam luc 20h50, gio chot 21h: chi choi duoc 10 phut.
        assertEquals(10, gate.start(at(20, 50), nowElapsed = 1_000L))
    }

    @Test
    fun phieu_duyet_qua_gio_chot_thi_khong_bam_duoc_nua() {
        gate.approve(at(19, 0))
        assertNull(gate.start(at(21, 30), nowElapsed = 1_000L))
        assertEquals(GateState.LOCKED, gate.state)
    }

    @Test
    fun duyet_ma_khong_bam_bat_dau_thi_het_ngay_la_bo_va_tra_lai_phut() {
        gate.approve(at(19, 0))
        assertEquals(60, gate.phutDaDuyetHomNay(at(19, 0)))
        assertEquals(LuatCongGio.TRAN_NGAY - 60, gate.phutConLaiHomNay(at(19, 0)))

        val reason = gate.tick(at(21, 30), 1_000L)

        assertEquals(EndReason.NEVER_STARTED, reason)
        assertEquals(GateState.LOCKED, gate.state)
        // Khong dung den thi so "hom nay kiem duoc" tra lai phan do.
        assertEquals(0, gate.phutDaDuyetHomNay(at(21, 30)))
        assertEquals(LuatCongGio.TRAN_NGAY, gate.phutConLaiHomNay(at(21, 30)))
    }

    /**
     * Khung gio ngu phai vat qua nua dem.
     *
     * Truoc day chi co mot moc chot tinh theo tung ngay duong lich, nen 00:05 la
     * "ngay moi": con thuc khuya nop bai la choi duoc tiep, va tran phut cung vua
     * dat lai. Bo test nay giu cho do khong quay lai.
     *
     * Gio ngu trong bo test: 21:00 (setUp dat) -> 06:00 (mac dinh).
     */
    @Test
    fun khung_gio_ngu_vat_qua_nua_dem() {
        val maiSau = 24 * 60 * minute

        assertNull(gate.approve(at(21, 30)))
        assertNull(gate.approve(at(23, 59)))
        // Nua dem va rang sang: van la gio ngu.
        assertNull(gate.approve(at(0, 30) + maiSau))
        assertNull(gate.approve(at(5, 59) + maiSau))

        // Dung 06:00 la mo lai.
        assertEquals(60, gate.approve(at(6, 0) + maiSau))
        assertEquals(60, gate.start(at(6, 1) + maiSau, nowElapsed = 1_000L))
    }

    @Test
    fun dang_choi_ma_toi_gio_ngu_thi_cat_phien() {
        gate.approve(at(20, 30))
        gate.start(at(20, 30), nowElapsed = 1_000L)
        // 21:00 la gio ngu: phien phai dung, khong keo sang ngay hom sau.
        assertEquals(30, (gate.remainingMs(at(20, 30), 1_000L) / 60_000L).toInt())

        val ly = gate.tick(at(21, 1), 1_000L + 31 * minute)
        assertEquals(EndReason.HARD_STOP, ly)
        assertEquals(GateState.LOCKED, gate.state)
    }

    @Test
    fun biet_luc_nao_la_gio_ngu() {
        assertTrue(gate.trongGioNgu(at(21, 0)))
        assertTrue(gate.trongGioNgu(at(23, 30)))
        assertTrue(gate.trongGioNgu(at(0, 1)))
        assertTrue(gate.trongGioNgu(at(5, 59)))
        assertFalse(gate.trongGioNgu(at(6, 0)))
        assertFalse(gate.trongGioNgu(at(15, 0)))
        assertFalse(gate.trongGioNgu(at(20, 59)))
    }

    @Test
    fun duyet_sau_gio_nghi_thi_khong_cap() {
        assertNull(gate.approve(at(21, 30)))
        assertEquals(GateState.LOCKED, gate.state)
    }

    /**
     * Khong con tran chung chan nut duyet (29/9/2026). Truoc do het 120 phut trong ngay
     * thi approve tra null, cham tran thi cat bot. Nay moi phan tu chan bang tran rieng
     * truoc khi goi vao GateStore (xem [LuatCongGio]), nen GateStore cap du so xin.
     */
    @Test
    fun khong_con_tran_chung_nen_duyet_bao_nhieu_cap_bay_nhieu() {
        assertEquals(200, gate.approve(at(15, 0), wantedMinutes = 200))
        gate.endSession(EndReason.RAN_OUT)
        assertEquals(60, gate.approve(at(17, 0), wantedMinutes = 60))

        assertEquals(260, gate.phutDaDuyetHomNay(at(17, 0)))
        // So con lai chi de hien, qua tran ngay thi dung o 0 chu khong am.
        assertEquals(0, gate.phutConLaiHomNay(at(17, 0)))
    }

    @Test
    fun gio_ba_cho_khong_tinh_vao_so_phut_kiem_duoc_trong_ngay() {
        // /cho la nguoi lon chu dong cho, khong phai con doi bang bai tap.
        assertEquals(60, gate.approve(at(15, 0), wantedMinutes = 60, useQuota = false))
        assertEquals(0, gate.phutDaDuyetHomNay(at(15, 0)))
        assertEquals(LuatCongGio.TRAN_NGAY, gate.phutConLaiHomNay(at(15, 0)))
    }

    @Test
    fun so_phut_kiem_duoc_dat_lai_vao_ngay_hom_sau() {
        assertEquals(120, gate.approve(at(15, 0), wantedMinutes = 120))
        assertEquals(120, gate.phutDaDuyetHomNay(at(15, 0)))
        assertEquals(0, gate.phutDaDuyetHomNay(at(15, 0) + 24 * 60 * minute))
        assertEquals(LuatCongGio.TRAN_NGAY, gate.phutConLaiHomNay(at(15, 0) + 24 * 60 * minute))
    }

    @Test
    fun cong_gio_giua_phien_bang_bai_tap_cong_du_va_ghi_vao_so_dem() {
        val now = at(15, 0)
        gate.approve(now, wantedMinutes = 100)
        gate.start(now, nowElapsed = 1_000L)
        assertEquals(100, gate.phutDaDuyetHomNay(now))

        // Con nop them bai trong luc dang choi, cham duoc 30 phut: cong du 30 (truoc
        // 29/9/2026 tran 120 cat con 20). Mot phut da troi nen con 129.
        assertEquals(129, gate.extend(30, now + minute, nowElapsed = 1_000L + minute, useQuota = true))
        assertEquals(130, gate.phutDaDuyetHomNay(now))
    }

    @Test
    fun dich_vu_canh_app_vang_mat_giua_phien_thi_van_bi_tru_dung_so_phut() {
        // Day la ly do khong can cat phien khi dich vu bi Android giet: thoi gian
        // van chay tiep trong luc no vang mat, nen con khong duoc loi gi ca.
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)

        // Vang mat tu 19:10 den 19:40. Quay lai thi da tieu 40 phut.
        val conLai = gate.remainingMs(now + 40 * minute, 1_000L + 40 * minute)

        assertEquals(20 * minute, conLai)
        assertEquals(GateState.ACTIVE, gate.state)
    }

    @Test
    fun tam_dung_thi_giu_nguyen_so_phut_va_app_van_khoa() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)

        // Choi 20 phut roi bam tam dung.
        val conLai = gate.pause(now = now + 20 * minute, nowElapsed = 1_000L + 20 * minute)

        assertEquals(40, conLai)
        assertEquals(GateState.PAUSED, gate.state)
        // Giu gio khong phai la thu mien phi: dang nghi thi app giai tri van khoa.
        assertTrue(!gate.isOpen())
    }

    @Test
    fun choi_tiep_thi_lay_lai_dung_so_phut_da_giu() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        gate.pause(now = now + 20 * minute, nowElapsed = 1_000L + 20 * minute)

        // Nghi nua tieng roi quay lai, van con xa gio chot nen duoc lai du 40 phut.
        val moc = now + 50 * minute
        val phut = gate.resume(moc, nowElapsed = 1_000L + 50 * minute)

        assertEquals(40, phut)
        assertEquals(GateState.ACTIVE, gate.state)
        assertEquals(40 * minute, gate.remainingMs(moc, 1_000L + 50 * minute))
    }

    @Test
    fun nghi_lau_qua_thi_choi_tiep_chi_con_phan_truoc_gio_chot() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        gate.pause(now = now + 20 * minute, nowElapsed = 1_000L + 20 * minute)

        // Giu 40 phut nhung 20:50 moi quay lai, gio chot 21:00 chi con 10 phut.
        val phut = gate.resume(at(20, 50), nowElapsed = 1_000L + 110 * minute)

        assertEquals(10, phut)
    }

    @Test
    fun tat_man_hinh_thi_khoang_do_duoc_tra_lai() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)

        // Man hinh tat luc 19:10, den 19:25 moi phat hien. Ca 15 phut deu khong
        // phai la choi nen phai duoc tra lai het.
        val moc = now + 25 * minute
        val conLai = gate.pause(
            creditMs = 15 * minute,
            now = moc,
            nowElapsed = 1_000L + 25 * minute
        )

        assertEquals(50, conLai)
    }

    @Test
    fun tra_lai_khong_bao_gio_vuot_qua_so_phut_da_duyet() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)

        // Tra lai mot con so vo ly thi van chi toi da bang so da duyet.
        val conLai = gate.pause(
            creditMs = 10 * 60 * minute,
            now = now + minute,
            nowElapsed = 1_000L + minute
        )

        assertEquals(60, conLai)
    }

    @Test
    fun cong_giua_phien_roi_tam_dung_thi_giu_ca_phan_vua_cong() {
        // Loi truoc 1/10/2026: [GateStore.pause] lay phieu luc bam Bat dau lam tran, nen phut
        // cong giua phien mat het o lan tam dung dau tien. Phieu 45 phut, cham bai cong 60
        // o phut 5, tam dung o phut 6: con 99 chu khong phai 45.
        val now = at(15, 0)
        gate.approve(now, wantedMinutes = 45)
        gate.start(now, nowElapsed = 1_000L)
        assertEquals(100, gate.extend(60, now + 5 * minute, nowElapsed = 1_000L + 5 * minute, useQuota = true))

        assertEquals(99, gate.pause(now = now + 6 * minute, nowElapsed = 1_000L + 6 * minute))
        assertEquals(99 * minute, gate.pausedMs())
        assertEquals(99 * minute, gate.msDangGiu(now + 10 * minute, 1_000L + 10 * minute))
        assertEquals(6 * minute, gate.msDaChoiHomNay(now + 10 * minute, 1_000L + 10 * minute))

        // Choi tiep thi lay lai du 99 phut.
        assertEquals(99, gate.resume(now + 30 * minute, nowElapsed = 1_000L + 30 * minute))
        assertEquals(99 * minute, gate.remainingMs(now + 30 * minute, 1_000L + 30 * minute))
    }

    @Test
    fun tat_man_hinh_sau_khi_duoc_cong_thi_van_giu_phan_cong() {
        // Duong gap loi tren nhieu nhat: GuardAccessibilityService tu dung phien khi man hinh
        // tat du lau, va dung roi chay lai ngay luc man hinh sang. Phieu 45 phut, Ba Huy cho
        // them 30 o phut 10 (ca phien 75), man hinh tat tu phut 20.
        val now = at(15, 0)
        gate.approve(now, wantedMinutes = 45)
        gate.start(now, nowElapsed = 1_000L)
        gate.extend(30, now + 10 * minute, nowElapsed = 1_000L + 10 * minute)

        // Phut 30 man hinh sang ma vong dem chua kip dung: tra 10 phut tat, con 75 - 20.
        val sang = now + 30 * minute
        assertEquals(55, gate.pause(creditMs = 10 * minute, now = sang, nowElapsed = 1_000L + 30 * minute))
        assertEquals(55, gate.resume(sang, nowElapsed = 1_000L + 30 * minute))
        assertEquals(20 * minute, gate.msDaChoiHomNay(sang, 1_000L + 30 * minute))

        // Choi them 5 phut thi man hinh lai tat. Lan nay vong dem dung kip o phut 45, tra 10
        // phut tat: con 55 - 15 + 10 = 50, roi man hinh sang thi chay tiep du 50.
        assertEquals(
            50,
            gate.pause(creditMs = 10 * minute, now = now + 45 * minute, nowElapsed = 1_000L + 45 * minute)
        )
        assertEquals(50, gate.resume(now + 50 * minute, nowElapsed = 1_000L + 50 * minute))
        assertEquals(25 * minute, gate.msDaChoiHomNay(now + 50 * minute, 1_000L + 50 * minute))
    }

    @Test
    fun tra_lai_vo_ly_sau_khi_cong_thi_toi_da_bang_ca_phien_da_cong() {
        // Tran van giu: tra lai mot con so vo ly thi chi ve lai ca phien. Chi khac la ca phien
        // tinh ca phut cong giua chung (45 + 60), khong phai phieu luc bam Bat dau.
        val now = at(15, 0)
        gate.approve(now, wantedMinutes = 45)
        gate.start(now, nowElapsed = 1_000L)
        gate.extend(60, now + minute, nowElapsed = 1_000L + minute)

        val conLai = gate.pause(
            creditMs = 10 * 60 * minute,
            now = now + 2 * minute,
            nowElapsed = 1_000L + 2 * minute
        )

        assertEquals(105, conLai)
    }

    @Test
    fun bot_giua_phien_thi_tra_lai_khong_lay_lai_phan_bi_bot() {
        // Tran di theo ca hai chieu cua [GateStore.extend]: Ba Huy bot 20 phut cua phieu 60
        // thi ca phien con 40, tra lai vo ly cung chi ve 40 chu khong ve 60.
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        gate.extend(-20, now + 10 * minute, nowElapsed = 1_000L + 10 * minute)

        assertEquals(
            40,
            gate.pause(creditMs = 10 * 60 * minute, now = now + 11 * minute, nowElapsed = 1_000L + 11 * minute)
        )
    }

    @Test
    fun sau_mot_lan_nghi_tra_lai_khong_vuot_qua_doan_choi_tiep() {
        // Tran la doan dang chay, khong phai phieu luc bam Bat dau. Nghi o phut 20 con giu 40,
        // choi tiep o phut 30 thi doan moi dai 40 phut. Khoang tra lai dai hon phan da troi
        // cua doan nay (moc tat man hinh co tu truoc luc choi tiep, vi du Ba Huy bam Choi tiep
        // tu dien thoai trong luc may van tat man hinh) thi chi ve lai du 40, khong ve 50 nhu
        // khi con lay phieu 60 phut lam tran.
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        gate.pause(now = now + 20 * minute, nowElapsed = 1_000L + 20 * minute)
        assertEquals(40, gate.resume(now + 30 * minute, nowElapsed = 1_000L + 30 * minute))

        assertEquals(
            40,
            gate.pause(creditMs = 15 * minute, now = now + 35 * minute, nowElapsed = 1_000L + 35 * minute)
        )
        // Khoang tra lai lon hon phan vua choi thi doan nay tinh la khong choi phut nao.
        assertEquals(20 * minute, gate.msDaChoiHomNay(now + 36 * minute, 1_000L + 36 * minute))
    }

    @Test
    fun dang_nghi_ma_qua_gio_chot_thi_bo_phien() {
        val now = at(20, 50)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        gate.pause(now = now + minute, nowElapsed = 1_000L + minute)

        // Gio chot 21:00 khong doi duoc bang cach bam tam dung.
        val reason = gate.tick(at(21, 30), 1_000L + 40 * minute)

        assertEquals(EndReason.HARD_STOP, reason)
        assertEquals(GateState.LOCKED, gate.state)
    }

    @Test
    fun het_gio_binh_thuong_thi_tick_bao_ran_out() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        gate.tick(now, 1_000L)

        val reason = gate.tick(now + 61 * minute, 1_000L + 61 * minute)
        assertEquals(EndReason.RAN_OUT, reason)
    }

    @Test
    fun qua_gio_nghi_giua_phien_thi_tick_bao_hard_stop() {
        val now = at(20, 40)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        gate.tick(now, 1_000L)

        val reason = gate.tick(at(21, 5), 1_000L + 25 * minute)
        assertEquals(EndReason.HARD_STOP, reason)
    }

    @Test
    fun cong_dong_thi_khong_con_gio() {
        assertEquals(0L, gate.remainingMs())
        assertTrue(!gate.isOpen())
    }
    @Test
    fun tam_dung_thi_giu_ca_phan_giay_le() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)

        // Choi 20 phut 30 giay. Man hinh cua con hien so nay den tung giay, nen
        // phan le phai duoc giu lai chu khong lam tron mat.
        val moc = 20 * minute + 30_000L
        gate.pause(now = now + moc, nowElapsed = 1_000L + moc)

        assertEquals(39 * minute + 30_000L, gate.pausedMs())
        assertEquals(39, gate.pausedMinutes())
    }
    @Test
    fun duyet_lan_hai_khi_chua_bam_bat_dau_thi_cong_don() {
        assertEquals(60, gate.approve(at(19, 0)))
        // Con lam them bai nop tiep. Duyet lan hai la cong vao, khong de len.
        assertEquals(120, gate.approve(at(19, 10)))
        assertEquals(GateState.GRANTED, gate.state)
        assertEquals(120, gate.grantedMinutes)
        // Ca hai lan duyet deu vao so dem cua ngay: 60 + 60.
        assertEquals(120, gate.phutDaDuyetHomNay(at(19, 10)))
    }

    @Test
    fun nop_them_bai_roi_bi_tu_choi_thi_van_con_phieu_cu() {
        assertEquals(60, gate.approve(at(19, 0)))
        gate.markPending("bai-moi", 0L, at(19, 5))
        assertEquals(GateState.PENDING, gate.state)

        // Ba khong duyet bai moi. Phan da duyet truoc do phai con nguyen, khong thi
        // nop them bai thanh ra mat gio.
        gate.boBaiCho("bai-moi")
        assertEquals(GateState.GRANTED, gate.state)
        assertEquals(60, gate.grantedMinutes)
    }

    @Test
    fun nop_them_bai_roi_duyet_thi_cong_don() {
        // Buoi chieu, con xa gio nghi 21:00 - de hai tieng gio gom duoc khong bi cat
        // bot. Cat bot la dung, nhung day dang do cho cong don chu khong phai gio chot.
        assertEquals(60, gate.approve(at(15, 0)))
        gate.markPending("bai-moi", 0L, at(15, 10))
        assertEquals(120, gate.approve(at(15, 20), requestId = "bai-moi"))
        assertEquals(GateState.GRANTED, gate.state)

        // Bam Bat dau mot lan la choi ca cuc gio da gom.
        assertEquals(120, gate.start(at(15, 21), nowElapsed = 1_000L))
    }

    @Test
    fun gio_gom_duoc_van_khong_vuot_qua_gio_nghi() {
        gate.approve(at(19, 0))
        gate.markPending("bai-moi", 0L, at(19, 10))
        assertEquals(120, gate.approve(at(19, 20), requestId = "bai-moi"))

        // Gom duoc hai tieng nhung tu 19:21 den 21:00 chi con 99 phut.
        assertEquals(99, gate.start(at(19, 21), nowElapsed = 1_000L))
    }

    @Test
    fun dang_tam_dung_ma_duyet_them_thi_gop_ca_phan_dang_giu() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        // Choi 20 phut roi nghi, con giu 40 phut.
        assertEquals(40, gate.pause(now = now + 20 * minute, nowElapsed = 1_000L + 20 * minute))

        // Lam bai nop tiep, duoc duyet 30 phut: thanh 70 chu khong phai mat 40 cu.
        assertEquals(70, gate.approve(at(19, 30), wantedMinutes = 30))
        assertEquals(GateState.GRANTED, gate.state)
        assertEquals(70, gate.start(at(19, 31), nowElapsed = 1_000L + 31 * minute))
    }
    @Test
    fun dang_cho_duyet_bai_moi_van_bam_bat_dau_duoc() {
        assertEquals(60, gate.approve(at(15, 0)))
        gate.markPending("bai-moi", 0L, at(15, 10))
        assertEquals(GateState.PENDING, gate.state)

        // Khong phai ngoi cho ba duyet bai moi roi moi duoc dung phan da duyet truoc
        // do. Nop them bai ma thanh ra bi cam choi thi khong ai nop them.
        assertEquals(60, gate.start(at(15, 1), nowElapsed = 1_000L))
        assertEquals(GateState.ACTIVE, gate.state)
    }

    @Test
    fun chua_duyet_gi_ma_dang_cho_thi_khong_bam_bat_dau_duoc() {
        gate.markPending("bai-dau-tien", 0L, at(15, 0))
        assertNull(gate.start(at(15, 1), nowElapsed = 1_000L))
        assertEquals(GateState.PENDING, gate.state)
    }

    // --- nhieu bai cung xep hang cho duyet ---

    @Test
    fun nop_hai_bai_thi_duyet_tung_bai_mot() {
        gate.markPending("bai-1", 111L, at(15, 0))
        gate.markPending("bai-2", 222L, at(15, 30))
        assertEquals(2, gate.soBaiDangCho())

        // Duyet bai dau: van con bai hai nam cho, nen chua ve GRANTED.
        assertEquals(60, gate.approve(at(16, 0), requestId = "bai-1"))
        assertEquals(GateState.PENDING, gate.state)
        assertEquals(listOf("bai-2"), gate.baiDangCho().map { it.id })

        // Duyet not bai hai: cong don thanh 120 va het bai cho.
        assertEquals(120, gate.approve(at(16, 10), requestId = "bai-2"))
        assertEquals(GateState.GRANTED, gate.state)
        assertEquals(0, gate.soBaiDangCho())
    }

    @Test
    fun duyet_bai_nay_khong_dung_den_bai_kia() {
        gate.markPending("bai-1", 111L, at(15, 0))
        gate.markPending("bai-2", 222L, at(15, 30))

        // Ba tu choi bai hai. Bai mot phai con nguyen trong hang cho.
        assertEquals(222L, gate.boBaiCho("bai-2")?.messageId)
        assertEquals(listOf("bai-1"), gate.baiDangCho().map { it.id })
        assertEquals(GateState.PENDING, gate.state)
    }

    @Test
    fun huy_bai_vua_nop_thi_bo_bai_moi_nhat() {
        gate.markPending("bai-1", 111L, at(15, 0))
        gate.markPending("bai-2", 222L, at(15, 30))

        assertEquals("bai-2", gate.huyBaiMoiNhat()?.id)
        assertEquals(listOf("bai-1"), gate.baiDangCho().map { it.id })
    }

    @Test
    fun huy_not_bai_cuoi_thi_ve_lai_trang_thai_khoa() {
        gate.markPending("bai-1", 0L, at(15, 0))
        gate.huyBaiMoiNhat()
        assertEquals(GateState.LOCKED, gate.state)
        assertEquals(0, gate.soBaiDangCho())
    }

    @Test
    fun xep_hang_toi_da_ba_bai() {
        gate.markPending("bai-1", 0L, at(15, 0))
        gate.markPending("bai-2", 0L, at(15, 10))
        assertTrue(gate.conChoNopThem())

        gate.markPending("bai-3", 0L, at(15, 20))
        assertEquals(3, gate.soBaiDangCho())
        assertFalse(gate.conChoNopThem())
    }

    @Test
    fun dang_choi_ma_nop_them_bai_thi_dong_ho_van_chay() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)

        gate.markPending("bai-moi", 0L, at(19, 10))
        assertEquals(GateState.ACTIVE, gate.state)
        // Dong ho phien khong bi dung lai: van con 50 phut o phut thu muoi.
        assertEquals(
            50 * minute,
            gate.remainingMs(at(19, 10), nowElapsed = 1_000L + 10 * minute)
        )
        assertEquals(1, gate.soBaiDangCho())
    }

    @Test
    fun het_gio_giua_chung_van_giu_bai_dang_cho() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        gate.markPending("bai-moi", 0L, at(19, 10))

        // Het gio truoc khi ba kip bam duyet. Bai da nop phai con do, khong thi con
        // chup ca dong anh ma khong ai xem den.
        gate.endSession(EndReason.RAN_OUT)
        assertEquals(GateState.PENDING, gate.state)
        assertEquals(1, gate.soBaiDangCho())

        // Va van duyet duoc binh thuong sau do.
        assertEquals(60, gate.approve(at(20, 0), requestId = "bai-moi"))
        assertEquals(GateState.GRANTED, gate.state)
    }

    @Test
    fun bai_nop_hom_qua_thi_hom_nay_khong_con_duyet_duoc() {
        val homQua = at(19, 0) - 24 * 60 * minute
        gate.markPending("bai-cu", 0L, homQua)
        assertEquals(1, gate.soBaiDangCho())

        gate.tick(nowWall = at(8, 0), nowElapsed = 1_000L)
        assertEquals(0, gate.soBaiDangCho())
        assertEquals(GateState.LOCKED, gate.state)
    }

    // ------------------------------------------- da choi that, cho thanh ngay

    @Test
    fun dang_choi_thi_so_da_choi_dem_theo_dong_ho() {
        val now = at(19, 0)
        gate.approve(now, wantedMinutes = 45)
        gate.start(now, nowElapsed = 1_000L)

        assertEquals(10 * minute, gate.msDaChoiHomNay(now + 10 * minute, 1_000L + 10 * minute))
        assertEquals(35 * minute, gate.msDangGiu(now + 10 * minute, 1_000L + 10 * minute))
    }

    @Test
    fun dang_giu_gom_phieu_chua_bam_va_phan_tam_dung() {
        val now = at(19, 0)
        gate.approve(now, wantedMinutes = 45)
        assertEquals(45 * minute, gate.msDangGiu(now, 1_000L))
        assertEquals(0L, gate.msDaChoiHomNay(now, 1_000L))

        gate.start(now, nowElapsed = 1_000L)
        gate.pause(now = now + 20 * minute, nowElapsed = 1_000L + 20 * minute)
        assertEquals(25 * minute, gate.msDangGiu(now + 30 * minute, 1_000L + 30 * minute))
        assertEquals(20 * minute, gate.msDaChoiHomNay(now + 30 * minute, 1_000L + 30 * minute))
    }

    @Test
    fun tam_dung_gom_doan_vua_choi_tru_khoang_tat_man_hinh() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)

        // Choi 10 phut thi man hinh tat, 15 phut sau vong dem moi dung phien: khoang tat
        // man hinh duoc tra lai gio thi cung khong tinh la da choi.
        gate.pause(creditMs = 15 * minute, now = now + 25 * minute, nowElapsed = 1_000L + 25 * minute)
        assertEquals(10 * minute, gate.msDaChoiHomNay(now + 30 * minute, 1_000L + 30 * minute))

        // Choi tiep 5 phut nua thi cong vao doan da gom.
        gate.resume(now + 40 * minute, nowElapsed = 1_000L + 40 * minute)
        assertEquals(15 * minute, gate.msDaChoiHomNay(now + 45 * minute, 1_000L + 45 * minute))
    }

    @Test
    fun ba_cho_them_giua_phien_khong_lam_tut_so_da_choi() {
        // Loi cua thanh ngay truoc 1/10/2026: choi 30 phut, ba cho them 30 phut, khuc da
        // choi tut ve 0 vi no la phut kiem duoc tru phut dang giu.
        val now = at(15, 0)
        gate.approve(now, wantedMinutes = 45)
        gate.start(now, nowElapsed = 1_000L)
        gate.extend(30, now + 30 * minute, nowElapsed = 1_000L + 30 * minute)

        assertEquals(30 * minute, gate.msDaChoiHomNay(now + 30 * minute, 1_000L + 30 * minute))
        assertEquals(45 * minute, gate.msDangGiu(now + 30 * minute, 1_000L + 30 * minute))

        // Choi het ca phien: 45 phut kiem duoc cong 30 phut ba cho.
        assertEquals(EndReason.RAN_OUT, gate.tick(now + 76 * minute, 1_000L + 76 * minute))
        assertEquals(75 * minute, gate.msDaChoiHomNay(now + 80 * minute, 1_000L + 80 * minute))
    }

    @Test
    fun phut_bi_bot_hay_bi_khoa_khong_tinh_la_da_choi() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)

        // Ba bot 20 phut o phut thu 10, roi khoa may o phut thu 12.
        gate.extend(-20, now + 10 * minute, nowElapsed = 1_000L + 10 * minute)
        gate.endSession(EndReason.PARENT_REVOKED, now + 12 * minute, 1_000L + 12 * minute)

        assertEquals(12 * minute, gate.msDaChoiHomNay(now + 13 * minute, 1_000L + 13 * minute))
        assertEquals(0L, gate.msDangGiu(now + 13 * minute, 1_000L + 13 * minute))
    }

    @Test
    fun het_gio_thi_da_choi_bang_ca_phien_va_hom_sau_ve_khong() {
        val now = at(19, 0)
        gate.approve(now, wantedMinutes = 30)
        gate.start(now, nowElapsed = 1_000L)

        // Vong dem 30 giay mot lan nen phat hien het gio tre mot chut. Phan tre do khong
        // phai la choi: app da khoa tu luc het gio.
        gate.tick(now + 30 * minute + 25_000L, 1_000L + 30 * minute + 25_000L)
        assertEquals(30 * minute, gate.msDaChoiHomNay(now + 31 * minute, 1_000L + 31 * minute))

        assertEquals(0L, gate.msDaChoiHomNay(now + 24 * 60 * minute, 1_000L + 24 * 60 * minute))
    }

    @Test
    fun toi_gio_chot_thi_khong_dem_qua_gio_chot() {
        // Bat dau 20:30 thi chi duoc 30 phut. Ba cho them 30 phut, phien van dung o 21:00.
        val now = at(20, 30)
        gate.approve(now, wantedMinutes = 60)
        gate.start(now, nowElapsed = 1_000L)
        gate.extend(30, now + minute, nowElapsed = 1_000L + minute)

        val reason = gate.tick(at(21, 0) + 20_000L, 1_000L + 30 * minute + 20_000L)
        assertEquals(EndReason.HARD_STOP, reason)
        assertEquals(30 * minute, gate.msDaChoiHomNay(at(21, 5), 1_000L + 35 * minute))
    }

    @Test
    fun phien_cua_ban_app_cu_khoi_dong_lai_thi_doan_da_choi_dem_bang_dong_ho_tuong() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 10 * minute)
        // Ban app truoc 28/12/2026 khong ghi nhip.
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences("nhip_phien", 0).edit().clear().commit()

        assertNull(gate.tick(now + 20 * minute, nowElapsed = minute))
        assertEquals(40, gate.pausedMinutes())
        assertEquals(20 * minute, gate.msDaChoiHomNay(now + 21 * minute, 2 * minute))
    }

    @Test
    fun phien_toi_qua_cat_luc_sang_khong_tinh_vao_hom_nay() {
        // Choi luc 20:50 thi het pin, sang hom sau 7:00 mo may moi cat phien vi reboot.
        val now = at(20, 50)
        gate.approve(now)
        gate.start(now, nowElapsed = 10 * minute)
        val sang = at(7, 0) + 24 * 60 * minute

        assertEquals(EndReason.REBOOT, gate.tick(sang, nowElapsed = minute))
        assertEquals(0L, gate.msDaChoiHomNay(sang + minute, 2 * minute))
    }

    @Test
    fun so_gui_dien_thoai_dung_yen_suot_mot_doan() {
        // Hai so nay nam trong ban trang thai day len Firestore. Doi moi giay thi DongBo
        // khong bo duoc luot ghi nao, nen doan dang chay de ben dien thoai tu cong.
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        assertEquals(0L, gate.msDaChoiDaGom(now + 10 * minute))
        assertEquals(now, gate.doanChoiTu(now + 10 * minute))
        assertEquals(now, gate.doanChoiTu(now + 20 * minute))

        gate.pause(now = now + 20 * minute, nowElapsed = 1_000L + 20 * minute)
        assertEquals(20 * minute, gate.msDaChoiDaGom(now + 25 * minute))
        assertEquals(0L, gate.doanChoiTu(now + 25 * minute))

        gate.resume(now + 30 * minute, nowElapsed = 1_000L + 30 * minute)
        assertEquals(now + 30 * minute, gate.doanChoiTu(now + 35 * minute))
        assertEquals(20 * minute, gate.msDaChoiDaGom(now + 35 * minute))
    }

    @Test
    fun kiem_45_ba_cho_30_thi_thanh_ngay_ghi_75_tren_tran_cong_30() {
        // Vi du Ba Huy dua ngay 1/10/2026: kiem 45 phut, ba cho 30 phut, tran ngay + 30
        // (luc do tran ngay 215, tu 2/10/2026 la 245).
        val now = at(15, 0)
        gate.approve(now, wantedMinutes = 45)
        gate.approve(now, wantedMinutes = 30, useQuota = false)

        val truoc = ThanhNgay.so(gate, now, 1_000L)
        assertEquals(0, truoc.daChoi)
        assertEquals(75, truoc.con)
        assertEquals(75, truoc.duoc)
        assertEquals(LuatCongGio.TRAN_NGAY + 30, truoc.tong)

        // Choi 30 phut: so duoc choi va ca thanh dung yen, chi doi cho giua hai khuc.
        gate.start(now, nowElapsed = 1_000L)
        val sau = ThanhNgay.so(gate, now + 30 * minute, 1_000L + 30 * minute)
        assertEquals(30, sau.daChoi)
        assertEquals(45, sau.con)
        assertEquals(75, sau.duoc)
        assertEquals(LuatCongGio.TRAN_NGAY + 30, sau.tong)
    }

    @Test
    fun tam_dung_tay_roi_bat_man_hinh_thi_van_giu() {
        // Loi truoc 1/10/2026, thu tren may ao: con bam Tam dung de giu gio, tat man hinh 5
        // giay roi bat lai la phien chay tiep. Tat lau hay tat mot chut cung vay: nghi giu
        // chi chay khi co nguoi bam Choi tiep.
        val now = at(15, 0)
        gate.approve(now, wantedMinutes = 45)
        gate.start(now, nowElapsed = 1_000L)
        assertEquals(35, gate.pause(now = now + 10 * minute, nowElapsed = 1_000L + 10 * minute))
        assertFalse(gate.dungViTatManHinh())

        for (tat in listOf(5_000L, 20 * minute)) {
            assertEquals(
                SangLai.VAN_GIU,
                gate.manHinhSangLai(tat, minute, now + 30 * minute, 1_000L + 30 * minute)
            )
        }
        assertEquals(GateState.PAUSED, gate.state)
        assertEquals(35 * minute, gate.pausedMs())
    }

    @Test
    fun vong_dem_tu_dung_vi_tat_man_hinh_thi_bat_len_chay_tiep() {
        // Truong hop nhanh nay sinh ra de lo: man hinh tat tu phut 10, vong dem thay o phut
        // 11 thi dung phien va tra lai mot phut tat. Bat man hinh o phut 30 thi chay tiep du 35.
        val now = at(15, 0)
        gate.approve(now, wantedMinutes = 45)
        gate.start(now, nowElapsed = 1_000L)
        assertEquals(
            35,
            gate.pause(minute, now + 11 * minute, 1_000L + 11 * minute, viTatManHinh = true)
        )
        assertTrue(gate.dungViTatManHinh())

        val sang = now + 30 * minute
        assertEquals(SangLai.CHAY_TIEP, gate.manHinhSangLai(19 * minute, minute, sang, 1_000L + 30 * minute))
        assertEquals(GateState.ACTIVE, gate.state)
        assertEquals(35 * minute, gate.remainingMs(sang, 1_000L + 30 * minute))
        assertFalse(gate.dungViTatManHinh())
    }

    @Test
    fun dang_tu_dung_ma_co_lenh_tam_dung_thi_thanh_nghi_giu() {
        // Canh hay gap nhat ngoai doi: ba giao viec nha, toi gio buong may di hoc, hay Ba Huy
        // go /dung dung luc tablet dang nam tat man hinh. Phien da do vong dem tu dung, nen
        // truoc 1/10/2026 pause() tra null, khong doi gi, va bat man hinh len la chay lai.
        val now = at(15, 0)
        gate.approve(now, wantedMinutes = 45)
        gate.start(now, nowElapsed = 1_000L)
        gate.pause(minute, now + 11 * minute, 1_000L + 11 * minute, viTatManHinh = true)

        // Tra so phut dang giu nhu mot lan tam dung moi: lenh DUNG dap "Da tam dung, giu 35
        // phut", tin "Toi gio di hoc" gui dung mot lan.
        assertEquals(35, gate.pause(now = now + 15 * minute, nowElapsed = 1_000L + 15 * minute))
        assertFalse(gate.dungViTatManHinh())
        assertEquals(35 * minute, gate.pausedMs())
        // Goi lai thi khong doi gi nua: catGioChoiDangCo goi moi giay ma khong gui them tin.
        assertNull(gate.pause(now = now + 16 * minute, nowElapsed = 1_000L + 16 * minute))

        assertEquals(
            SangLai.VAN_GIU,
            gate.manHinhSangLai(20 * minute, minute, now + 31 * minute, 1_000L + 31 * minute)
        )
        assertEquals(GateState.PAUSED, gate.state)
        assertEquals(35 * minute, gate.pausedMs())
    }

    @Test
    fun moi_lan_tam_dung_ghi_lai_loai_nghi() {
        // Co chi duoc doc khi dang nghi va lan tam dung nao cung ghi lai, nen khong phai xoa
        // o resume hay endSession. Chieu nay: vong dem gap phien dang nghi giu thi khong doi
        // no thanh tu dung.
        val now = at(15, 0)
        gate.approve(now, wantedMinutes = 45)
        gate.start(now, nowElapsed = 1_000L)
        gate.pause(now = now + 5 * minute, nowElapsed = 1_000L + 5 * minute)
        assertNull(gate.pause(minute, now + 6 * minute, 1_000L + 6 * minute, viTatManHinh = true))
        assertFalse(gate.dungViTatManHinh())

        // Chieu kia: nghi giu, con bam Choi tiep, roi vong dem tu dung thi bat man hinh len
        // van chay tiep.
        assertEquals(40, gate.resume(now + 10 * minute, nowElapsed = 1_000L + 10 * minute))
        assertEquals(30, gate.pause(minute, now + 21 * minute, 1_000L + 21 * minute, viTatManHinh = true))
        assertTrue(gate.dungViTatManHinh())
        assertEquals(
            SangLai.CHAY_TIEP,
            gate.manHinhSangLai(4 * minute, minute, now + 25 * minute, 1_000L + 25 * minute)
        )
        assertEquals(30 * minute, gate.remainingMs(now + 25 * minute, 1_000L + 25 * minute))
    }

    @Test
    fun tien_trinh_bi_dong_bang_thi_bat_man_hinh_tra_lai_khoang_tat() {
        // Nhanh cu giu nguyen: vong dem khong chay duoc trong luc man hinh tat (HyperOS dong
        // bang tien trinh) nen phien van ACTIVE. Bat man hinh len thi tra lai khoang tat roi
        // chay tiep. Tat duoi nguong thi coi nhu van dang choi, khong co phien thi thoi.
        val now = at(15, 0)
        assertEquals(SangLai.KHONG_DOI, gate.manHinhSangLai(20 * minute, minute, now, 1_000L))

        gate.approve(now, wantedMinutes = 45)
        gate.start(now, nowElapsed = 1_000L)
        assertEquals(
            SangLai.KHONG_DOI,
            gate.manHinhSangLai(30_000L, minute, now + 5 * minute, 1_000L + 5 * minute)
        )
        assertEquals(40 * minute, gate.remainingMs(now + 5 * minute, 1_000L + 5 * minute))

        // Man hinh tat tu phut 10 den phut 20: con 25, tra lai 10.
        val sang = now + 20 * minute
        assertEquals(SangLai.TRA_LAI, gate.manHinhSangLai(10 * minute, minute, sang, 1_000L + 20 * minute))
        assertEquals(GateState.ACTIVE, gate.state)
        assertEquals(35 * minute, gate.remainingMs(sang, 1_000L + 20 * minute))
        assertEquals(10 * minute, gate.msDaChoiHomNay(sang, 1_000L + 20 * minute))
    }

    // --- doi phut sang Netflix tren laptop (7/10/2026), xem GateStore.doiPhut ---

    @Test
    fun doi_phut_tu_phieu_chua_bat_dau_thi_phieu_con_lai_phan_du() {
        val now = at(19, 0)
        gate.approve(now, wantedMinutes = 60)
        assertEquals(60, gate.phutDoiDuoc(now, 1_000L))

        assertEquals(10, gate.doiPhut(10, now = now, nowElapsed = 1_000L))
        assertEquals(GateState.GRANTED, gate.state)
        assertEquals(50, gate.grantedMinutes)
    }

    @Test
    fun doi_het_phieu_chua_bat_dau_thi_khoa_lai() {
        val now = at(19, 0)
        gate.approve(now, wantedMinutes = 45)

        assertEquals(45, gate.doiPhut(45, het = true, now = now, nowElapsed = 1_000L))
        assertEquals(GateState.LOCKED, gate.state)
        assertEquals(0, gate.phutDoiDuoc(now, 1_000L))
    }

    @Test
    fun doi_nhieu_hon_dang_giu_thi_chi_lay_phan_dang_giu() {
        val now = at(19, 0)
        gate.approve(now, wantedMinutes = 20)

        assertEquals(20, gate.doiPhut(30, now = now, nowElapsed = 1_000L))
        assertEquals(GateState.LOCKED, gate.state)
    }

    @Test
    fun doi_phut_luc_dang_choi_thi_dong_ho_rut_ngan() {
        val now = at(19, 0)
        gate.approve(now, wantedMinutes = 30)
        gate.start(now, 1_000L)
        val sau = now + 5 * minute
        val sauE = 1_000L + 5 * minute
        assertEquals(25, gate.phutDoiDuoc(sau, sauE))

        assertEquals(10, gate.doiPhut(10, now = sau, nowElapsed = sauE))
        assertEquals(GateState.ACTIVE, gate.state)
        assertEquals(15 * minute, gate.remainingMs(sau, sauE))
    }

    @Test
    fun doi_phut_luc_tam_dung_thi_tru_vao_phan_dang_giu() {
        val now = at(19, 0)
        gate.approve(now, wantedMinutes = 30)
        gate.start(now, 1_000L)
        gate.pause(now = now, nowElapsed = 1_000L)
        assertEquals(GateState.PAUSED, gate.state)

        assertEquals(15, gate.doiPhut(15, now = now, nowElapsed = 1_000L))
        assertEquals(GateState.PAUSED, gate.state)
        assertEquals(15, gate.pausedMinutes())
    }

    @Test
    fun khong_co_phieu_thi_khong_doi_duoc_gi() {
        val now = at(19, 0)
        assertEquals(0, gate.doiPhut(10, now = now, nowElapsed = 1_000L))
        assertEquals(GateState.LOCKED, gate.state)
    }

    // ------------------------------------------------- bot gio (anh Huy chot 8/10/2026)
    //
    // Bot gio co che giong cho them: dang choi, dang tam dung hay con phieu chua bat dau deu
    // bot duoc; khong giu phut nao thi khong lam gi. Xem [GateStore.bot].

    @Test
    fun bot_luc_dang_choi_tru_vao_phien_dang_chay() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)

        // Choi duoc 1 phut thi con 59, bot 20 con 39.
        assertEquals(39, gate.bot(20, now + minute, nowElapsed = 1_000L + minute))
        assertEquals(GateState.ACTIVE, gate.state)
    }

    @Test
    fun bot_luc_tam_dung_tru_vao_phan_dang_giu_va_van_tam_dung() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        gate.pause(now = now + 10 * minute, nowElapsed = 1_000L + 10 * minute)

        assertEquals(30, gate.bot(20, now + 11 * minute, nowElapsed = 1_000L + 11 * minute))
        assertEquals(GateState.PAUSED, gate.state)
        assertEquals(30, gate.pausedMinutes())
        // Choi tiep thi chay dung 30 phut con lai.
        assertEquals(30, gate.resume(now + 12 * minute, nowElapsed = 1_000L + 12 * minute))
    }

    @Test
    fun bot_het_phan_tam_dung_thi_khoa() {
        val now = at(19, 0)
        gate.approve(now)
        gate.start(now, nowElapsed = 1_000L)
        gate.pause(now = now + 10 * minute, nowElapsed = 1_000L + 10 * minute)

        assertEquals(0, gate.bot(60, now + 11 * minute, nowElapsed = 1_000L + 11 * minute))
        assertEquals(GateState.LOCKED, gate.state)
        assertEquals(0, gate.pausedMinutes())
    }

    @Test
    fun bot_luc_co_phieu_chua_bat_dau_tru_vao_phieu() {
        val now = at(19, 0)
        gate.approve(now)

        assertEquals(45, gate.bot(15, now))
        assertEquals(GateState.GRANTED, gate.state)
        assertEquals(45, gate.grantedMinutes)
        // Bam Bat dau thi phien dai dung phan con lai cua phieu.
        assertEquals(45, gate.start(now + minute, nowElapsed = 1_000L))
    }

    @Test
    fun bot_het_phieu_thi_mat_phieu() {
        val now = at(19, 0)
        gate.approve(now)

        assertEquals(0, gate.bot(90, now))
        assertEquals(GateState.LOCKED, gate.state)
        assertEquals(0, gate.grantedMinutes)
    }

    @Test
    fun bot_luc_khong_giu_phut_nao_thi_khong_lam_gi() {
        assertNull(gate.bot(15, at(19, 0)))
        assertEquals(GateState.LOCKED, gate.state)
    }

    @Test
    fun cho_30_roi_bot_30_thi_van_la_khong_phut() {
        // Vi du anh Huy dua ngay 8/10/2026: tablet tat, hai lenh toi tre mot luc. DongBo lam
        // dung thu tu bam, nen cho truoc bot sau thi Le Hoa khong duoc phut nao.
        val now = at(19, 0)
        gate.approve(now, wantedMinutes = 30, useQuota = false)

        assertEquals(0, gate.bot(30, now))
        assertEquals(GateState.LOCKED, gate.state)
        assertEquals(0, gate.grantedMinutes)
    }
}
