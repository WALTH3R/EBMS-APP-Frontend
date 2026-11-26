package edu.final_year.webmmobile.ui.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** Null on encode failure - never worth crashing a screen render over a QR code. */
fun generateQrCodeBitmap(content: String, sizeDots: Int = 240): Bitmap? {
    val matrix = try {
        QRCodeWriter().encode(
            content,
            BarcodeFormat.QR_CODE,
            0,
            0,
            mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 1)
        )
    } catch (e: Exception) {
        return null
    }

    val moduleCount = matrix.width
    val scale = (sizeDots / moduleCount).coerceAtLeast(1)
    val renderedSize = moduleCount * scale

    val bitmap = Bitmap.createBitmap(renderedSize, renderedSize, Bitmap.Config.ARGB_8888)
    for (mx in 0 until moduleCount) {
        for (my in 0 until moduleCount) {
            val color = if (matrix.get(mx, my)) Color.BLACK else Color.WHITE
            for (px in 0 until scale) {
                for (py in 0 until scale) {
                    bitmap.setPixel(mx * scale + px, my * scale + py, color)
                }
            }
        }
    }
    return bitmap
}
