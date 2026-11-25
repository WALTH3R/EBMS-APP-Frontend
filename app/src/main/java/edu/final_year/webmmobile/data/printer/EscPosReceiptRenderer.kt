package edu.final_year.webmmobile.data.printer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import edu.final_year.webmmobile.data.remote.dto.ProFormaResponse
import edu.final_year.webmmobile.data.remote.dto.SaleResponse
import edu.final_year.webmmobile.data.remote.dto.appliedDiscount
import edu.final_year.webmmobile.data.remote.dto.clientDisplayName
import java.io.ByteArrayOutputStream
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Draws a sale as a purpose-built receipt bitmap and sends it to the printer as a raster
 * image (GS v 0). Many cheap 58mm printer clones (this app was tested against a generic
 * MP210) only reliably support the raster image command, not ESC/POS text formatting
 * commands like bold/double-size/align — those made the printer beep and refuse to print.
 * Drawing our own bitmap also sidesteps character-set limits, since we're sending pixels,
 * not printer-interpreted text bytes.
 */
object EscPosReceiptRenderer {

    /** 58mm paper, ~203dpi thermal heads: the near-universal printable width for these printers. */
    private const val DOTS_WIDTH = 384
    private const val MONOCHROME_THRESHOLD = 160

    /**
     * Cheap printer clones (the MP210 included) have a tiny onboard buffer. A 256-dot band is
     * ~12KB per GS v 0 command — enough to overrun that buffer and desync the printer into
     * echoing raw image bytes as garbage characters. Smaller bands give it room to keep up.
     */
    private const val MAX_BAND_HEIGHT = 32
    private const val PADDING = 14f
    private const val LINE_GAP = 8f
    private const val HEADER_SIZE = 30f
    private const val TOTAL_SIZE = 34f
    private const val BODY_SIZE = 24f
    private const val SMALL_SIZE = 20f

    private val DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val MONEY_FORMAT = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))

    private val ESC_INIT = byteArrayOf(0x1B, 0x40) // ESC @
    private val LINE_FEEDS = byteArrayOf(0x0A, 0x0A, 0x0A, 0x0A)
    private val PARTIAL_CUT = byteArrayOf(0x1D, 0x56, 0x42, 0x00) // GS V 66 0

    private const val QR_SIZE_DOTS = 220

    private sealed class Row {
        data class Center(val text: String, val bold: Boolean = false, val size: Float = BODY_SIZE) : Row()
        data class Plain(val text: String, val size: Float = BODY_SIZE) : Row()
        data class TwoCol(val left: String, val right: String, val bold: Boolean = false, val size: Float = BODY_SIZE) : Row()
        data class QrCode(val content: String, val sizeDots: Int = QR_SIZE_DOTS) : Row()
        data object Divider : Row()
        data object Spacer : Row()
    }

    fun renderTestPage(dotsWidth: Int = DOTS_WIDTH): ByteArray {
        val rows = listOf(
            Row.Center("WebM POS", bold = true, size = HEADER_SIZE),
            Row.Center("Printer connected", size = BODY_SIZE),
            Row.Divider
        )
        val bitmap = drawReceipt(rows, dotsWidth)
        val out = ByteArrayOutputStream()
        out.write(ESC_INIT)
        writeBitmapInBands(out, bitmap, dotsWidth)
        bitmap.recycle()
        out.write(LINE_FEEDS)
        out.write(PARTIAL_CUT)
        return out.toByteArray()
    }

    fun renderSaleReceipt(
        sale: SaleResponse,
        storeName: String,
        storeNif: String,
        currency: String,
        dotsWidth: Int = DOTS_WIDTH
    ): ByteArray {
        val tvaGroups = sale.items.groupBy { it.tvaRate }.mapValues { (_, items) -> items.sumOf { it.lineTvaAmount } }

        val rows = buildList {
            add(Row.Center(storeName.ifBlank { "Receipt" }, bold = true, size = HEADER_SIZE))
            if (storeNif.isNotBlank()) add(Row.Center("NIF: $storeNif", size = SMALL_SIZE))
            add(Row.Spacer)
            add(Row.Plain("Date: ${formatDate(sale.createdAt)}", size = SMALL_SIZE))
            add(Row.Plain("Client: ${sale.clientDisplayName()}", size = SMALL_SIZE))
            if (!sale.clientNif.isNullOrBlank()) add(Row.Plain("Client NIF: ${sale.clientNif}", size = SMALL_SIZE))
            if (currency.isNotBlank()) add(Row.Plain("Currency: $currency", size = SMALL_SIZE))
            add(Row.Divider)
            sale.items.forEach { item ->
                add(Row.Plain(item.productName, size = BODY_SIZE))
                add(
                    Row.TwoCol(
                        "  ${item.quantity} x ${money(item.unitPrice, currency)} (${pct(item.tvaRate)}%)",
                        money(item.lineTotal, currency),
                        size = SMALL_SIZE
                    )
                )
            }
            add(Row.Divider)
            add(Row.TwoCol("Subtotal", money(sale.subtotal, currency), size = BODY_SIZE))
            if (tvaGroups.size <= 1) {
                val rate = tvaGroups.keys.firstOrNull() ?: 0.0
                add(Row.TwoCol("TVA (${pct(rate)}%)", money(sale.tvaAmount, currency), size = BODY_SIZE))
            } else {
                tvaGroups.toSortedMap().forEach { (rate, amount) ->
                    add(Row.TwoCol("TVA ${pct(rate)}%", money(amount, currency), size = SMALL_SIZE))
                }
                add(Row.TwoCol("TVA total", money(sale.tvaAmount, currency), size = BODY_SIZE))
            }
            add(Row.TwoCol("TOTAL", money(sale.totalAmount, currency), bold = true, size = TOTAL_SIZE))
            val discount = sale.appliedDiscount()
            if (discount != null) {
                add(Row.TwoCol(discount.productName, "-${money(discount.lineTotal, currency)}", size = BODY_SIZE))
                add(
                    Row.TwoCol(
                        "NET TOTAL",
                        money(sale.totalAmount - discount.lineTotal, currency),
                        bold = true,
                        size = TOTAL_SIZE
                    )
                )
            }
            add(Row.Divider)
            add(Row.TwoCol("Payment (${sale.paymentMethod})", money(sale.paymentAmount, currency), size = BODY_SIZE))
            if (!sale.paymentReference.isNullOrBlank()) add(Row.Plain("Ref: ${sale.paymentReference}", size = SMALL_SIZE))
            add(Row.TwoCol("Change due", money(sale.changeDue, currency), size = BODY_SIZE))
            add(Row.Divider)
            when {
                sale.obrSubmitted && !sale.obrInvoiceRegisteredNumber.isNullOrBlank() ->
                    add(Row.Center("OBR Invoice #${sale.obrInvoiceRegisteredNumber}", size = SMALL_SIZE))
                sale.obrSubmitted -> add(Row.Center("OBR: Submitted", size = SMALL_SIZE))
                else -> add(Row.Center("OBR: Not submitted", size = SMALL_SIZE))
            }
            if (!sale.obrElectronicSignature.isNullOrBlank()) {
                add(Row.Spacer)
                add(Row.QrCode(sale.obrElectronicSignature))
                add(Row.Center("Scan to verify", size = SMALL_SIZE))
            }
            add(Row.Center("Thank you!", bold = true, size = TOTAL_SIZE))
        }

        val bitmap = drawReceipt(rows, dotsWidth)
        val out = ByteArrayOutputStream()
        out.write(ESC_INIT)
        writeBitmapInBands(out, bitmap, dotsWidth)
        bitmap.recycle()
        out.write(LINE_FEEDS)
        out.write(PARTIAL_CUT)
        return out.toByteArray()
    }

    fun renderCreditNoteReceipt(
        sale: SaleResponse,
        storeName: String,
        storeNif: String,
        currency: String,
        dotsWidth: Int = DOTS_WIDTH
    ): ByteArray {
        val subtotal = sale.obrCreditNoteSubtotal ?: 0.0
        val tvaAmount = sale.obrCreditNoteTvaAmount ?: 0.0
        val totalAmount = sale.obrCreditNoteTotalAmount ?: 0.0
        val tvaGroups = sale.creditNoteItems.groupBy { it.tvaRate }.mapValues { (_, items) -> items.sumOf { it.lineTvaAmount } }

        val rows = buildList {
            add(Row.Center("FACTURE D'AVOIR", bold = true, size = HEADER_SIZE))
            add(Row.Center("CREDIT NOTE", bold = true, size = TOTAL_SIZE))
            add(Row.Spacer)
            add(Row.Center(storeName.ifBlank { "Receipt" }, bold = true, size = TOTAL_SIZE))
            if (storeNif.isNotBlank()) add(Row.Center("NIF: $storeNif", size = SMALL_SIZE))
            add(Row.Spacer)
            add(Row.Plain("Date: ${formatDate(sale.obrCreditNoteIssuedAt ?: sale.createdAt)}", size = SMALL_SIZE))
            add(Row.Plain("Client: ${sale.clientDisplayName()}", size = SMALL_SIZE))
            if (!sale.clientNif.isNullOrBlank()) add(Row.Plain("Client NIF: ${sale.clientNif}", size = SMALL_SIZE))
            if (!sale.obrInvoiceRegisteredNumber.isNullOrBlank()) {
                add(Row.Plain("Original invoice #${sale.obrInvoiceRegisteredNumber}", size = SMALL_SIZE))
            }
            if (!sale.obrCreditNoteMotif.isNullOrBlank()) add(Row.Plain("Reason: ${sale.obrCreditNoteMotif}", size = SMALL_SIZE))
            if (currency.isNotBlank()) add(Row.Plain("Currency: $currency", size = SMALL_SIZE))
            add(Row.Divider)
            sale.creditNoteItems.forEach { item ->
                add(Row.Plain(item.productName, size = BODY_SIZE))
                add(
                    Row.TwoCol(
                        "  ${item.quantity} x ${money(item.unitPrice, currency)} (${pct(item.tvaRate)}%)",
                        money(item.lineTotal, currency),
                        size = SMALL_SIZE
                    )
                )
            }
            add(Row.Divider)
            add(Row.TwoCol("Subtotal", money(subtotal, currency), size = BODY_SIZE))
            if (tvaGroups.size <= 1) {
                val rate = tvaGroups.keys.firstOrNull() ?: 0.0
                add(Row.TwoCol("TVA (${pct(rate)}%)", money(tvaAmount, currency), size = BODY_SIZE))
            } else {
                tvaGroups.toSortedMap().forEach { (rate, amount) ->
                    add(Row.TwoCol("TVA ${pct(rate)}%", money(amount, currency), size = SMALL_SIZE))
                }
                add(Row.TwoCol("TVA total", money(tvaAmount, currency), size = BODY_SIZE))
            }
            add(Row.TwoCol("TOTAL CREDITED", money(totalAmount, currency), bold = true, size = TOTAL_SIZE))
            add(Row.Divider)
            if (!sale.obrCreditNoteRegisteredNumber.isNullOrBlank()) {
                add(Row.Center("OBR Credit Note #${sale.obrCreditNoteRegisteredNumber}", size = SMALL_SIZE))
            } else {
                add(Row.Center("OBR: Registered", size = SMALL_SIZE))
            }
            if (!sale.obrCreditNoteElectronicSignature.isNullOrBlank()) {
                add(Row.Spacer)
                add(Row.QrCode(sale.obrCreditNoteElectronicSignature))
                add(Row.Center("Scan to verify", size = SMALL_SIZE))
            }
        }

        val bitmap = drawReceipt(rows, dotsWidth)
        val out = ByteArrayOutputStream()
        out.write(ESC_INIT)
        writeBitmapInBands(out, bitmap, dotsWidth)
        bitmap.recycle()
        out.write(LINE_FEEDS)
        out.write(PARTIAL_CUT)
        return out.toByteArray()
    }

    fun renderProFormaReceipt(
        proForma: ProFormaResponse,
        storeName: String,
        storeNif: String,
        currency: String,
        dotsWidth: Int = DOTS_WIDTH
    ): ByteArray {
        val tvaGroups = proForma.items.groupBy { it.tvaRate }.mapValues { (_, items) -> items.sumOf { it.lineTvaAmount } }

        val rows = buildList {
            add(Row.Center("PRO FORMA / QUOTATION", bold = true, size = HEADER_SIZE))
            add(Row.Center("NOT A FISCAL INVOICE", bold = true, size = SMALL_SIZE))
            add(Row.Spacer)
            add(Row.Center(storeName.ifBlank { "Receipt" }, bold = true, size = TOTAL_SIZE))
            if (storeNif.isNotBlank()) add(Row.Center("NIF: $storeNif", size = SMALL_SIZE))
            add(Row.Spacer)
            add(Row.Plain("No: ${proForma.pfNumber}", size = SMALL_SIZE))
            add(Row.Plain("Date: ${formatDate(proForma.issueDate)}", size = SMALL_SIZE))
            add(Row.Plain("Valid until: ${proForma.validUntil}", size = SMALL_SIZE))
            add(Row.Plain("Client: ${proForma.clientDisplayName()}", size = SMALL_SIZE))
            if (!proForma.clientNif.isNullOrBlank()) add(Row.Plain("Client NIF: ${proForma.clientNif}", size = SMALL_SIZE))
            if (currency.isNotBlank()) add(Row.Plain("Currency: $currency", size = SMALL_SIZE))
            add(Row.Divider)
            proForma.items.forEach { item ->
                add(Row.Plain(item.productName, size = BODY_SIZE))
                add(
                    Row.TwoCol(
                        "  ${item.quantity} x ${money(item.unitPrice, currency)} (${pct(item.tvaRate)}%)",
                        money(item.lineTotal, currency),
                        size = SMALL_SIZE
                    )
                )
            }
            add(Row.Divider)
            add(Row.TwoCol("Subtotal", money(proForma.subtotal, currency), size = BODY_SIZE))
            if (tvaGroups.size <= 1) {
                val rate = tvaGroups.keys.firstOrNull() ?: 0.0
                add(Row.TwoCol("TVA (${pct(rate)}%)", money(proForma.tvaAmount, currency), size = BODY_SIZE))
            } else {
                tvaGroups.toSortedMap().forEach { (rate, amount) ->
                    add(Row.TwoCol("TVA ${pct(rate)}%", money(amount, currency), size = SMALL_SIZE))
                }
                add(Row.TwoCol("TVA total", money(proForma.tvaAmount, currency), size = BODY_SIZE))
            }
            add(Row.TwoCol("TOTAL", money(proForma.totalAmount, currency), bold = true, size = TOTAL_SIZE))
            if (!proForma.notes.isNullOrBlank()) {
                add(Row.Divider)
                add(Row.Plain("Notes: ${proForma.notes}", size = SMALL_SIZE))
            }
            add(Row.Divider)
            add(Row.Center("This is a quotation, not a receipt.", size = SMALL_SIZE))
            add(Row.Center("Valid until ${proForma.validUntil}.", size = SMALL_SIZE))
        }

        val bitmap = drawReceipt(rows, dotsWidth)
        val out = ByteArrayOutputStream()
        out.write(ESC_INIT)
        writeBitmapInBands(out, bitmap, dotsWidth)
        bitmap.recycle()
        out.write(LINE_FEEDS)
        out.write(PARTIAL_CUT)
        return out.toByteArray()
    }

    private fun textPaint(size: Float, bold: Boolean, align: Paint.Align): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            textAlign = align
            color = Color.BLACK
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    private fun rowHeight(row: Row): Float = when (row) {
        is Row.Center -> textPaint(row.size, row.bold, Paint.Align.CENTER).fontSpacing + LINE_GAP
        is Row.Plain -> textPaint(row.size, false, Paint.Align.LEFT).fontSpacing + LINE_GAP
        is Row.TwoCol -> textPaint(row.size, row.bold, Paint.Align.LEFT).fontSpacing + LINE_GAP
        is Row.QrCode -> row.sizeDots.toFloat() + LINE_GAP
        Row.Divider -> 14f
        Row.Spacer -> 10f
    }

    private fun drawReceipt(rows: List<Row>, width: Int): Bitmap {
        val contentWidth = width - PADDING * 2
        val totalHeight = (rows.sumOf { rowHeight(it).toDouble() } + PADDING * 2).toInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val dividerPaint = Paint().apply { color = Color.BLACK; strokeWidth = 2f }

        var y = PADDING
        rows.forEach { row ->
            when (row) {
                is Row.Center -> {
                    val paint = textPaint(row.size, row.bold, Paint.Align.CENTER)
                    y -= paint.ascent()
                    canvas.drawText(ellipsize(row.text, paint, contentWidth), width / 2f, y, paint)
                    y += paint.descent() + LINE_GAP
                }
                is Row.Plain -> {
                    val paint = textPaint(row.size, false, Paint.Align.LEFT)
                    y -= paint.ascent()
                    canvas.drawText(ellipsize(row.text, paint, contentWidth), PADDING, y, paint)
                    y += paint.descent() + LINE_GAP
                }
                is Row.TwoCol -> {
                    val paintLeft = textPaint(row.size, row.bold, Paint.Align.LEFT)
                    val paintRight = textPaint(row.size, row.bold, Paint.Align.RIGHT)
                    val rightWidth = paintRight.measureText(row.right)
                    val leftMaxWidth = (contentWidth - rightWidth - 16f).coerceAtLeast(0f)
                    y -= paintLeft.ascent()
                    canvas.drawText(ellipsize(row.left, paintLeft, leftMaxWidth), PADDING, y, paintLeft)
                    canvas.drawText(row.right, width - PADDING, y, paintRight)
                    y += paintLeft.descent() + LINE_GAP
                }
                is Row.QrCode -> {
                    val qr = generateQrBitmap(row.content, row.sizeDots)
                    if (qr != null) {
                        canvas.drawBitmap(qr, (width - qr.width) / 2f, y, null)
                        y += qr.height + LINE_GAP
                        qr.recycle()
                    } else {
                        y += LINE_GAP
                    }
                }
                Row.Divider -> {
                    y += 6f
                    canvas.drawLine(PADDING, y, width - PADDING, y, dividerPaint)
                    y += 8f
                }
                Row.Spacer -> y += 10f
            }
        }

        return bitmap
    }

    /**
     * Renders at an exact integer pixels-per-module scale instead of asking ZXing to stretch
     * the matrix straight to [targetSizeDots]: that stretch rarely divides evenly, so modules
     * end up 1px wider/narrower than their neighbors at semi-random boundaries - fine on screen,
     * but it reads as visual noise once halftoned down to the printer's 1-bit-per-dot raster.
     * Integer-scaling first keeps every module a clean, uniform block of pixels.
     *
     * Null on encode failure (shouldn't happen for a plain alphanumeric signature, but never
     * worth crashing a print job over).
     */
    private fun generateQrBitmap(content: String, targetSizeDots: Int): Bitmap? {
        val matrix = try {
            QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                0,
                0,
                mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 2)
            )
        } catch (e: Exception) {
            return null
        }

        val moduleCount = matrix.width
        val scale = (targetSizeDots / moduleCount).coerceAtLeast(1)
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

    private fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String =
        TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()

    private fun writeBitmapInBands(out: ByteArrayOutputStream, bitmap: Bitmap, dotsWidth: Int) {
        val widthBytes = (dotsWidth + 7) / 8
        var y = 0
        while (y < bitmap.height) {
            val bandHeight = minOf(MAX_BAND_HEIGHT, bitmap.height - y)
            out.write(byteArrayOf(0x1D, 0x76, 0x30, 0x00)) // GS v 0, normal mode
            out.write(littleEndian16(widthBytes))
            out.write(littleEndian16(bandHeight))

            val rowBytes = ByteArray(widthBytes)
            for (row in 0 until bandHeight) {
                rowBytes.fill(0)
                for (x in 0 until dotsWidth) {
                    val pixel = bitmap.getPixel(x, y + row)
                    if (isDark(pixel)) {
                        rowBytes[x / 8] = (rowBytes[x / 8].toInt() or (0x80 shr (x % 8))).toByte()
                    }
                }
                out.write(rowBytes)
            }
            y += bandHeight
        }
    }

    private fun isDark(pixel: Int): Boolean {
        val r = Color.red(pixel)
        val g = Color.green(pixel)
        val b = Color.blue(pixel)
        val luminance = (0.299 * r + 0.587 * g + 0.114 * b)
        return luminance < MONOCHROME_THRESHOLD
    }

    private fun littleEndian16(value: Int): ByteArray =
        byteArrayOf((value and 0xFF).toByte(), ((value shr 8) and 0xFF).toByte())

    private fun money(value: Double, currency: String): String {
        val formatted = MONEY_FORMAT.format(value)
        return if (currency.isBlank()) formatted else "$formatted $currency"
    }

    private fun pct(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString() else "%.2f".format(value)

    private fun formatDate(raw: String): String = try {
        DATE_FORMAT.format(Instant.parse(raw).atZone(ZoneId.systemDefault()))
    } catch (e: Exception) {
        raw
    }
}
