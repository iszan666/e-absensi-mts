package com.example.ui.admin

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.Siswa
import com.example.ui.common.QrCodeUtils
import java.io.File
import java.io.FileOutputStream

/**
 * Merender kartu pelajar siswa siap cetak sebagai [Bitmap] menggunakan Canvas Android.
 * Berisi: Logo MTs, header sekolah, nama siswa, badge kelas, dan Kode QR.
 */
private fun buildPrintableCardBitmap(
    context: Context,
    siswaNama: String,
    kelasLabel: String,
    qrBitmap: Bitmap
): Bitmap {
    val cardWidth = 900
    val cardHeight = 1200
    val padding = 60f

    val result = Bitmap.createBitmap(cardWidth, cardHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)

    // Latar belakang putih + border tipis
    canvas.drawColor(android.graphics.Color.WHITE)
    val borderPaint = android.graphics.Paint().apply {
        color = android.graphics.Color.parseColor("#E0E0E0")
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
    }
    canvas.drawRoundRect(2f, 2f, cardWidth - 2f, cardHeight - 2f, 40f, 40f, borderPaint)

    // Header strip hijau madrasah
    val headerPaint = android.graphics.Paint().apply {
        color = android.graphics.Color.parseColor("#07422C")
        isAntiAlias = true
    }
    canvas.drawRoundRect(0f, 0f, cardWidth.toFloat(), 230f, 40f, 40f, headerPaint)
    canvas.drawRect(0f, 190f, cardWidth.toFloat(), 230f, headerPaint)

    // Logo MTs (dari resource drawable)
    val logoDrawable = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.logo_mts)
    if (logoDrawable != null) {
        val logoSize = 150
        val cx = padding.toInt()
        val cy = ((230 - logoSize) / 2).toInt()
        logoDrawable.setBounds(cx, cy, cx + logoSize, cy + logoSize)
        logoDrawable.draw(canvas)
    }

    // Judul sekolah & subjudul di header
    val titlePaint = android.graphics.Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 52f
        isFakeBoldText = true
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        isAntiAlias = true
    }
    val subtitlePaint = android.graphics.Paint().apply {
        color = android.graphics.Color.parseColor("#CDE8D8")
        textSize = 34f
        isAntiAlias = true
    }
    val textX = padding + 150 + 30
    canvas.drawText("MTs AL-HIKMAH", textX.toFloat(), 115f, titlePaint)
    canvas.drawText("KARTU ABSENSI SISWA", textX.toFloat(), 170f, subtitlePaint)

    // Nama siswa (tengah, auto-wrap jadi maksimal 2 baris)
    val namePaint = android.graphics.Paint().apply {
        color = android.graphics.Color.BLACK
        textSize = 62f
        isFakeBoldText = true
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        textAlign = android.graphics.Paint.Align.CENTER
        isAntiAlias = true
    }
    var nameY = 360f
    val maxNameWidth = cardWidth - padding * 2
    val words = siswaNama.split(" ")
    val lines = mutableListOf<String>()
    var currentLine = StringBuilder()
    for (word in words) {
        val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
        if (namePaint.measureText(testLine) <= maxNameWidth) {
            currentLine = StringBuilder(testLine)
        } else {
            if (currentLine.isNotEmpty()) lines.add(currentLine.toString())
            currentLine = StringBuilder(word)
        }
    }
    if (currentLine.isNotEmpty()) lines.add(currentLine.toString())
    val displayLines = if (lines.size > 2) listOf(lines[0], lines.drop(1).joinToString(" ")) else lines
    displayLines.forEach { line ->
        canvas.drawText(line, cardWidth / 2f, nameY, namePaint)
        nameY += 72f
    }

    // Badge kelas (pil hijau muda, tengah)
    val badgePaint = android.graphics.Paint().apply {
        color = android.graphics.Color.parseColor("#D1FAE5")
        isAntiAlias = true
    }
    val badgeTextPaint = android.graphics.Paint().apply {
        color = android.graphics.Color.parseColor("#07422C")
        textSize = 40f
        isFakeBoldText = true
        textAlign = android.graphics.Paint.Align.CENTER
        isAntiAlias = true
    }
    val badgeTextW = badgeTextPaint.measureText(kelasLabel) + 80f
    val badgeH = 76f
    val badgeLeft = (cardWidth - badgeTextW) / 2f
    val badgeTop = nameY + 10f
    canvas.drawRoundRect(badgeLeft, badgeTop, badgeLeft + badgeTextW, badgeTop + badgeH, 38f, 38f, badgePaint)
    canvas.drawText(kelasLabel, cardWidth / 2f, badgeTop + 50f, badgeTextPaint)

    // Kotak QR (tengah, dengan border abu-abu)
    val qrBoxSize = 560
    val qrBoxLeft = (cardWidth - qrBoxSize) / 2f
    val qrBoxTop = badgeTop + badgeH + 60f
    val qrFramePaint = android.graphics.Paint().apply {
        color = android.graphics.Color.parseColor("#EEEEEE")
        style = android.graphics.Paint.Style.FILL_AND_STROKE
        isAntiAlias = true
    }
    canvas.drawRoundRect(qrBoxLeft, qrBoxTop, qrBoxLeft + qrBoxSize, qrBoxTop + qrBoxSize, 32f, 32f, qrFramePaint)

    val qrInnerPadding = 40
    canvas.drawBitmap(
        qrBitmap,
        null,
        android.graphics.RectF(
            qrBoxLeft + qrInnerPadding,
            qrBoxTop + qrInnerPadding,
            qrBoxLeft + qrBoxSize - qrInnerPadding,
            qrBoxTop + qrBoxSize - qrInnerPadding
        ),
        null
    )

    return result
}

@Composable
fun LihatKartuQrDialog(
    siswa: Siswa,
    namaKelas: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val qrCodeContent = remember(siswa) { QrCodeUtils.encodeStudentQrContent(siswa) }
    val qrBitmap = remember(qrCodeContent) { QrCodeUtils.generateQrCodeBitmap(qrCodeContent, sizePx = 600) }

    fun shareQrCard() {
        if (qrBitmap == null) return
        try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()
            val safeName = siswa.nama.replace(Regex("[^a-zA-Z0-9]"), "_")
            val imageFile = File(exportDir, "Kartu_QR_${safeName}.png")

            val cardBitmap = buildPrintableCardBitmap(
                context = context,
                siswaNama = siswa.nama,
                kelasLabel = namaKelas,
                qrBitmap = qrBitmap
            )

            FileOutputStream(imageFile).use { out ->
                cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Kartu QR Absensi - ${siswa.nama}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Bagikan / Simpan Kartu"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Kartu QR Siswa",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Tampilan Fisik Kartu Pelajar Siswa
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color.LightGray),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Header Kartu: Logo MTs & Nama Sekolah
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_mts),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "MTs AL-HIKMAH",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF07422C)
                                )
                                Text(
                                    text = "KARTU ABSENSI SISWA",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.Gray
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Nama Siswa & Kelas
                        Text(
                            text = siswa.nama,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = Color.Black
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = namaKelas,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Gambar Kode QR
                        if (qrBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .size(200.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, Color.LightGray, RoundedCornerShape(16.dp))
                                    .padding(8.dp)
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Kode QR ${siswa.nama}",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }


                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { shareQrCard() },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Bagikan / Simpan Kartu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

@androidx.compose.ui.tooling.preview.Preview(name = "Layar Kecil (320x640)", widthDp = 320, heightDp = 640)
@androidx.compose.ui.tooling.preview.Preview(name = "Layar Normal", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "Font Scale 1.3", fontScale = 1.3f, showBackground = true)
@Composable
private fun LihatKartuQrDialogPreview() {
    com.example.ui.theme.MyApplicationTheme {
        LihatKartuQrDialog(
            siswa = com.example.data.model.Siswa(id = "1", nama = "Budi Santoso", nis = "2607001"),
            namaKelas = "Kelas 7",
            onDismiss = {}
        )
    }
}
