package com.example.print

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.local.SuratEntity
import java.io.File
import java.io.FileOutputStream

object SuratPrintHelper {

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842

    fun printLetterPdf(context: Context, letter: SuratEntity) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = "${letter.jenisSurat} - ${letter.namaPemohon}"
        val adapter = SuratPrintDocumentAdapter(context, letter)
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setResolution(PrintAttributes.Resolution("pdf", "pdf", 300, 300))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attributes)
    }

    fun shareLetterPdf(context: Context, letter: SuratEntity): Result<Unit> {
        return try {
            val cacheDir = File(context.cacheDir, "surat_pdf").apply { mkdirs() }
            val safeName = "${letter.jenisSurat}_${letter.namaPemohon}"
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(48)
            val outFile = File(cacheDir, "$safeName.pdf")
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            drawOfficialLetterPage(context, page.canvas, A4_WIDTH, A4_HEIGHT, letter)
            document.finishPage(page)
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
            document.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${letter.jenisSurat} - ${letter.namaPemohon}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, "Bagikan Dokumen Surat PDF")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private class SuratPrintDocumentAdapter(
        private val context: Context,
        private val letter: SuratEntity
    ) : PrintDocumentAdapter() {
        private var pdfDocument: PrintedPdfDocument? = null

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            pdfDocument = PrintedPdfDocument(context, newAttributes)
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("surat_${letter.id}.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val doc = pdfDocument ?: return
            val page = doc.startPage(0)
            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                doc.close()
                pdfDocument = null
                return
            }
            drawOfficialLetterPage(context, page.canvas, page.info.pageWidth, page.info.pageHeight, letter)
            doc.finishPage(page)

            try {
                FileOutputStream(destination.fileDescriptor).use { out ->
                    doc.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            } finally {
                doc.close()
                pdfDocument = null
            }
        }
    }

    fun drawOfficialLetterPage(
        context: Context,
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        letter: SuratEntity
    ) {
        val marginLeft = 56f
        val marginRight = pageWidth - 56f
        val contentWidth = (marginRight - marginLeft).toInt()
        val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val serifRegular = Typeface.create(Typeface.SERIF, Typeface.NORMAL)

        // Official Kabupaten Aceh Besar emblem on top-left of Kop Surat
        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.logo_aceh_besar)
        if (logoBitmap != null) {
            val targetHeight = 58f
            val aspect = logoBitmap.width.toFloat() / logoBitmap.height.coerceAtLeast(1).toFloat()
            val targetWidth = targetHeight * aspect
            val destRect = RectF(
                marginLeft,
                48f,
                marginLeft + targetWidth,
                48f + targetHeight
            )
            val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(logoBitmap, null, destRect, bitmapPaint)
            logoBitmap.recycle()
        } else {
            drawVillageCrest(canvas, marginLeft + 26f, 76f)
        }

        val headerCenterX = (marginLeft + 54f + marginRight) / 2f
        val paintHeaderSmall = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            textSize = 12f
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
        }
        val paintHeaderLarge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            textSize = 15.5f
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
        }
        val paintAddress = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifRegular
            textSize = 9.5f
            color = Color.DKGRAY
            textAlign = Paint.Align.CENTER
        }

        var y = 62f
        canvas.drawText("PEMERINTAH KABUPATEN ACEH BESAR", headerCenterX, y, paintHeaderSmall)
        y += 17f
        canvas.drawText("KECAMATAN LEMBAH SEULAWAH", headerCenterX, y, paintHeaderSmall)
        y += 19f
        canvas.drawText("GAMPONG LON BAROH", headerCenterX, y, paintHeaderLarge)
        y += 15f
        canvas.drawText(
            "Alamat: Jln. Banda Aceh - Medan Km. 53, Lembah Seulawah, Aceh Besar 23952",
            headerCenterX,
            y,
            paintAddress
        )

        // Official double line under Kop Surat
        y += 12f
        val thickLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 2.4f
        }
        val thinLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 0.8f
        }
        canvas.drawLine(marginLeft, y, marginRight, y, thickLine)
        canvas.drawLine(marginLeft, y + 3.5f, marginRight, y + 3.5f, thinLine)

        // Letter Title + Number
        y += 34f
        val centerX = pageWidth / 2f
        val titleText = letter.jenisSurat.uppercase()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            textSize = 13.5f
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
            isUnderlineText = true
        }
        canvas.drawText(titleText, centerX, y, titlePaint)

        y += 17f
        val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifRegular
            textSize = 11f
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Nomor : ${letter.nomorSurat}", centerX, y, numberPaint)

        val bodyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifRegular
            textSize = 11f
            color = Color.BLACK
        }

        // Opening Paragraph
        y += 28f
        val intro = "Keuchik Gampong Lon Baroh Kecamatan Lembah Seulawah Kabupaten Aceh Besar, " +
            "dengan ini menerangkan dengan sebenarnya bahwa :"
        y = drawWrappedParagraph(canvas, intro, marginLeft, y, contentWidth, bodyTextPaint) + 14f

        // Biodata Rows
        val labelX = marginLeft + 24f
        val colonX = marginLeft + 162f
        val valueX = marginLeft + 174f
        val valueWidth = (marginRight - valueX).toInt()

        val rows = listOf(
            "Nama Lengkap" to letter.namaPemohon,
            "NIK" to letter.nikPemohon,
            "No. Kartu Keluarga" to letter.noKkPemohon.ifBlank { "-" },
            "Tempat / Tgl. Lahir" to letter.tempatTanggalLahir,
            "Jenis Kelamin" to letter.jenisKelamin,
            "Agama" to letter.agama,
            "Pekerjaan" to letter.pekerjaan,
            "Dusun" to letter.dusunPemohon,
            "Alamat" to "${letter.alamatPemohon}, Gampong Lon Baroh, Kec. Lembah Seulawah, Kab. Aceh Besar"
        )

        val boldValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            textSize = 11f
            color = Color.BLACK
        }

        rows.forEachIndexed { index, (label, value) ->
            canvas.drawText(label, labelX, y, bodyTextPaint)
            canvas.drawText(":", colonX, y, bodyTextPaint)
            val paintToUse = if (index == 0) boldValuePaint else bodyTextPaint
            val nextY = drawWrappedParagraph(canvas, value, valueX, y - 10f, valueWidth, paintToUse)
            y = maxOf(y + 18f, nextY + 6f)
        }

        y += 10f
        val statement = "Orang tersebut di atas benar merupakan penduduk Gampong Lon Baroh Kecamatan Lembah Seulawah " +
            "Kabupaten Aceh Besar yang tercatat dalam Buku Induk Penduduk Gampong. Surat keterangan/pengantar ini " +
            "diberikan kepada yang bersangkutan untuk keperluan:"
        y = drawWrappedParagraph(canvas, statement, marginLeft, y, contentWidth, bodyTextPaint) + 10f

        // Purpose box highlight
        val purposePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            textSize = 11.5f
            color = Color.BLACK
        }
        y = drawWrappedParagraph(
            canvas,
            "\"${letter.keperluan}\"",
            marginLeft + 16f,
            y,
            contentWidth - 32,
            purposePaint
        ) + 10f

        if (letter.keteranganTambahan.isNotBlank()) {
            y = drawWrappedParagraph(
                canvas,
                "Keterangan: ${letter.keteranganTambahan}",
                marginLeft,
                y,
                contentWidth,
                bodyTextPaint
            ) + 10f
        }

        val closing = "Demikian surat ini dibuat dengan sebenarnya agar dapat dipergunakan sebagaimana mestinya."
        y = drawWrappedParagraph(canvas, closing, marginLeft, y, contentWidth, bodyTextPaint) + 34f

        // Signature Block (Bottom Right)
        val sigCenterX = marginRight - 105f
        val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifRegular
            textSize = 11f
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
        }
        val sigBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            textSize = 11f
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
            isUnderlineText = true
        }

        val sigY = minOf(y, pageHeight - 170f)
        canvas.drawText("Lon Baroh, ${letter.tanggalSurat}", sigCenterX, sigY, sigPaint)
        canvas.drawText(letter.jabatanPejabat, sigCenterX, sigY + 16f, sigPaint)
        canvas.drawText(letter.namaPejabat, sigCenterX, sigY + 86f, sigBoldPaint)

        // Subtle footer metadata
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textSize = 7.5f
            color = Color.GRAY
        }
        canvas.drawText(
            "Dokumen resmi diterbitkan melalui Sistem Kependudukan Gampong Lon Baroh",
            marginLeft,
            pageHeight - 32f,
            footerPaint
        )
    }

    private fun drawWrappedParagraph(
        canvas: Canvas,
        text: String,
        x: Float,
        yTop: Float,
        width: Int,
        paint: TextPaint
    ): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(80))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2.5f, 1.0f)
            .build()
        canvas.save()
        canvas.translate(x, yTop)
        layout.draw(canvas)
        canvas.restore()
        return yTop + layout.height
    }

    private fun drawVillageCrest(canvas: Canvas, cx: Float, cy: Float) {
        val shieldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(11, 80, 59)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val shieldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(242, 247, 244)
            style = Paint.Style.FILL
        }
        val path = Path().apply {
            moveTo(cx, cy - 24f)
            lineTo(cx + 20f, cy - 16f)
            lineTo(cx + 18f, cy + 6f)
            quadTo(cx + 12f, cy + 20f, cx, cy + 25f)
            quadTo(cx - 12f, cy + 20f, cx - 18f, cy + 6f)
            lineTo(cx - 20f, cy - 16f)
            close()
        }
        canvas.drawPath(path, shieldFill)
        canvas.drawPath(path, shieldStroke)

        // Stylized Aceh roof inside shield
        val roofPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(181, 119, 18)
            style = Paint.Style.FILL
        }
        val roof = Path().apply {
            moveTo(cx, cy - 12f)
            lineTo(cx + 12f, cy + 2f)
            lineTo(cx + 7f, cy + 2f)
            lineTo(cx + 7f, cy + 12f)
            lineTo(cx - 7f, cy + 12f)
            lineTo(cx - 7f, cy + 2f)
            lineTo(cx - 12f, cy + 2f)
            close()
        }
        canvas.drawPath(roof, roofPaint)
    }
}
