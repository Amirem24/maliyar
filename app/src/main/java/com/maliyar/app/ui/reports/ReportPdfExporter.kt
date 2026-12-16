package com.maliyar.app.ui.reports

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.maliyar.app.R
import com.maliyar.app.util.Fmt
import com.maliyar.app.util.Jalali
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Writes a paginated, right-to-left Persian PDF report using Android's PdfDocument. */
class ReportPdfExporter(private val context: Context) {

    fun export(uri: Uri, data: ReportsUiState) {
        val document = PdfDocument()
        try {
            ReportPdfWriter(context, document, data).write()
            val out = context.contentResolver.openOutputStream(uri, "wt")
                ?: error("Cannot open output stream")
            out.use { document.writeTo(it) }
        } finally {
            document.close()
        }
    }
}

private const val PDF_PAGE_WIDTH = 595
private const val PDF_PAGE_HEIGHT = 842
private const val PDF_MARGIN_H = 40f
private const val PDF_TOP_MARGIN = 42f
private const val PDF_BOTTOM_MARGIN = 48f

private data class PdfTableColumn(val title: String, val weight: Float)
private data class PdfTableRow(val cells: List<String>, val bold: Boolean = false)
private data class StatItem(
    val label: String,
    val value: String,
    val color: Int,
    val valueSize: Float = 13f,
)

private class ReportPdfWriter(
    context: Context,
    private val document: PdfDocument,
    private val data: ReportsUiState,
) {
    private val regular: Typeface = ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
    private val medium: Typeface = ResourcesCompat.getFont(context, R.font.vazirmatn_medium) ?: Typeface.DEFAULT
    private val semibold: Typeface = ResourcesCompat.getFont(context, R.font.vazirmatn_semibold) ?: Typeface.DEFAULT
    private val bold: Typeface = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT

    private val ink = Color.rgb(22, 36, 33)
    private val muted = Color.rgb(104, 117, 113)
    private val teal = Color.rgb(14, 124, 107)
    private val incomeColor = Color.rgb(14, 124, 107)
    private val expenseColor = Color.rgb(209, 72, 63)
    private val transferColor = Color.rgb(47, 111, 237)
    private val border = Color.rgb(219, 229, 225)
    private val surface = Color.rgb(243, 248, 246)
    private val surfaceAlt = Color.rgb(232, 244, 240)
    private val white = Color.WHITE

    private val contentLeft = PDF_MARGIN_H
    private val contentRight = PDF_PAGE_WIDTH - PDF_MARGIN_H
    private val contentWidth = contentRight - contentLeft
    private val maxY = PDF_PAGE_HEIGHT - PDF_BOTTOM_MARGIN

    private var page: PdfDocument.Page? = null
    private var canvas: Canvas? = null
    private var y = PDF_TOP_MARGIN
    private var pageNumber = 0

    fun write() {
        newPage()
        drawCover()
        drawSummary()
        drawCategorySection()
        drawMonthlySection()
        drawDetailsSection()
        finishCurrentPage()
    }

    // ---- Page management ----

    private fun newPage() {
        finishCurrentPage()
        pageNumber++
        val info = PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH, PDF_PAGE_HEIGHT, pageNumber).create()
        val newPage = document.startPage(info)
        page = newPage
        canvas = newPage.canvas
        y = PDF_TOP_MARGIN
        if (pageNumber > 1) {
            val headerPaint = textPaint(8.5f, muted, medium)
            val header = buildLayout("گزارش مالی مالیار — ${data.rangeLabel}", headerPaint, contentWidth)
            drawLayoutAt(header, contentLeft, y)
            y += header.height + 6f
            canvas!!.drawLine(contentLeft, y, contentRight, y, linePaint(border, 0.7f))
            y += 10f
        }
    }

    private fun finishCurrentPage() {
        val current = page ?: return
        val c = canvas
        if (c != null) {
            val footerLineY = PDF_PAGE_HEIGHT - 32f
            c.drawLine(contentLeft, footerLineY, contentRight, footerLineY, linePaint(border, 0.7f))
            val footerY = PDF_PAGE_HEIGHT - 18f
            c.drawText(
                "مالیار — گزارش مالی",
                contentRight,
                footerY,
                textPaint(8f, muted, medium).apply { textAlign = Paint.Align.RIGHT },
            )
            c.drawText(
                "صفحه ${Fmt.fa(pageNumber)}",
                contentLeft,
                footerY,
                textPaint(8f, muted, regular).apply { textAlign = Paint.Align.LEFT },
            )
        }
        document.finishPage(current)
        page = null
        canvas = null
    }

    private fun ensureSpace(height: Float) {
        if (y + height > maxY) {
            newPage()
        }
    }

    // ---- Drawing primitives ----

    private fun textPaint(size: Float, color: Int, typeface: Typeface): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            this.typeface = typeface
        }

    private fun fillPaint(color: Int): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }

    private fun linePaint(color: Int, width: Float): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = width
        }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Float,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
    ): StaticLayout {
        val builder = StaticLayout.Builder.obtain(
            text,
            0,
            text.length,
            paint,
            ceil(width).toInt().coerceAtLeast(1),
        )
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .setLineSpacing(0f, 1.12f)
        return builder.build()
    }

    private fun drawLayoutAt(layout: StaticLayout, x: Float, top: Float) {
        val c = canvas ?: return
        c.save()
        c.translate(x, top)
        layout.draw(c)
        c.restore()
    }

    // ---- Sections ----

    private fun drawCover() {
        val c = canvas ?: return
        val top = y
        val bandHeight = 92f
        val band = RectF(contentLeft, top, contentRight, top + bandHeight)
        c.drawRoundRect(band, 16f, 16f, fillPaint(teal))

        c.save()
        val clip = Path().apply { addRoundRect(band, 16f, 16f, Path.Direction.CW) }
        c.clipPath(clip)
        c.drawCircle(contentLeft + contentWidth * 0.16f, top + 4f, 88f, fillPaint(Color.argb(30, 255, 255, 255)))
        c.drawCircle(contentRight - 10f, top + bandHeight + 6f, 64f, fillPaint(Color.argb(22, 255, 255, 255)))
        c.restore()

        val innerX = contentLeft + 16f
        val innerWidth = contentWidth - 32f
        drawLayoutAt(
            buildLayout("گزارش مالی مالیار", textPaint(20f, white, bold), innerWidth),
            innerX,
            top + 13f,
        )
        drawLayoutAt(
            buildLayout(
                "بازه گزارش: ${data.rangeLabel}",
                textPaint(11f, Color.argb(235, 255, 255, 255), medium),
                innerWidth,
            ),
            innerX,
            top + 48f,
        )
        drawLayoutAt(
            buildLayout(
                "تاریخ تهیه: ${Jalali.formatFull(LocalDate.now())}",
                textPaint(8.5f, Color.argb(200, 255, 255, 255), regular),
                innerWidth,
            ),
            innerX,
            top + 69f,
        )
        y = top + bandHeight + 14f
    }

    /** Draws a section heading and keeps [reserveAfter] points of following content on the same page. */
    private fun sectionTitle(title: String, reserveAfter: Float = 0f) {
        val layout = buildLayout(title, textPaint(13f, ink, bold), contentWidth)
        ensureSpace(10f + layout.height + 7f + reserveAfter)
        y += 10f
        drawLayoutAt(layout, contentLeft, y)
        y += layout.height + 7f
    }

    private fun drawSummary() {
        val gap = 8f
        val boxWidth = (contentWidth - gap) / 2f
        val boxHeight = 52f
        sectionTitle("خلاصه مالی", reserveAfter = 3f * boxHeight + 2f * gap)
        val netColor = if (data.net >= 0L) incomeColor else expenseColor
        val stats = listOf(
            StatItem("درآمد کل", "${Fmt.group(data.income)} تومان", incomeColor),
            StatItem("هزینه کل", "${Fmt.group(data.expense)} تومان", expenseColor),
            StatItem("مانده خالص (درآمد − هزینه)", "${Fmt.group(data.net)} تومان", netColor),
            StatItem("انتقال‌ها (خارج از درآمد/هزینه)", "${Fmt.group(data.transferTotal)} تومان", transferColor),
            StatItem("تعداد تراکنش‌ها", "${Fmt.fa(data.transactionCount)} تراکنش", ink),
            StatItem(
                label = "بازه گزارش",
                value = "${Jalali.formatShort(LocalDate.ofEpochDay(data.startEpochDay))} تا ${Jalali.formatShort(LocalDate.ofEpochDay(data.endEpochDay))}",
                color = ink,
                valueSize = 10.5f,
            ),
        )
        var rowTop = y
        for (row in 0 until 3) {
            for (col in 0 until 2) {
                val index = row * 2 + col
                if (index >= stats.size) break
                val left = if (col == 0) contentRight - boxWidth else contentLeft
                drawStatBox(left, rowTop, boxWidth, boxHeight, stats[index])
            }
            rowTop += boxHeight + gap
        }
        y = rowTop + 2f
    }

    private fun drawStatBox(left: Float, top: Float, width: Float, height: Float, stat: StatItem) {
        val c = canvas ?: return
        val rect = RectF(left, top, left + width, top + height)
        c.drawRoundRect(rect, 10f, 10f, fillPaint(surface))
        c.drawRoundRect(rect, 10f, 10f, linePaint(border, 0.8f))
        val innerWidth = width - 20f
        val labelLayout = buildLayout(stat.label, textPaint(8.5f, muted, medium), innerWidth)
        drawLayoutAt(labelLayout, left + 10f, top + 7f)
        val valueLayout = buildLayout(stat.value, textPaint(stat.valueSize, stat.color, bold), innerWidth)
        drawLayoutAt(valueLayout, left + 10f, top + 25f)
    }

    private fun drawParagraph(text: String, color: Int = muted, typeface: Typeface = regular, size: Float = 9.5f) {
        val layout = buildLayout(text, textPaint(size, color, typeface), contentWidth)
        ensureSpace(layout.height + 8f)
        drawLayoutAt(layout, contentLeft, y)
        y += layout.height + 8f
    }

    private fun drawTable(
        title: String,
        columns: List<PdfTableColumn>,
        rows: List<PdfTableRow>,
        emptyText: String,
    ) {
        if (rows.isEmpty()) {
            val layout = buildLayout(emptyText, textPaint(9.5f, muted, regular), contentWidth - 24f)
            val boxHeight = layout.height + 20f
            sectionTitle(title, reserveAfter = boxHeight + 4f)
            val top = y
            val rect = RectF(contentLeft, top, contentRight, top + boxHeight)
            canvas!!.drawRoundRect(rect, 10f, 10f, fillPaint(surface))
            drawLayoutAt(layout, contentLeft + 12f, top + 10f)
            y = top + boxHeight + 4f
            return
        }

        val totalWeight = columns.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(0.001f)
        val colWidths = columns.map { contentWidth * it.weight / totalWeight }
        val colLefts = FloatArray(columns.size)
        var right = contentRight
        for (index in columns.indices) {
            colLefts[index] = right - colWidths[index]
            right -= colWidths[index]
        }

        val headerPaint = textPaint(9f, white, semibold)
        val headerLayouts = columns.mapIndexed { index, column ->
            buildLayout(column.title, headerPaint, colWidths[index] - 12f)
        }
        val headerHeight = (headerLayouts.maxOfOrNull { it.height.toFloat() } ?: 12f) + 10f

        // Keep the heading together with the table header and at least one row.
        sectionTitle(title, reserveAfter = headerHeight + 26f)

        fun drawHeader(top: Float) {
            val c = canvas ?: return
            val rect = RectF(contentLeft, top, contentRight, top + headerHeight)
            c.drawRoundRect(rect, 7f, 7f, fillPaint(teal))
            headerLayouts.forEachIndexed { index, layout ->
                drawLayoutAt(layout, colLefts[index] + 6f, top + 5f)
            }
            y = top + headerHeight
        }

        drawHeader(y)

        rows.forEachIndexed { rowIndex, row ->
            val cellTypeface = if (row.bold) semibold else regular
            val cellPaint = textPaint(8.8f, ink, cellTypeface)
            val cellLayouts = columns.indices.map { index ->
                buildLayout(row.cells.getOrElse(index) { "" }, cellPaint, colWidths[index] - 12f)
            }
            val rowHeight = (cellLayouts.maxOfOrNull { it.height.toFloat() } ?: 12f) + 11f
            if (y + rowHeight > maxY) {
                newPage()
                drawHeader(y)
            }
            val rowTop = y
            if (row.bold) {
                canvas!!.drawRect(contentLeft, rowTop, contentRight, rowTop + rowHeight, fillPaint(surfaceAlt))
            } else if (rowIndex % 2 == 1) {
                canvas!!.drawRect(contentLeft, rowTop, contentRight, rowTop + rowHeight, fillPaint(surface))
            }
            cellLayouts.forEachIndexed { index, layout ->
                drawLayoutAt(layout, colLefts[index] + 6f, rowTop + 5.5f)
            }
            val bottom = rowTop + rowHeight
            canvas!!.drawLine(contentLeft, bottom, contentRight, bottom, linePaint(border, 0.6f))
            y = bottom
        }
        y += 2f
    }

    // ---- Report sections ----

    private fun drawCategorySection() {
        val total = data.categories.sumOf { it.amount }
        val rows = ArrayList<PdfTableRow>()
        data.categories.forEach { category ->
            rows.add(
                PdfTableRow(
                    listOf(
                        category.name,
                        Fmt.group(category.amount),
                        "${Fmt.fa((category.share * 100).roundToInt())}٪",
                    ),
                ),
            )
        }
        if (rows.isNotEmpty()) {
            rows.add(PdfTableRow(listOf("جمع کل", Fmt.group(total), "${Fmt.fa(100)}٪"), bold = true))
        }
        drawTable(
            title = "هزینه به تفکیک دسته‌بندی",
            columns = listOf(
                PdfTableColumn("دسته‌بندی", 3.2f),
                PdfTableColumn("مبلغ (تومان)", 2.2f),
                PdfTableColumn("سهم", 1.2f),
            ),
            rows = rows,
            emptyText = "در این بازه هزینه‌ای ثبت نشده است.",
        )
    }

    private fun drawMonthlySection() {
        val rows = ArrayList<PdfTableRow>()
        data.months.forEach { month ->
            val net = month.net
            rows.add(
                PdfTableRow(
                    listOf(
                        month.month.label(),
                        Fmt.group(month.income),
                        Fmt.group(month.expense),
                        if (net > 0L) "+ ${Fmt.group(net)}" else Fmt.group(net),
                    ),
                ),
            )
        }
        if (data.months.isNotEmpty()) {
            val income = data.months.sumOf { it.income }
            val expense = data.months.sumOf { it.expense }
            val net = income - expense
            rows.add(
                PdfTableRow(
                    listOf(
                        "جمع کل",
                        Fmt.group(income),
                        Fmt.group(expense),
                        if (net > 0L) "+ ${Fmt.group(net)}" else Fmt.group(net),
                    ),
                    bold = true,
                ),
            )
        }
        drawTable(
            title = "روند ماهانه",
            columns = listOf(
                PdfTableColumn("ماه", 2.0f),
                PdfTableColumn("درآمد (تومان)", 1.9f),
                PdfTableColumn("هزینه (تومان)", 1.9f),
                PdfTableColumn("مانده (تومان)", 1.9f),
            ),
            rows = rows,
            emptyText = "ماهی در این بازه وجود ندارد.",
        )
    }

    private fun drawDetailsSection() {
        val rows = data.details.map { ui ->
            val tx = ui.tx
            val typeLabel = when {
                ui.isIncome -> "درآمد"
                ui.isExpense -> "هزینه"
                else -> "انتقال"
            }
            val description = if (tx.note.isNotBlank()) "${ui.categoryName} — ${tx.note}" else ui.categoryName
            val account = if (ui.isTransfer) {
                "از ${ui.accountName} به ${ui.transferAccountName.orEmpty()}"
            } else {
                ui.accountName
            }
            val amount = if (ui.isTransfer) Fmt.group(tx.amount) else Fmt.signed(tx.amount, ui.isIncome)
            PdfTableRow(
                listOf(
                    Jalali.formatShort(LocalDate.ofEpochDay(tx.dateEpochDay)),
                    typeLabel,
                    description,
                    account,
                    amount,
                ),
            )
        }
        drawTable(
            title = "جزئیات تراکنش‌ها",
            columns = listOf(
                PdfTableColumn("تاریخ", 1.25f),
                PdfTableColumn("نوع", 0.75f),
                PdfTableColumn("شرح", 2.25f),
                PdfTableColumn("حساب", 1.75f),
                PdfTableColumn("مبلغ (تومان)", 1.55f),
            ),
            rows = rows,
            emptyText = "در این بازه تراکنشی ثبت نشده است.",
        )
        if (data.details.isNotEmpty()) {
            y += 4f
            drawParagraph(
                text = "این گزارش به صورت خودکار توسط اپلیکیشن مالیار تولید شده است. مبالغ به تومان هستند.",
                color = muted,
                size = 8.5f,
            )
        }
    }
}
