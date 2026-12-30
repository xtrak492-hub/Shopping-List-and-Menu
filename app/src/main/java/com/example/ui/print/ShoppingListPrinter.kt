package com.example.ui.print

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
import android.widget.Toast
import com.example.data.ShoppingItemEntity
import com.example.data.ShoppingListEntity
import com.example.data.ShoppingType
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun printShoppingList(
    context: Context,
    list: ShoppingListEntity,
    items: List<ShoppingItemEntity>,
    includePrices: Boolean,
) {
    val activity = context.findActivity()
    val printManager = activity?.getSystemService(PrintManager::class.java)
    if (printManager == null) {
        Toast.makeText(context, "Printing is not available on this device", Toast.LENGTH_SHORT).show()
        return
    }

    val safeJobName = "Shopping List - ${list.name}".take(60)
    val attributes = PrintAttributes.Builder()
        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
        .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
        .build()

    printManager.print(
        safeJobName,
        ShoppingListPrintAdapter(
            list = list,
            items = items,
            includePrices = includePrices,
        ),
        attributes,
    )
}

private class ShoppingListPrintAdapter(
    private val list: ShoppingListEntity,
    private val items: List<ShoppingItemEntity>,
    private val includePrices: Boolean,
) : PrintDocumentAdapter() {

    private companion object {
        // ISO A4 in PDF points (1/72 inch)
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN_X = 44f
        const val MARGIN_TOP = 46f
        const val MARGIN_BOTTOM = 46f
        const val ROW_HEIGHT = 28f
        const val HEADER_HEIGHT = 96f
        const val SUBHEADER_HEIGHT = 28f
        const val SECTION_GAP = 16f
    }

    private sealed interface PrintLine {
        data class SectionHeader(val title: String) : PrintLine
        data class ItemRow(val item: ShoppingItemEntity) : PrintLine
        data object Spacer : PrintLine
        data class TotalRow(val totalText: String) : PrintLine
        data object EmptyMessage : PrintLine
    }

    private var pages: List<List<PrintLine>> = emptyList()
    private val dateText: String =
        SimpleDateFormat("d MMMM yyyy", Locale.UK).format(Date())

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }

        val allLines = buildLines()
        pages = paginate(allLines)

        val info = PrintDocumentInfo.Builder(
            "${list.name.replace(Regex("[^a-zA-Z0-9 _-]"), "").trim().ifBlank { "shopping-list" }}.pdf",
        )
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(pages.size.coerceAtLeast(1))
            .build()

        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pageRanges: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback,
    ) {
        val pdfDocument = PdfDocument()
        try {
            val pagesToRender = if (pages.isEmpty()) listOf(emptyList()) else pages
            pagesToRender.forEachIndexed { index, lines ->
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    pdfDocument.close()
                    return
                }
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create()
                val page = pdfDocument.startPage(pageInfo)
                drawPage(page.canvas, index + 1, pagesToRender.size, lines)
                pdfDocument.finishPage(page)
            }

            FileOutputStream(destination.fileDescriptor).use { out ->
                pdfDocument.writeTo(out)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message ?: "Failed to create printable document")
        } finally {
            pdfDocument.close()
        }
    }

    private fun buildLines(): List<PrintLine> {
        val pending = items.filter { !it.isChecked }
        val checked = items.filter { it.isChecked }
        val lines = mutableListOf<PrintLine>()

        if (items.isEmpty()) {
            lines.add(PrintLine.EmptyMessage)
            return lines
        }

        if (pending.isNotEmpty()) {
            lines.add(PrintLine.SectionHeader("To Buy (${pending.size})"))
            pending.forEach { lines.add(PrintLine.ItemRow(it)) }
        }

        if (checked.isNotEmpty()) {
            if (lines.isNotEmpty()) lines.add(PrintLine.Spacer)
            lines.add(PrintLine.SectionHeader("In Trolley (${checked.size})"))
            checked.forEach { lines.add(PrintLine.ItemRow(it)) }
        }

        if (includePrices) {
            val bestTotal = pending.sumOf { item ->
                (item.cheapestStorePrice()?.second ?: 0.0) * item.quantity
            }
            if (bestTotal > 0.0) {
                lines.add(PrintLine.Spacer)
                lines.add(
                    PrintLine.TotalRow(
                        String.format(Locale.UK, "Estimated cheapest total (To Buy): £%.2f", bestTotal),
                    ),
                )
            }
        }
        return lines
    }

    private fun paginate(lines: List<PrintLine>): List<List<PrintLine>> {
        val result = mutableListOf<List<PrintLine>>()
        var current = mutableListOf<PrintLine>()
        var yUsed = HEADER_HEIGHT

        fun lineHeight(line: PrintLine): Float = when (line) {
            is PrintLine.SectionHeader -> SUBHEADER_HEIGHT
            is PrintLine.ItemRow -> ROW_HEIGHT
            PrintLine.Spacer -> SECTION_GAP
            is PrintLine.TotalRow -> 34f
            PrintLine.EmptyMessage -> 40f
        }

        val maxBodyHeight = PAGE_HEIGHT - MARGIN_TOP - MARGIN_BOTTOM - 22f

        for (line in lines) {
            val needed = lineHeight(line)
            if (current.isNotEmpty() && yUsed + needed > maxBodyHeight) {
                result.add(current)
                current = mutableListOf()
                yUsed = 36f
            }
            if (current.isEmpty() && line is PrintLine.Spacer) continue
            current.add(line)
            yUsed += needed
        }
        if (current.isNotEmpty()) result.add(current)
        if (result.isEmpty()) result.add(listOf(PrintLine.EmptyMessage))
        return result
    }

    private fun drawPage(
        canvas: Canvas,
        pageNumber: Int,
        totalPages: Int,
        lines: List<PrintLine>,
    ) {
        val type = ShoppingType.fromKey(list.shoppingTypeKey)
        val accentHex = if (type == ShoppingType.FOOD) "#14805E" else "#B45309"
        val accent = Color.parseColor(accentHex)
        val ink = Color.parseColor("#1C1B19")
        val muted = Color.parseColor("#6B6760")
        val divider = Color.parseColor("#E5E0D6")

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 10.5f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val itemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 12f
        }
        val checkedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 12f
            isStrikeThruText = true
        }
        val qtyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 10f
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = divider
            strokeWidth = 0.8f
        }
        val boxStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9C968B")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val boxFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.FILL
        }
        val checkMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val rightEdge = PAGE_WIDTH - MARGIN_X
        var y = MARGIN_TOP

        if (pageNumber == 1) {
            canvas.drawText("${type.shortLabel.uppercase(Locale.UK)} SHOPPING LIST", MARGIN_X, y, accentPaint)
            y += 26f
            canvas.drawText(list.name, MARGIN_X, y, titlePaint)
            y += 18f
            val pendingCount = items.count { !it.isChecked }
            canvas.drawText(
                "$dateText  ·  ${items.size} items  ·  $pendingCount to buy",
                MARGIN_X,
                y,
                subtitlePaint,
            )
            y += 16f
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                strokeWidth = 2.5f
            }
            canvas.drawLine(MARGIN_X, y, rightEdge, y, barPaint)
            y += 22f
        } else {
            canvas.drawText("${list.name} (continued)", MARGIN_X, y, subtitlePaint)
            y += 12f
            canvas.drawLine(MARGIN_X, y, rightEdge, y, linePaint)
            y += 22f
        }

        for (line in lines) {
            when (line) {
                is PrintLine.SectionHeader -> {
                    canvas.drawText(line.title, MARGIN_X, y + 6f, sectionPaint)
                    y += SUBHEADER_HEIGHT
                }

                is PrintLine.Spacer -> {
                    y += SECTION_GAP
                }

                PrintLine.EmptyMessage -> {
                    canvas.drawText("This shopping list is currently empty.", MARGIN_X, y + 10f, subtitlePaint)
                    y += 40f
                }

                is PrintLine.ItemRow -> {
                    val item = line.item
                    val boxTop = y - 8f
                    val rect = RectF(MARGIN_X, boxTop, MARGIN_X + 13f, boxTop + 13f)
                    if (item.isChecked) {
                        canvas.drawRoundRect(rect, 3f, 3f, boxFillPaint)
                        canvas.drawLine(MARGIN_X + 3f, boxTop + 6.5f, MARGIN_X + 5.5f, boxTop + 9.5f, checkMarkPaint)
                        canvas.drawLine(MARGIN_X + 5.5f, boxTop + 9.5f, MARGIN_X + 10f, boxTop + 3.5f, checkMarkPaint)
                    } else {
                        canvas.drawRoundRect(rect, 3f, 3f, boxStrokePaint)
                    }

                    val textX = MARGIN_X + 24f
                    val rightReserve = if (includePrices && item.cheapestStorePrice() != null) 145f else 54f
                    val maxNameWidth = rightEdge - textX - rightReserve
                    val namePaint = if (item.isChecked) checkedPaint else itemPaint
                    val displayName = truncateToWidth(item.name, namePaint, maxNameWidth)
                    canvas.drawText(displayName, textX, y + 3f, namePaint)

                    val cheapest = if (includePrices) item.cheapestStorePrice() else null
                    if (cheapest != null) {
                        val lineTotal = cheapest.second * item.quantity
                        val priceLabel = String.format(
                            Locale.UK,
                            "£%.2f · %s",
                            lineTotal,
                            cheapest.first.displayName,
                        )
                        canvas.drawText(priceLabel, rightEdge - 42f, y + 2.5f, pricePaint)
                    }

                    canvas.drawText("×${item.quantity}", rightEdge, y + 3f, qtyPaint)
                    canvas.drawLine(MARGIN_X, y + 12f, rightEdge, y + 12f, linePaint)
                    y += ROW_HEIGHT
                }

                is PrintLine.TotalRow -> {
                    val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = ink
                        textSize = 12.5f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.RIGHT
                    }
                    canvas.drawText(line.totalText, rightEdge, y + 10f, totalPaint)
                    y += 34f
                }
            }
        }

        // Footer
        val footerY = PAGE_HEIGHT - MARGIN_BOTTOM + 14f
        val footerLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 9f
        }
        val footerRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Shopping list and Menu", MARGIN_X, footerY, footerLeftPaint)
        canvas.drawText("Page $pageNumber of $totalPages", rightEdge, footerY, footerRightPaint)
    }

    private fun truncateToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 3 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}
