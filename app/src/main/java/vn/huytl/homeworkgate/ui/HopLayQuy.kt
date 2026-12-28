package vn.huytl.homeworkgate.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.huytl.homeworkgate.R
import vn.huytl.homeworkgate.data.GateState
import vn.huytl.homeworkgate.data.GateStore
import vn.huytl.homeworkgate.data.QuyGio
import vn.huytl.homeworkgate.databinding.StHopLayQuyBinding
import vn.huytl.homeworkgate.telegram.ApprovalService

/**
 * Hop "Lấy phút từ quỹ" cua Le Hoa, mo tu hang quy trong the gio choi ([HomeActivity], anh Huy
 * chon mau A ngay 28/12/2026).
 *
 * Hai buoc nhu man Xem phim: bam nut de CHON so phut, doc dong xem truoc, roi bam "Lấy N phút".
 * Nut nao cung bam duoc, ke ca khi lon hon so trong quy: luc do dong xem truoc noi quy con bao
 * nhieu va nut Lay tat. Quy, phien choi va gio lay deu xet lai luc bam, xem [QuyGio.lay].
 */
object HopLayQuy {

    private val CAC_NUT = listOf(15, 30, 45, 60)

    /** @param xong goi sau khi da lay, de man chinh ve lai. */
    fun mo(ct: AppCompatActivity, xong: () -> Unit): AlertDialog {
        val b = StHopLayQuyBinding.inflate(LayoutInflater.from(ct))
        val gate = GateStore(ct)
        val hop = MaterialAlertDialogBuilder(ct).setView(b.root).create()

        /** So phut dang chon, null la chua chon. [het] thi so di theo quy. */
        var chon: Int? = null
        var het = false
        var khac = false

        val nutSo = listOf(b.nut15, b.nut30, b.nut45, b.nut60).zip(CAC_NUT)

        fun mau(id: Int) = ContextCompat.getColor(ct, id)

        fun toNut(n: MaterialButton, dangChon: Boolean) {
            n.setBackgroundResource(if (dangChon) R.drawable.nut_bong_xanhla else R.drawable.nut_bong_trang)
            n.setTextColor(mau(if (dangChon) R.color.surface else R.color.ink))
        }

        /** Chon nut co san thi o go so an di, nhung ban phim khong tu dong theo o do. */
        fun banPhim(hien: Boolean) {
            val cua = WindowCompat.getInsetsController(hop.window ?: return, b.oSoPhut)
            if (hien) cua.show(WindowInsetsCompat.Type.ime()) else cua.hide(WindowInsetsCompat.Type.ime())
        }

        fun soLay(): Int? = if (het) QuyGio.so(ct) else chon

        fun ve() {
            val quy = QuyGio.so(ct)
            b.txtQuyCo.text = ct.getString(R.string.quy_hop_loi_dan, quy)
            nutSo.forEach { (n, so) -> toNut(n, !het && !khac && chon == so) }
            toNut(b.nutHet, het)
            toNut(b.nutKhac, khac)
            b.oSoPhut.visibility = if (khac) View.VISIBLE else View.GONE

            val so = soLay()
            val sai = so != null && so > quy
            b.txtXemTruoc.text = when {
                so == null || so <= 0 -> "Con chọn số phút muốn lấy."
                sai -> "Quỹ chỉ còn $quy phút."
                else -> {
                    val dang = (gate.msDangGiu() / 60_000L).toInt()
                    val co = if (dang > 0) "Con đang còn $dang phút, lấy thêm thành ${dang + so} phút."
                    else "Con có $so phút để chơi."
                    "$co Quỹ còn ${quy - so} phút."
                }
            }
            b.txtXemTruoc.setTextColor(mau(if (sai) R.color.alert else R.color.ink))
            b.txtXemTruoc.background.mutate().setTint(mau(if (sai) R.color.alert_soft else R.color.brand_soft))
            val duoc = so != null && so > 0 && !sai
            b.nutLay.isEnabled = duoc
            b.nutLay.text = if (duoc) "Lấy $so phút" else ct.getString(R.string.quy_lay_phut)
        }

        nutSo.forEach { (n, so) ->
            n.setOnClickListener { chon = so; het = false; khac = false; banPhim(hien = false); ve() }
        }
        b.nutHet.setOnClickListener { chon = null; het = true; khac = false; banPhim(hien = false); ve() }
        b.nutKhac.setOnClickListener {
            het = false
            khac = true
            chon = b.oSoPhut.text.toString().toIntOrNull()
            ve()
            b.oSoPhut.requestFocus()
            banPhim(hien = true)
        }
        b.oSoPhut.doAfterTextChanged {
            if (khac) {
                chon = it.toString().toIntOrNull()
                ve()
            }
        }
        b.nutThoi.setOnClickListener { hop.dismiss() }
        b.nutLay.setOnClickListener {
            val so = soLay() ?: return@setOnClickListener
            val kq = QuyGio.lay(ct, so)
            if (kq.cap <= 0) {
                Toast.makeText(ct, kq.loi ?: "Chưa lấy được.", Toast.LENGTH_LONG).show()
                ve()
                return@setOnClickListener
            }
            hop.dismiss()
            ApprovalService.ensureRunning(ct)
            val noi = if (gate.state == GateState.ACTIVE) "Đã cộng thêm ${kq.cap} phút."
            else "Đã lấy ${kq.cap} phút. Bấm Bắt đầu chơi thì đồng hồ mới chạy."
            Toast.makeText(ct, noi, Toast.LENGTH_LONG).show()
            xong()
        }

        ve()
        hop.show()
        // Tablet rong 900dp: hop mac dinh cua Material trai gan het be ngang, sau nut dai ngoang.
        val dp = ct.resources.displayMetrics.density
        val rong = minOf((600 * dp).toInt(), (ct.resources.displayMetrics.widthPixels * 0.94f).toInt())
        hop.window?.setLayout(rong, ViewGroup.LayoutParams.WRAP_CONTENT)
        return hop
    }
}
