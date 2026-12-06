package com.example.ui.common

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.Siswa
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

object QrCodeUtils {

    private const val PREFIX = "MTS_SISWA:"

    /**
     * Memformat data QR unik siswa.
     */
    fun encodeStudentQrContent(siswa: Siswa): String {
        val targetId = siswa.id.ifBlank { siswa.nis }
        return "$PREFIX$targetId"
    }

    /**
     * Mengekstrak ID / NIS siswa dari hasil scan QR.
     */
    fun decodeStudentQrContent(rawScannedCode: String): String {
        val trimmed = rawScannedCode.trim()
        return if (trimmed.startsWith(PREFIX)) {
            trimmed.removePrefix(PREFIX)
        } else {
            trimmed
        }
    }

    /**
     * Meng-generate [Bitmap] QR Code menggunakan ZXing.
     */
    fun generateQrCodeBitmap(content: String, sizePx: Int = 512): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val qrCodeWriter = QRCodeWriter()
            val bitMatrix = qrCodeWriter.encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
            bitmap
        } catch (e: Exception) {
            null
        }
    }
}
