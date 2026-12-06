package com.example.ui.admin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.GuruQrToken
import com.example.data.model.Pengguna
import com.example.ui.common.QrCodeUtils
import java.io.File
import java.io.FileOutputStream

object KartuQrGuruPdfExporter {

    fun eksporKartuQrGuruPdf(
        context: Context,
        daftarGuru: List<Pengguna>,
        tokenMap: Map<String, String>
    ): File {
        val pdfDocument = PdfDocument()

        // Ukuran A4 standar pada 72 PPI: 595 x 842 poin
        val pageWidth = 595
        val pageHeight = 842

        val marginX = 36f
        val marginY = 36f
        val cols = 2
        val rows = 3
        val cardsPerPage = cols * rows

        val cardWidth = (pageWidth - marginX * 2 - (cols - 1) * 18f) / cols
        val cardHeight = (pageHeight - marginY * 2 - (rows - 1) * 18f) / rows

        val activeGuru = daftarGuru.filter { it.aktif }
        if (activeGuru.isEmpty()) {
            throw IllegalArgumentException("Tidak ada data guru aktif untuk diekspor.")
        }

        val totalPages = (activeGuru.size + cardsPerPage - 1) / cardsPerPage

        val paintBorder = Paint().apply {
            color = android.graphics.Color.parseColor("#E0E0E0")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            isAntiAlias = true
        }

        val paintHeaderBg = Paint().apply {
            color = android.graphics.Color.parseColor("#07422C")
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val paintTitle = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 12f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val paintSubTitle = Paint().apply {
            color = android.graphics.Color.parseColor("#CDE8D8")
            textSize = 8f
            isAntiAlias = true
        }

        val paintName = Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 13f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val paintUsername = Paint().apply {
            color = android.graphics.Color.GRAY
            textSize = 9f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        val logoDrawable = ContextCompat.getDrawable(context, R.drawable.logo_mts)

        for (pageIdx in 0 until totalPages) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIdx + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            // Latar belakang halaman putih
            canvas.drawColor(android.graphics.Color.WHITE)

            val startIndex = pageIdx * cardsPerPage
            val endIndex = minOf(startIndex + cardsPerPage, activeGuru.size)

            for (i in startIndex until endIndex) {
                val guru = activeGuru[i]
                val localIndex = i - startIndex
                val c = localIndex % cols
                val r = localIndex / cols

                val left = marginX + c * (cardWidth + 18f)
                val top = marginY + r * (cardHeight + 18f)
                val right = left + cardWidth
                val bottom = top + cardHeight

                // Bingkai kartu dengan sudut membulat
                canvas.drawRoundRect(RectF(left, top, right, bottom), 12f, 12f, paintBorder)

                // Header strip hijau
                val headerH = 45f
                val headerRect = RectF(left, top, right, top + headerH)
                canvas.drawRoundRect(headerRect, 12f, 12f, paintHeaderBg)
                canvas.drawRect(RectF(left, top + headerH - 10f, right, top + headerH), paintHeaderBg)

                // Logo
                if (logoDrawable != null) {
                    val logoSize = 30
                    val lx = (left + 10).toInt()
                    val ly = (top + (headerH - logoSize) / 2).toInt()
                    logoDrawable.setBounds(lx, ly, lx + logoSize, ly + logoSize)
                    logoDrawable.draw(canvas)
                }

                // Header Text
                val tx = left + 46f
                canvas.drawText("MTs AL-HIKMAH", tx, top + 22f, paintTitle)
                canvas.drawText("KARTU ABSENSI GURU", tx, top + 35f, paintSubTitle)

                // Nama Guru
                val namaDisplay = guru.nama.ifBlank { guru.username }
                canvas.drawText(namaDisplay, left + cardWidth / 2f, top + 68f, paintName)
                canvas.drawText("@${guru.username}", left + cardWidth / 2f, top + 82f, paintUsername)

                // QR Code
                val uid = guru.uid.ifBlank { guru.id }
                val token = tokenMap[uid].orEmpty()
                val payload = "GURU|$uid|$token"
                val qrBitmap = QrCodeUtils.generateQrCodeBitmap(payload, sizePx = 300)

                if (qrBitmap != null) {
                    val qrSize = cardHeight - 100f
                    val qx = left + (cardWidth - qrSize) / 2f
                    val qy = top + 92f
                    val destRect = RectF(qx, qy, qx + qrSize, qy + qrSize)

                    val qrPaint = Paint().apply { isFilterBitmap = true }
                    canvas.drawBitmap(qrBitmap, null, destRect, qrPaint)
                }
            }

            pdfDocument.finishPage(page)
        }

        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists()) exportDir.mkdirs()

        val pdfFile = File(exportDir, "Kartu_QR_Guru_A4.pdf")
        FileOutputStream(pdfFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return pdfFile
    }
}
