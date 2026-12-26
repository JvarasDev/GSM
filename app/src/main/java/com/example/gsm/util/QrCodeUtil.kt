package com.example.gsm.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

/**
 * Generador estilizado de códigos QR (módulos redondeados + corrección de errores Q + marca central GSM)
 * y exportación de credencial limpia en PNG para compartir por WhatsApp / correo.
 */
object QrCodeUtil {

    private const val GSM_BLUE = 0xFF0066FF.toInt()
    private const val DARK_INK = 0xFF1C1C1E.toInt()
    private const val MUTED_INK = 0xFF636366.toInt()

    fun generarQrBitmap(contenido: String, ancho: Int = 512, alto: Int = 512): Bitmap? {
        return try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.Q,
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(contenido, BarcodeFormat.QR_CODE, 0, 0, hints)
            val size = minOf(ancho, alto)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)

            val cols = matrix.width
            val rows = matrix.height
            val cellSize = size.toFloat() / maxOf(cols, rows).toFloat()
            val radius = cellSize * 0.34f
            val inset = cellSize * 0.06f

            val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = DARK_INK
                style = Paint.Style.FILL
            }

            // Oculta una pequeña zona central (segura bajo nivel Q: 25% corrección) para el sello GSM
            val cx = cols / 2f
            val cy = rows / 2f
            val logoRadioCeldas = maxOf(cols, rows) * 0.13f

            val rect = RectF()
            for (y in 0 until rows) {
                for (x in 0 until cols) {
                    if (!matrix.get(x, y)) continue
                    val distX = kotlin.math.abs(x + 0.5f - cx)
                    val distY = kotlin.math.abs(y + 0.5f - cy)
                    if (distX < logoRadioCeldas && distY < logoRadioCeldas) continue

                    rect.set(
                        x * cellSize + inset,
                        y * cellSize + inset,
                        (x + 1) * cellSize - inset,
                        (y + 1) * cellSize - inset
                    )
                    canvas.drawRoundRect(rect, radius, radius, inkPaint)
                }
            }

            // Sello central limpio de marca GSM
            val centerX = size / 2f
            val centerY = size / 2f
            val badgeHalf = size * 0.115f
            val badgeRect = RectF(
                centerX - badgeHalf,
                centerY - badgeHalf,
                centerX + badgeHalf,
                centerY + badgeHalf
            )
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GSM_BLUE }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = badgeHalf * 0.72f
            }
            canvas.drawRoundRect(
                RectF(badgeRect.left - 6f, badgeRect.top - 6f, badgeRect.right + 6f, badgeRect.bottom + 6f),
                badgeHalf * 0.42f,
                badgeHalf * 0.42f,
                haloPaint
            )
            canvas.drawRoundRect(badgeRect, badgeHalf * 0.36f, badgeHalf * 0.36f, badgePaint)
            val textY = centerY - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText("GSM", centerX, textY, textPaint)

            bitmap
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Genera una credencial PNG lista para compartir con encabezado GSM, QR redondeado, código y título.
     */
    fun generarPaseCompartirBitmap(
        codigo: String,
        titulo: String? = null,
        referencia: String? = null
    ): Bitmap? {
        val qr = generarQrBitmap(codigo, 460, 460) ?: return null
        val width = 620
        val height = if (!titulo.isNullOrBlank() || !referencia.isNullOrBlank()) 760 else 660
        val card = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(card)
        canvas.drawColor(0xFFF2F2F7.toInt())

        val cardRect = RectF(28f, 28f, width - 28f, height - 28f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(cardRect, 36f, 36f, cardPaint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = GSM_BLUE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 24f
            letterSpacing = 0.08f
        }
        canvas.drawText("GSM SERVICE PASS", width / 2f, 92f, headerPaint)

        val qrLeft = (width - qr.width) / 2f
        canvas.drawBitmap(qr, qrLeft, 122f, null)

        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DARK_INK
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 32f
        }
        canvas.drawText(codigo, width / 2f, 622f, codePaint)

        if (!titulo.isNullOrBlank()) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = MUTED_INK
                textAlign = Paint.Align.CENTER
                textSize = 22f
            }
            val linea = titulo.take(36) + if (titulo.length > 36) "…" else ""
            canvas.drawText(linea, width / 2f, 666f, subPaint)
        }
        if (!referencia.isNullOrBlank()) {
            val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = GSM_BLUE
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = 20f
            }
            val lineaRef = "Ref: ${referencia.take(34)}"
            canvas.drawText(lineaRef, width / 2f, 704f, refPaint)
        }
        return card
    }

    /**
     * Comparte la credencial QR como imagen PNG junto con el texto estructurado por WhatsApp / Apps.
     */
    fun compartirQrConTexto(
        context: Context,
        codigo: String,
        texto: String,
        tituloChooser: String = "Compartir Pase QR por WhatsApp",
        tituloTicket: String? = null,
        referenciaTicket: String? = null
    ) {
        try {
            val bitmap = generarPaseCompartirBitmap(codigo, tituloTicket, referenciaTicket)
                ?: generarQrBitmap(codigo, 512, 512)
            if (bitmap != null) {
                val carpetaImagenes = File(context.cacheDir, "images").apply { mkdirs() }
                val archivoImagen = File(carpetaImagenes, "qr_$codigo.png")
                FileOutputStream(archivoImagen).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                    stream.flush()
                }

                val uriContenido = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    archivoImagen
                )

                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uriContenido)
                    putExtra(Intent.EXTRA_TEXT, texto)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                context.startActivity(Intent.createChooser(intent, tituloChooser))
                return
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val intentTexto = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, texto)
        }
        context.startActivity(Intent.createChooser(intentTexto, tituloChooser))
    }
}
