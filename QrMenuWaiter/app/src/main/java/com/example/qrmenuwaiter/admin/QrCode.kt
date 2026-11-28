package com.example.qrmenuwaiter.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.LayoutInflater
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.qrmenuwaiter.R
import com.example.qrmenuwaiter.data.TableItem
import com.example.qrmenuwaiter.databinding.DialogQrBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream

// Génération des QR codes (bibliothèque ZXing) : le code contient l'adresse de la page client de la table.
object QrCode {
    private val PINE = Color.parseColor("#0D302B")
    private val MUTED = Color.parseColor("#718078")

    fun bitmap(text: String, size: Int): Bitmap {
        val hints = mapOf(EncodeHintType.MARGIN to 1, EncodeHintType.CHARACTER_SET to "UTF-8")
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                pixels[y * size + x] = if (matrix[x, y]) PINE else Color.WHITE
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    // Image prête à imprimer : le QR code + « Table 5 » en dessous.
    fun printable(url: String, title: String, subtitle: String): Bitmap {
        val out = Bitmap.createBitmap(900, 1100, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(bitmap(url, 800), 50f, 50f, null)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PINE
            textSize = 110f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MUTED
            textSize = 42f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(title, 450f, 975f, titlePaint)
        canvas.drawText(subtitle, 450f, 1045f, subtitlePaint)
        return out
    }
}

// Fenêtre « QR code de la table » : aperçu, copie du lien, partage de l'image (impression, WhatsApp, e-mail…).
fun showQrDialog(context: Context, table: TableItem) {
    val b = DialogQrBinding.inflate(LayoutInflater.from(context))
    b.ivQr.setImageBitmap(QrCode.bitmap(table.qrUrl, 720))
    b.tvQrUrl.text = table.qrUrl

    MaterialAlertDialogBuilder(context)
        .setTitle(context.getString(R.string.qr_title_format, table.number))
        .setView(b.root)
        .setPositiveButton(R.string.qr_share) { _, _ -> shareQr(context, table) }
        .setNeutralButton(R.string.qr_copy) { _, _ ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("lien", table.qrUrl))
            Toast.makeText(context, R.string.qr_copied, Toast.LENGTH_SHORT).show()
        }
        .setNegativeButton(R.string.close, null)
        .show()
}

private fun shareQr(context: Context, table: TableItem) {
    val image = QrCode.printable(
        table.qrUrl,
        context.getString(R.string.table_label, table.number),
        context.getString(R.string.qr_print_subtitle)
    )
    val dir = File(context.cacheDir, "qr").apply { mkdirs() }
    val safe = table.number.replace(Regex("[^A-Za-z0-9_-]"), "_")
    val file = File(dir, "table-$safe.png")
    FileOutputStream(file).use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, context.getString(R.string.qr_share)))
}
