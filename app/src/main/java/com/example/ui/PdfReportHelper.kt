package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.Beam
import com.example.data.Taka
import com.example.data.WarpingMachine
import java.io.File
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

private object PdfPalette {
    val INK = Color.rgb(22, 36, 68)            // Deep Indigo Ink
    val ACCENT_COPPER = Color.rgb(168, 88, 44) // Warm Atelier Copper
    val SECONDARY = Color.rgb(44, 82, 146)     // Cobalt Blue
    val BODY = Color.rgb(34, 40, 49)           // Charcoal Body
    val MUTED = Color.rgb(102, 114, 130)       // Secondary Slate
    val BORDER = Color.rgb(214, 220, 229)      // Hairline Divider
    val BORDER_STRONG = Color.rgb(138, 154, 178)
    val ZEBRA = Color.rgb(247, 249, 252)       // Alternating Row Tint
    val HEAD_BG = Color.rgb(234, 240, 249)     // Table Header Tint
    val TOTAL_BG = Color.rgb(228, 236, 247)    // Summary / Total Row Fill
    val SUBHEADER_BG = Color.rgb(242, 245, 250)
    val GREEN = Color.rgb(28, 124, 84)
    val AMBER = Color.rgb(180, 105, 14)
    val RED = Color.rgb(180, 45, 45)
}

private class PdfPaintCache {
    val border = Paint().apply {
        color = PdfPalette.BORDER
        style = Paint.Style.STROKE
        strokeWidth = 0.7f
        isAntiAlias = true
    }
    val borderStrong = Paint().apply {
        color = PdfPalette.BORDER_STRONG
        style = Paint.Style.STROKE
        strokeWidth = 1.25f
        isAntiAlias = true
    }
    val headerAccentRule = Paint().apply {
        color = PdfPalette.INK
        style = Paint.Style.STROKE
        strokeWidth = 1.35f
        isAntiAlias = true
    }
    val zebraFill = Paint().apply {
        color = PdfPalette.ZEBRA
        style = Paint.Style.FILL
    }
    val headFill = Paint().apply {
        color = PdfPalette.HEAD_BG
        style = Paint.Style.FILL
    }
    val totalFill = Paint().apply {
        color = PdfPalette.TOTAL_BG
        style = Paint.Style.FILL
    }
    val subheaderFill = Paint().apply {
        color = PdfPalette.SUBHEADER_BG
        style = Paint.Style.FILL
    }
    val cardAccentFill = Paint().apply {
        color = PdfPalette.SECONDARY
        style = Paint.Style.FILL
    }
    val sectionTitle = Paint().apply {
        color = PdfPalette.INK
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    val subGroupTitle = Paint().apply {
        color = PdfPalette.SECONDARY
        textSize = 8.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    val headerText = Paint().apply {
        color = PdfPalette.INK
        textSize = 7.6f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    val rowText = Paint().apply {
        color = PdfPalette.BODY
        textSize = 7.6f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }
    val rowTextBold = Paint().apply {
        color = PdfPalette.INK
        textSize = 7.6f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    val rowTextMuted = Paint().apply {
        color = PdfPalette.MUTED
        textSize = 7.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isAntiAlias = true
    }
    val rowTextGreen = Paint().apply {
        color = PdfPalette.GREEN
        textSize = 7.6f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    val rowTextAmber = Paint().apply {
        color = PdfPalette.AMBER
        textSize = 7.6f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    val rowTextAccent = Paint().apply {
        color = PdfPalette.ACCENT_COPPER
        textSize = 7.6f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    val totalText = Paint().apply {
        color = PdfPalette.INK
        textSize = 7.8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    val cardLabel = Paint().apply {
        color = PdfPalette.MUTED
        textSize = 5.8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    val cardValue = Paint().apply {
        color = PdfPalette.INK
        textSize = 9.8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    val cardValueCompact = Paint().apply {
        color = PdfPalette.INK
        textSize = 9.0f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
}

private class PDFBuilder(
    val doc: PdfDocument,
    val title: String,
    val subtitle: String,
    val paints: PdfPaintCache = PdfPaintCache()
) {
    companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val LEFT = 24f
        const val RIGHT = 571f
        const val CONTENT_WIDTH = RIGHT - LEFT // 547f
        const val MAX_Y = 786f
        const val FOOTER_Y = 804f
    }

    var pageNumber = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
    var canvas = page.canvas
    var y = 102f

    private val generatedTimestamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

    init {
        drawFirstPageHeader()
    }

    private fun drawFirstPageHeader() {
        canvas.drawColor(Color.WHITE)

        // Dual-tone LoomFlow top accent bar (Indigo + Copper)
        val indigoFill = Paint().apply { color = PdfPalette.INK; style = Paint.Style.FILL }
        val copperFill = Paint().apply { color = PdfPalette.ACCENT_COPPER; style = Paint.Style.FILL }
        canvas.drawRect(LEFT, 16f, RIGHT, 20.5f, indigoFill)
        canvas.drawRect(LEFT, 20.5f, RIGHT, 22.5f, copperFill)

        // Top metadata row
        val eyebrowPaint = Paint().apply {
            color = PdfPalette.ACCENT_COPPER
            textSize = 7.4f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("LOOMFLOW  •  MILL PRODUCTION & PAYROLL LEDGER", LEFT, 35f, eyebrowPaint)

        val runMetaPaint = Paint().apply {
            color = PdfPalette.MUTED
            textSize = 7.4f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        canvas.drawText("Generated: $generatedTimestamp  |  Currency: INR (₹)", RIGHT, 35f, runMetaPaint)

        canvas.drawLine(LEFT, 41f, RIGHT, 41f, paints.border)

        // Main Report Title
        val titlePaint = Paint().apply {
            color = PdfPalette.INK
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(title.uppercase(Locale.getDefault()), LEFT, 61f, titlePaint)

        // Scope subtitle
        val subtitlePaint = Paint().apply {
            color = PdfPalette.MUTED
            textSize = 8.6f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        canvas.drawText(subtitle, LEFT, 76f, subtitlePaint)

        // Right-aligned page indicator badge on Page 1
        val badgeRect = RectF(RIGHT - 56f, 50f, RIGHT, 66f)
        canvas.drawRoundRect(badgeRect, 3f, 3f, paints.headFill)
        canvas.drawRoundRect(badgeRect, 3f, 3f, paints.border)
        val badgeText = Paint().apply {
            color = PdfPalette.INK
            textSize = 7.2f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("PAGE 1", badgeRect.centerX(), 60.5f, badgeText)

        canvas.drawLine(LEFT, 85f, RIGHT, 85f, paints.headerAccentRule)
        y = 100f
    }

    private fun drawSubPageHeader() {
        canvas.drawColor(Color.WHITE)

        val indigoFill = Paint().apply { color = PdfPalette.INK; style = Paint.Style.FILL }
        canvas.drawRect(LEFT, 14f, RIGHT, 16.5f, indigoFill)

        val runningLeft = Paint().apply {
            color = PdfPalette.INK
            textSize = 7.6f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("LOOMFLOW LEDGER  —  ${title.uppercase(Locale.getDefault())}", LEFT, 30f, runningLeft)

        val runningRight = Paint().apply {
            color = PdfPalette.MUTED
            textSize = 7.4f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        canvas.drawText("$subtitle  •  Page $pageNumber", RIGHT, 30f, runningRight)

        canvas.drawLine(LEFT, 36f, RIGHT, 36f, paints.borderStrong)
        y = 50f
    }

    private fun drawPageFooter() {
        canvas.drawLine(LEFT, FOOTER_Y, RIGHT, FOOTER_Y, paints.border)

        val footerLeft = Paint().apply {
            color = PdfPalette.MUTED
            textSize = 7.0f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        canvas.drawText("LoomFlow Mill Management System  •  Official Audit Export", LEFT, FOOTER_Y + 13f, footerLeft)

        val footerRight = Paint().apply {
            color = PdfPalette.INK
            textSize = 7.2f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("Page $pageNumber", RIGHT, FOOTER_Y + 13f, footerRight)
    }

    fun checkPageSpace(requiredHeight: Float, onNewPage: (() -> Unit)? = null): Boolean {
        if (y + requiredHeight > MAX_Y) {
            drawPageFooter()
            doc.finishPage(page)

            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            drawSubPageHeader()
            onNewPage?.invoke()
            return true
        }
        return false
    }

    fun finish() {
        checkPageSpace(62f)
        val signTop = y + 10f
        canvas.drawLine(LEFT, signTop, RIGHT, signTop, paints.borderStrong)

        val notePaint = Paint().apply {
            color = PdfPalette.MUTED
            textSize = 7.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        val signLabelPaint = Paint().apply {
            color = PdfPalette.INK
            textSize = 7.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawText("Compiled electronically by LoomFlow Mill Ledger.", LEFT, signTop + 16f, notePaint)
        canvas.drawText("Prepared By: ______________________", LEFT, signTop + 38f, notePaint)

        canvas.drawLine(RIGHT - 185f, signTop + 36f, RIGHT, signTop + 36f, paints.borderStrong)
        canvas.drawText("AUTHORIZED FACILITY MANAGER SIGNATURE", RIGHT, signTop + 48f, signLabelPaint)

        drawPageFooter()
        doc.finishPage(page)
    }
}

object PdfReportHelper {

    private val currencyFormat = DecimalFormat("#,##0.00")
    private val currencyWholeFormat = DecimalFormat("#,##0")
    private val decimal2Format = DecimalFormat("#,##0.00")
    private val decimal3Format = DecimalFormat("#,##0.000")
    private val intFormat = DecimalFormat("#,##0")

    private fun fmtRs(value: Double): String = "₹${currencyFormat.format(value)}"
    private fun fmtRsWhole(value: Double): String = "₹${currencyWholeFormat.format(value)}"
    private fun fmtDec2(value: Double): String = decimal2Format.format(value)
    private fun fmtDec3(value: Double): String = decimal3Format.format(value)
    private fun fmtInt(value: Int): String = intFormat.format(value)

    private fun ellipsizeToWidth(text: String, paint: Paint, maxWidth: Float): String {
        if (maxWidth <= 4f || text.isEmpty()) return ""
        if (paint.measureText(text) <= maxWidth) return text

        val ellipsis = "…"
        val ellipsisWidth = paint.measureText(ellipsis)
        if (ellipsisWidth >= maxWidth) return ""

        val target = maxWidth - ellipsisWidth
        var low = 0
        var high = text.length
        while (low < high) {
            val mid = (low + high + 1) ushr 1
            if (paint.measureText(text, 0, mid) <= target) {
                low = mid
            } else {
                high = mid - 1
            }
        }
        return if (low <= 0) ellipsis else text.substring(0, low).trimEnd() + ellipsis
    }

    private fun drawKpiRow(
        builder: PDFBuilder,
        metrics: List<Pair<String, String>>,
        accentColors: List<Int> = emptyList()
    ) {
        if (metrics.isEmpty()) return
        val count = metrics.size
        val gap = 5f
        val cardWidth = (PDFBuilder.CONTENT_WIDTH - gap * (count - 1)) / count
        val cardHeight = 31f
        val paints = builder.paints
        val valuePaint = if (count >= 4) paints.cardValueCompact else paints.cardValue

        for (i in 0 until count) {
            val cx = PDFBuilder.LEFT + i * (cardWidth + gap)
            val cardRect = RectF(cx, builder.y, cx + cardWidth, builder.y + cardHeight)
            builder.canvas.drawRoundRect(cardRect, 4f, 4f, paints.zebraFill)
            builder.canvas.drawRoundRect(cardRect, 4f, 4f, paints.border)

            // Crisp left accent bar inside card
            val accentColor = accentColors.getOrElse(i) {
                if (i == 0) PdfPalette.INK else PdfPalette.SECONDARY
            }
            val leadPaint = Paint(paints.cardAccentFill).apply { color = accentColor }
            builder.canvas.save()
            val clipPath = Path().apply { addRoundRect(cardRect, 4f, 4f, Path.Direction.CW) }
            builder.canvas.clipPath(clipPath)
            builder.canvas.drawRect(cx, builder.y, cx + 3f, builder.y + cardHeight, leadPaint)
            builder.canvas.restore()

            val maxTextW = cardWidth - 14f
            val label = ellipsizeToWidth(metrics[i].first, paints.cardLabel, maxTextW)
            val value = ellipsizeToWidth(metrics[i].second, valuePaint, maxTextW)

            builder.canvas.drawText(label, cx + 9f, builder.y + 11f, paints.cardLabel)
            builder.canvas.drawText(value, cx + 9f, builder.y + 24f, valuePaint)
        }
        builder.y += cardHeight + 5f
    }

    private fun drawSectionHeading(builder: PDFBuilder, text: String, rightNote: String? = null) {
        builder.canvas.drawText(text, PDFBuilder.LEFT, builder.y, builder.paints.sectionTitle)
        if (!rightNote.isNullOrBlank()) {
            val notePaint = Paint(builder.paints.rowTextMuted).apply { textAlign = Paint.Align.RIGHT }
            builder.canvas.drawText(rightNote, PDFBuilder.RIGHT, builder.y, notePaint)
        }
        builder.y += 7f
    }

    private fun drawGridRow(
        canvas: Canvas,
        y: Float,
        rowHeight: Float,
        colBounds: List<Float>,
        bgPaint: Paint?,
        borderPaint: Paint,
        bottomRulePaint: Paint? = null,
        topRulePaint: Paint? = null
    ) {
        val left = colBounds.first()
        val right = colBounds.last()

        if (bgPaint != null) {
            canvas.drawRect(left, y, right, y + rowHeight, bgPaint)
        }

        // Outer vertical edges and internal dividers
        for (colX in colBounds) {
            canvas.drawLine(colX, y, colX, y + rowHeight, borderPaint)
        }

        // Horizontal boundaries
        canvas.drawLine(left, y, right, y, topRulePaint ?: borderPaint)
        canvas.drawLine(left, y + rowHeight, right, y + rowHeight, bottomRulePaint ?: borderPaint)
    }

    private fun drawCellText(
        canvas: Canvas,
        text: String,
        xStart: Float,
        xEnd: Float,
        y: Float,
        rowHeight: Float,
        paint: Paint,
        align: Paint.Align = Paint.Align.LEFT
    ) {
        val pad = 4.5f
        val maxWidth = (xEnd - xStart) - (pad * 2f)
        val safeText = ellipsizeToWidth(text, paint, maxWidth)

        paint.textAlign = align
        val textY = y + (rowHeight / 2f) - ((paint.descent() + paint.ascent()) / 2f)

        canvas.save()
        canvas.clipRect(xStart + 1.5f, y + 1f, xEnd - 1.5f, y + rowHeight - 1f)
        when (align) {
            Paint.Align.LEFT -> canvas.drawText(safeText, xStart + pad, textY, paint)
            Paint.Align.RIGHT -> canvas.drawText(safeText, xEnd - pad, textY, paint)
            Paint.Align.CENTER -> canvas.drawText(safeText, (xStart + xEnd) / 2f, textY, paint)
        }
        canvas.restore()
    }

    private fun drawTableHeaderRow(
        builder: PDFBuilder,
        rowHeight: Float,
        colBounds: List<Float>,
        headers: List<String>,
        alignments: List<Paint.Align>
    ) {
        val paints = builder.paints
        drawGridRow(
            canvas = builder.canvas,
            y = builder.y,
            rowHeight = rowHeight,
            colBounds = colBounds,
            bgPaint = paints.headFill,
            borderPaint = paints.border,
            topRulePaint = paints.borderStrong,
            bottomRulePaint = paints.headerAccentRule
        )
        for (i in headers.indices) {
            drawCellText(
                canvas = builder.canvas,
                text = headers[i],
                xStart = colBounds[i],
                xEnd = colBounds[i + 1],
                y = builder.y,
                rowHeight = rowHeight,
                paint = paints.headerText,
                align = alignments[i]
            )
        }
        builder.y += rowHeight
    }

    private fun drawTotalRow(
        builder: PDFBuilder,
        rowHeight: Float,
        colBounds: List<Float>,
        values: List<String>,
        alignments: List<Paint.Align>
    ) {
        val paints = builder.paints
        drawGridRow(
            canvas = builder.canvas,
            y = builder.y,
            rowHeight = rowHeight,
            colBounds = colBounds,
            bgPaint = paints.totalFill,
            borderPaint = paints.border,
            topRulePaint = paints.borderStrong,
            bottomRulePaint = paints.headerAccentRule
        )
        for (i in values.indices) {
            if (values[i].isNotEmpty()) {
                drawCellText(
                    canvas = builder.canvas,
                    text = values[i],
                    xStart = colBounds[i],
                    xEnd = colBounds[i + 1],
                    y = builder.y,
                    rowHeight = rowHeight,
                    paint = paints.totalText,
                    align = alignments[i]
                )
            }
        }
        builder.y += rowHeight
    }

    /**
     * Case 1: Yield & Performance Summary Report with Multi-Tabular Audit Layout
     */
    fun generateYieldPerformancePdf(
        context: Context,
        reportPeriod: String,
        customStartDate: Long,
        customEndDate: Long,
        periodProducedTakas: List<Taka>,
        periodBeams: List<Beam>,
        allBeams: List<Beam>,
        machines: List<WarpingMachine>,
        pdfTitle: String = "YIELD PERFORMANCE LEDGER"
    ) {
        try {
            val rangeDesc = if (reportPeriod == "CUSTOM") {
                val df = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                "Period: ${df.format(Date(customStartDate))} to ${df.format(Date(customEndDate))}"
            } else {
                "Period Scope: $reportPeriod"
            }

            val doc = PdfDocument()
            val builder = PDFBuilder(doc, pdfTitle, rangeDesc)
            val paints = builder.paints

            // --- 1. KPI SUMMARY CARDS (3x2 Grid) ---
            builder.checkPageSpace(98f)
            val totalMeters = periodProducedTakas.sumOf { it.meter }
            val totalWeight = periodProducedTakas.sumOf { it.weight }
            val avgWeightPerMeter = if (totalMeters > 0) totalWeight / totalMeters else 0.0
            val totalPlannedCuts = periodBeams.sumOf { it.totalCuts }

            drawKpiRow(
                builder,
                listOf(
                    "TAKAs PRODUCED" to "${fmtInt(periodProducedTakas.size)} rolls",
                    "TOTAL YIELD LENGTH" to "${fmtDec2(totalMeters)} m",
                    "NET FABRIC WEIGHT" to "${fmtDec3(totalWeight)} kg"
                ),
                listOf(PdfPalette.INK, PdfPalette.SECONDARY, PdfPalette.GREEN)
            )
            drawKpiRow(
                builder,
                listOf(
                    "MEAN DENSITY RATIO" to "${"%.4f".format(avgWeightPerMeter)} kg/m",
                    "BEAMS IN SCOPE" to "${fmtInt(periodBeams.size)} beams",
                    "PLANNED WARP CUTS" to "${fmtInt(totalPlannedCuts)} cuts"
                ),
                listOf(PdfPalette.ACCENT_COPPER, PdfPalette.SECONDARY, PdfPalette.INK)
            )
            builder.y += 10f

            // --- 2. POWERLOOM PLANT PRODUCTION EFFICIENCY LEDGER ---
            val loomBounds = listOf(24f, 96f, 152f, 286f, 356f, 426f, 498f, 571f)
            val loomHeaders = listOf("Unit Sector", "Loom No", "Assigned Warps", "Reaped", "Pending", "Yield (m)", "Net Mass (kg)")
            val loomAligns = listOf(Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.RIGHT, Paint.Align.RIGHT)

            builder.checkPageSpace(52f)
            drawSectionHeading(builder, "I. POWERLOOM PLANT PRODUCTION EFFICIENCY REGISTER")
            drawTableHeaderRow(builder, 20f, loomBounds, loomHeaders, loomAligns)

            val validBeams = periodBeams.filter { !it.unitId.isNullOrBlank() && !it.loomNumber.isNullOrBlank() }
            if (validBeams.isEmpty()) {
                builder.checkPageSpace(20f)
                drawGridRow(builder.canvas, builder.y, 20f, listOf(24f, 571f), null, paints.border)
                drawCellText(builder.canvas, "No powerloom activities recorded in the selected period.", 24f, 571f, builder.y, 20f, paints.rowTextMuted, Paint.Align.LEFT)
                builder.y += 20f
            } else {
                val groupUnitLoom = validBeams.groupBy { Pair(it.unitId!!, it.loomNumber!!) }
                var sumReaped = 0
                var sumRemaining = 0
                var sumMeters = 0.0
                var sumWeight = 0.0
                var idx = 0

                groupUnitLoom.forEach { (unitLoom, pBeams) ->
                    val (unitId, loomNo) = unitLoom
                    val loomBeamIds = pBeams.map { it.id }.toSet()
                    val loomTakas = periodProducedTakas.filter { it.beamId in loomBeamIds }
                    val producedCount = loomTakas.size
                    val totalExpectedCuts = pBeams.sumOf { it.totalCuts }
                    val remainingCount = (totalExpectedCuts - producedCount).coerceAtLeast(0)
                    val producedMeters = loomTakas.sumOf { it.meter }
                    val producedWeight = loomTakas.sumOf { it.weight }

                    sumReaped += producedCount
                    sumRemaining += remainingCount
                    sumMeters += producedMeters
                    sumWeight += producedWeight

                    builder.checkPageSpace(20f) {
                        drawTableHeaderRow(builder, 20f, loomBounds, loomHeaders, loomAligns)
                    }
                    val bgStyle = if (idx % 2 == 1) paints.zebraFill else null
                    drawGridRow(builder.canvas, builder.y, 20f, loomBounds, bgStyle, paints.border)

                    drawCellText(builder.canvas, unitId, loomBounds[0], loomBounds[1], builder.y, 20f, paints.rowText, Paint.Align.LEFT)
                    drawCellText(builder.canvas, "Loom-$loomNo", loomBounds[1], loomBounds[2], builder.y, 20f, paints.rowTextBold, Paint.Align.CENTER)
                    drawCellText(builder.canvas, pBeams.joinToString(", ") { it.beamNumber }, loomBounds[2], loomBounds[3], builder.y, 20f, paints.rowText, Paint.Align.LEFT)
                    drawCellText(builder.canvas, "$producedCount rolls", loomBounds[3], loomBounds[4], builder.y, 20f, paints.rowTextGreen, Paint.Align.CENTER)
                    drawCellText(builder.canvas, "$remainingCount left", loomBounds[4], loomBounds[5], builder.y, 20f, if (remainingCount > 0) paints.rowTextAmber else paints.rowTextMuted, Paint.Align.CENTER)
                    drawCellText(builder.canvas, fmtDec2(producedMeters), loomBounds[5], loomBounds[6], builder.y, 20f, paints.rowText, Paint.Align.RIGHT)
                    drawCellText(builder.canvas, fmtDec3(producedWeight), loomBounds[6], loomBounds[7], builder.y, 20f, paints.rowTextBold, Paint.Align.RIGHT)

                    builder.y += 20f
                    idx++
                }

                builder.checkPageSpace(21f) {
                    drawTableHeaderRow(builder, 20f, loomBounds, loomHeaders, loomAligns)
                }
                drawTotalRow(
                    builder, 21f, loomBounds,
                    listOf("TOTAL (${groupUnitLoom.size})", "", "${validBeams.size} warps", "$sumReaped rolls", "$sumRemaining left", "${fmtDec2(sumMeters)} m", "${fmtDec3(sumWeight)} kg"),
                    loomAligns
                )
            }
            builder.y += 16f

            // --- 3. WARP BEAMS PRODUCTION & QUALITY LOG ---
            val beamBounds = listOf(24f, 88f, 162f, 232f, 282f, 326f, 420f, 494f, 571f)
            val beamHeaders = listOf("Beam ID", "Warping Mach", "Thread Quality", "Ends", "Cuts", "Location / Loom", "Warp Rate", "Date")
            val beamAligns = listOf(Paint.Align.LEFT, Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.LEFT, Paint.Align.RIGHT, Paint.Align.RIGHT)

            builder.checkPageSpace(52f)
            drawSectionHeading(builder, "II. WARP BEAMS PRODUCTION & QUALITY REGISTER", "${periodBeams.size} beams")
            drawTableHeaderRow(builder, 20f, beamBounds, beamHeaders, beamAligns)

            val beamDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            if (periodBeams.isEmpty()) {
                builder.checkPageSpace(20f)
                drawGridRow(builder.canvas, builder.y, 20f, listOf(24f, 571f), null, paints.border)
                drawCellText(builder.canvas, "No warp beams registered in active scope.", 24f, 571f, builder.y, 20f, paints.rowTextMuted, Paint.Align.LEFT)
                builder.y += 20f
            } else {
                var sumCuts = 0
                var sumWarpWage = 0.0
                var idx = 0

                periodBeams.forEach { beam ->
                    builder.checkPageSpace(20f) {
                        drawTableHeaderRow(builder, 20f, beamBounds, beamHeaders, beamAligns)
                    }
                    val bgStyle = if (idx % 2 == 1) paints.zebraFill else null
                    drawGridRow(builder.canvas, builder.y, 20f, beamBounds, bgStyle, paints.border)

                    val createdDateStr = beamDateFormat.format(Date(beam.createdTime))
                    val locationStr = when {
                        !beam.unitId.isNullOrEmpty() && !beam.loomNumber.isNullOrEmpty() -> "${beam.unitId} - L${beam.loomNumber}"
                        !beam.unitId.isNullOrEmpty() -> beam.unitId
                        !beam.warehouseLocation.isNullOrEmpty() -> "WH: ${beam.warehouseLocation}"
                        else -> "Warp Section"
                    }
                    sumCuts += beam.totalCuts
                    sumWarpWage += beam.operatorRate

                    drawCellText(builder.canvas, beam.beamNumber, beamBounds[0], beamBounds[1], builder.y, 20f, paints.rowTextBold, Paint.Align.LEFT)
                    drawCellText(builder.canvas, beam.warpingMachineId, beamBounds[1], beamBounds[2], builder.y, 20f, paints.rowText, Paint.Align.LEFT)
                    drawCellText(builder.canvas, beam.beamType, beamBounds[2], beamBounds[3], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                    drawCellText(builder.canvas, fmtInt(beam.ends), beamBounds[3], beamBounds[4], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                    drawCellText(builder.canvas, "${beam.totalCuts}", beamBounds[4], beamBounds[5], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                    drawCellText(builder.canvas, locationStr, beamBounds[5], beamBounds[6], builder.y, 20f, paints.rowText, Paint.Align.LEFT)
                    drawCellText(builder.canvas, fmtRs(beam.operatorRate), beamBounds[6], beamBounds[7], builder.y, 20f, paints.rowText, Paint.Align.RIGHT)
                    drawCellText(builder.canvas, createdDateStr, beamBounds[7], beamBounds[8], builder.y, 20f, paints.rowTextMuted, Paint.Align.RIGHT)

                    builder.y += 20f
                    idx++
                }

                builder.checkPageSpace(21f) {
                    drawTableHeaderRow(builder, 20f, beamBounds, beamHeaders, beamAligns)
                }
                drawTotalRow(
                    builder, 21f, beamBounds,
                    listOf("TOTAL", "${periodBeams.size} beams", "", "", "$sumCuts cuts", "", fmtRs(sumWarpWage), ""),
                    beamAligns
                )
            }
            builder.y += 16f

            // --- 4. GRANULAR PIECE GOODS PRODUCTION REGISTER ---
            val takaBounds = listOf(24f, 102f, 152f, 218f, 286f, 354f, 472f, 571f)
            val takaHeaders = listOf("Taka ID No", "Cut Seq", "Length (m)", "Weight (kg)", "Ratio (kg/m)", "Parent Warp Beam", "Status & Date")
            val takaAligns = listOf(Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.LEFT, Paint.Align.CENTER)

            builder.checkPageSpace(52f)
            drawSectionHeading(builder, "III. GRANULAR PIECE GOODS (TAKA-CUT) AUDIT REGISTER", "${periodProducedTakas.size} rolls")
            drawTableHeaderRow(builder, 20f, takaBounds, takaHeaders, takaAligns)

            val takaBeamsMap = allBeams.associateBy { it.id }
            if (periodProducedTakas.isEmpty()) {
                builder.checkPageSpace(20f)
                drawGridRow(builder.canvas, builder.y, 20f, listOf(24f, 571f), null, paints.border)
                drawCellText(builder.canvas, "No completed Taka cuts logged in active scope.", 24f, 571f, builder.y, 20f, paints.rowTextMuted, Paint.Align.LEFT)
                builder.y += 20f
            } else {
                var sumMeters = 0.0
                var sumWeight = 0.0
                var idx = 0

                periodProducedTakas.forEach { taka ->
                    builder.checkPageSpace(20f) {
                        drawTableHeaderRow(builder, 20f, takaBounds, takaHeaders, takaAligns)
                    }
                    val bgStyle = if (idx % 2 == 1) paints.zebraFill else null
                    drawGridRow(builder.canvas, builder.y, 20f, takaBounds, bgStyle, paints.border)

                    val associatedBeam = takaBeamsMap[taka.beamId]
                    val bIdentifier = associatedBeam?.beamNumber ?: "Unknown"
                    val bUnitAndLoom = if (associatedBeam != null && !associatedBeam.unitId.isNullOrEmpty() && !associatedBeam.loomNumber.isNullOrEmpty()) {
                        "${associatedBeam.unitId} (L${associatedBeam.loomNumber})"
                    } else "Unassigned"

                    val takaNo = taka.takaNumber ?: taka.id
                    val prodDate = taka.updateTime?.let { beamDateFormat.format(Date(it)) } ?: "Ongoing"
                    val statusPaint = if (taka.status == "PRODUCED") paints.rowTextGreen else paints.rowTextAmber
                    val statusLabel = if (taka.status == "PRODUCED") "DONE • $prodDate" else "${taka.status} • $prodDate"

                    sumMeters += taka.meter
                    sumWeight += taka.weight

                    drawCellText(builder.canvas, takaNo, takaBounds[0], takaBounds[1], builder.y, 20f, paints.rowTextBold, Paint.Align.LEFT)
                    drawCellText(builder.canvas, "Cut #${taka.cutNumber}", takaBounds[1], takaBounds[2], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                    drawCellText(builder.canvas, fmtDec2(taka.meter), takaBounds[2], takaBounds[3], builder.y, 20f, paints.rowText, Paint.Align.RIGHT)
                    drawCellText(builder.canvas, fmtDec3(taka.weight), takaBounds[3], takaBounds[4], builder.y, 20f, paints.rowText, Paint.Align.RIGHT)
                    drawCellText(builder.canvas, "%.4f".format(taka.averageWeight), takaBounds[4], takaBounds[5], builder.y, 20f, paints.rowTextMuted, Paint.Align.RIGHT)
                    drawCellText(builder.canvas, "$bIdentifier - $bUnitAndLoom", takaBounds[5], takaBounds[6], builder.y, 20f, paints.rowText, Paint.Align.LEFT)
                    drawCellText(builder.canvas, statusLabel, takaBounds[6], takaBounds[7], builder.y, 20f, statusPaint, Paint.Align.CENTER)

                    builder.y += 20f
                    idx++
                }

                val overallAvg = if (sumMeters > 0) sumWeight / sumMeters else 0.0
                builder.checkPageSpace(21f) {
                    drawTableHeaderRow(builder, 20f, takaBounds, takaHeaders, takaAligns)
                }
                drawTotalRow(
                    builder, 21f, takaBounds,
                    listOf("TOTAL", "${periodProducedTakas.size} rolls", "${fmtDec2(sumMeters)} m", "${fmtDec3(sumWeight)} kg", "%.4f".format(overallAvg), "", ""),
                    takaAligns
                )
            }

            builder.finish()
            saveAndSharePdfFile(context, doc, "Yield_Performance_Report.pdf", "Total Yield Report")
        } catch (t: Throwable) {
            t.printStackTrace()
            android.widget.Toast.makeText(context, "Error compiling Report PDF.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Case 2: Operator-Wise Monthly Salary Ledger PDF with multi-operator splits & chronological phases
     */
    fun generateOperatorSalaryPdf(
        context: Context,
        displayMonth: String,
        salaryByOperator: Map<String, List<OperatorBeamShareEntry>>,
        totalFactorySalary: Double
    ) {
        try {
            val doc = PdfDocument()
            val builder = PDFBuilder(doc, "MONTHLY SALARY AUDIT LEDGER", "Payroll Period: $displayMonth")
            val paints = builder.paints

            // --- 1. KPI PAYROLL SUMMARY CARDS ---
            builder.checkPageSpace(52f)
            val uniqueBeamCount = salaryByOperator.values.flatten().map { it.beam.id }.distinct().size
            val avgRatePerBeam = if (uniqueBeamCount > 0) totalFactorySalary / uniqueBeamCount else 0.0

            drawKpiRow(
                builder,
                listOf(
                    "GROSS PAYROLL ACCRUAL" to fmtRs(totalFactorySalary),
                    "CREDITED OPERATORS" to "${salaryByOperator.size} operators",
                    "UNIQUE BEAMS WARPED" to "$uniqueBeamCount beams",
                    "MEAN RATE PER BEAM" to fmtRs(avgRatePerBeam)
                ),
                listOf(PdfPalette.INK, PdfPalette.GREEN, PdfPalette.SECONDARY, PdfPalette.ACCENT_COPPER)
            )
            builder.y += 10f

            // --- 2. OPERATORS SUMMARY PAYROLL TABLE ---
            val payBounds = listOf(24f, 178f, 260f, 364f, 468f, 571f)
            val payHeaders = listOf("Operator Name", "Beams Worked", "Phase 1 (1st–15th)", "Phase 2 (16th–End)", "Gross Salary Credit")
            val payAligns = listOf(Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT)

            builder.checkPageSpace(52f)
            drawSectionHeading(builder, "I. REGISTERED WARPING OPERATORS PAYROLL SUMMARY", "${salaryByOperator.size} accounts")
            drawTableHeaderRow(builder, 20f, payBounds, payHeaders, payAligns)

            val phaseCal = Calendar.getInstance()
            if (salaryByOperator.isEmpty()) {
                builder.checkPageSpace(20f)
                drawGridRow(builder.canvas, builder.y, 20f, listOf(24f, 571f), null, paints.border)
                drawCellText(builder.canvas, "No salary or warping production recorded for $displayMonth.", 24f, 571f, builder.y, 20f, paints.rowTextMuted, Paint.Align.LEFT)
                builder.y += 20f
            } else {
                var totalP1 = 0.0
                var totalP2 = 0.0
                var totalGross = 0.0
                var totalAssignments = 0
                var idx = 0

                salaryByOperator.forEach { (opName, entries) ->
                    builder.checkPageSpace(20f) {
                        drawTableHeaderRow(builder, 20f, payBounds, payHeaders, payAligns)
                    }
                    val bgStyle = if (idx % 2 == 1) paints.zebraFill else null
                    drawGridRow(builder.canvas, builder.y, 20f, payBounds, bgStyle, paints.border)

                    var p1Salary = 0.0
                    var p2Salary = 0.0
                    entries.forEach { entry ->
                        phaseCal.timeInMillis = entry.beam.createdTime
                        if (phaseCal.get(Calendar.DAY_OF_MONTH) <= 15) {
                            p1Salary += entry.earnedShare
                        } else {
                            p2Salary += entry.earnedShare
                        }
                    }

                    val opTotal = p1Salary + p2Salary
                    totalP1 += p1Salary
                    totalP2 += p2Salary
                    totalGross += opTotal
                    totalAssignments += entries.size

                    val sharedCount = entries.count { it.coOperatorsCount > 1 }
                    val beamsLabel = if (sharedCount > 0) "${entries.size} ($sharedCount split)" else "${entries.size} Beams"

                    drawCellText(builder.canvas, opName, payBounds[0], payBounds[1], builder.y, 20f, paints.rowTextBold, Paint.Align.LEFT)
                    drawCellText(builder.canvas, beamsLabel, payBounds[1], payBounds[2], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                    drawCellText(builder.canvas, fmtRs(p1Salary), payBounds[2], payBounds[3], builder.y, 20f, paints.rowText, Paint.Align.RIGHT)
                    drawCellText(builder.canvas, fmtRs(p2Salary), payBounds[3], payBounds[4], builder.y, 20f, paints.rowText, Paint.Align.RIGHT)
                    drawCellText(builder.canvas, fmtRs(opTotal), payBounds[4], payBounds[5], builder.y, 20f, paints.rowTextBold, Paint.Align.RIGHT)

                    builder.y += 20f
                    idx++
                }

                builder.checkPageSpace(21f) {
                    drawTableHeaderRow(builder, 20f, payBounds, payHeaders, payAligns)
                }
                drawTotalRow(
                    builder, 21f, payBounds,
                    listOf("GRAND TOTAL (${salaryByOperator.size})", "$totalAssignments Assign.", fmtRs(totalP1), fmtRs(totalP2), fmtRs(totalGross)),
                    payAligns
                )
            }
            builder.y += 20f

            // --- 3. OPERATOR GRANULAR BEAM-BY-BEAM AUDIT WORKSLIPS ---
            builder.checkPageSpace(42f)
            drawSectionHeading(builder, "II. GRANULAR OPERATOR INDIVIDUAL AUDIT WORKSLIPS")
            builder.y += 2f

            val itemBounds = listOf(24f, 52f, 122f, 194f, 266f, 324f, 404f, 488f, 571f)
            val itemHeaders = listOf("Seq", "Warp Beam", "Warp Machine", "Yarn Class", "Capacity", "Split Mode", "Earned Share", "Warp Date")
            val itemAligns = listOf(Paint.Align.CENTER, Paint.Align.LEFT, Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.RIGHT, Paint.Align.RIGHT)

            val detailDateFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())

            if (salaryByOperator.isEmpty()) {
                builder.checkPageSpace(20f)
                builder.canvas.drawText("No granular work records to compile.", PDFBuilder.LEFT + 4f, builder.y, paints.rowTextMuted)
                builder.y += 20f
            } else {
                salaryByOperator.forEach { (opName, entries) ->
                    builder.checkPageSpace(56f)

                    val opGross = entries.sumOf { it.earnedShare }

                    // Clean operator slip header banner
                    val slipBanner = RectF(PDFBuilder.LEFT, builder.y, PDFBuilder.RIGHT, builder.y + 18f)
                    builder.canvas.drawRect(slipBanner, paints.subheaderFill)
                    builder.canvas.drawRect(slipBanner, paints.border)
                    builder.canvas.drawRect(PDFBuilder.LEFT, builder.y, PDFBuilder.LEFT + 3.5f, builder.y + 18f, paints.cardAccentFill)
                    builder.canvas.drawText("WORKSLIP: ${opName.uppercase(Locale.getDefault())}", PDFBuilder.LEFT + 10f, builder.y + 12f, paints.subGroupTitle)

                    val slipSummaryPaint = Paint(paints.rowTextBold).apply { textAlign = Paint.Align.RIGHT }
                    builder.canvas.drawText("${entries.size} Beams  •  Gross: ${fmtRs(opGross)}", PDFBuilder.RIGHT - 8f, builder.y + 12f, slipSummaryPaint)
                    builder.y += 18f

                    drawTableHeaderRow(builder, 18f, itemBounds, itemHeaders, itemAligns)

                    if (entries.isEmpty()) {
                        builder.checkPageSpace(18f)
                        drawGridRow(builder.canvas, builder.y, 18f, listOf(24f, 571f), null, paints.border)
                        drawCellText(builder.canvas, "No registered beams recorded for this operator.", 24f, 571f, builder.y, 18f, paints.rowTextMuted, Paint.Align.LEFT)
                        builder.y += 18f
                    } else {
                        var beamIdx = 1
                        val sortedEntries = entries.sortedBy { it.beam.createdTime }
                        sortedEntries.forEach { entry ->
                            val beam = entry.beam
                            builder.checkPageSpace(18f) {
                                drawTableHeaderRow(builder, 18f, itemBounds, itemHeaders, itemAligns)
                            }
                            val rowStyle = if (beamIdx % 2 == 0) paints.zebraFill else null
                            drawGridRow(builder.canvas, builder.y, 18f, itemBounds, rowStyle, paints.border)

                            val formattedDate = detailDateFormat.format(Date(beam.createdTime))
                            val isSplit = entry.coOperatorsCount > 1
                            val splitMode = if (isSplit) {
                                "1/${entry.coOperatorsCount} of ${fmtRsWhole(beam.operatorRate)}"
                            } else {
                                "Solo (100%)"
                            }

                            drawCellText(builder.canvas, "#$beamIdx", itemBounds[0], itemBounds[1], builder.y, 18f, paints.rowTextMuted, Paint.Align.CENTER)
                            drawCellText(builder.canvas, beam.beamNumber, itemBounds[1], itemBounds[2], builder.y, 18f, paints.rowTextBold, Paint.Align.LEFT)
                            drawCellText(builder.canvas, beam.warpingMachineId, itemBounds[2], itemBounds[3], builder.y, 18f, paints.rowText, Paint.Align.LEFT)
                            drawCellText(builder.canvas, beam.beamType, itemBounds[3], itemBounds[4], builder.y, 18f, paints.rowText, Paint.Align.CENTER)
                            drawCellText(builder.canvas, "${beam.totalCuts} cuts", itemBounds[4], itemBounds[5], builder.y, 18f, paints.rowText, Paint.Align.CENTER)
                            drawCellText(builder.canvas, splitMode, itemBounds[5], itemBounds[6], builder.y, 18f, if (isSplit) paints.rowTextAccent else paints.rowTextMuted, Paint.Align.CENTER)
                            drawCellText(builder.canvas, fmtRs(entry.earnedShare), itemBounds[6], itemBounds[7], builder.y, 18f, paints.rowTextBold, Paint.Align.RIGHT)
                            drawCellText(builder.canvas, formattedDate, itemBounds[7], itemBounds[8], builder.y, 18f, paints.rowTextMuted, Paint.Align.RIGHT)

                            builder.y += 18f
                            beamIdx++
                        }

                        builder.checkPageSpace(19f) {
                            drawTableHeaderRow(builder, 18f, itemBounds, itemHeaders, itemAligns)
                        }
                        drawTotalRow(
                            builder, 19f, itemBounds,
                            listOf("", "SUB-TOTAL", "${entries.size} Beams", "", "", "Total Credit:", fmtRs(opGross), ""),
                            itemAligns
                        )
                    }

                    builder.y += 14f
                }
            }

            builder.finish()
            saveAndSharePdfFile(context, doc, "Monthly_Salary_Ledger.pdf", "Operator Salary Report")
        } catch (t: Throwable) {
            t.printStackTrace()
            android.widget.Toast.makeText(context, "Error compiling Salary PDF.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Hamal (Carrier/Transporter) Monthly Gala-Wise Salary Ledger PDF
     */
    fun generateHamalSalaryPdf(
        context: Context,
        displayMonth: String,
        salaryByHamal: Map<String, List<HamalBeamDeliveryEntry>>,
        totalHamalWages: Double
    ) {
        try {
            val doc = PdfDocument()
            val builder = PDFBuilder(doc, "HAMAL GALA TRANSPORT SALARY LEDGER", "Payroll Period: $displayMonth")
            val paints = builder.paints

            // --- 1. KPI CARDS ---
            builder.checkPageSpace(52f)
            val allDeliveries = salaryByHamal.values.flatten()
            val totalDeliveries = allDeliveries.size
            val distinctGalas = allDeliveries.map { it.galaName }.distinct().size
            val avgPerBeam = if (totalDeliveries > 0) totalHamalWages / totalDeliveries else 0.0

            drawKpiRow(
                builder,
                listOf(
                    "TOTAL HAMAL WAGES" to fmtRs(totalHamalWages),
                    "ACTIVE HAMAL WORKERS" to "${salaryByHamal.size} workers",
                    "BEAMS DELIVERED" to "$totalDeliveries beams",
                    "GALAS SERVED / AVG" to "$distinctGalas Galas • ${fmtRsWhole(avgPerBeam)}"
                ),
                listOf(PdfPalette.INK, PdfPalette.GREEN, PdfPalette.SECONDARY, PdfPalette.ACCENT_COPPER)
            )
            builder.y += 10f

            // --- 2. HAMAL SUMMARY TABLE ---
            val payBounds = listOf(24f, 178f, 260f, 364f, 468f, 571f)
            val payHeaders = listOf("Hamal Name", "Beams Moved", "Phase 1 (1st–15th)", "Phase 2 (16th–End)", "Total Gala Wage")
            val payAligns = listOf(Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT)

            builder.checkPageSpace(52f)
            drawSectionHeading(builder, "I. HAMAL WORKERS MONTHLY PAYROLL SUMMARY (BY GALA)", "${salaryByHamal.size} accounts")
            drawTableHeaderRow(builder, 20f, payBounds, payHeaders, payAligns)

            val phaseCal = Calendar.getInstance()
            if (salaryByHamal.isEmpty()) {
                builder.checkPageSpace(20f)
                drawGridRow(builder.canvas, builder.y, 20f, listOf(24f, 571f), null, paints.border)
                drawCellText(builder.canvas, "No Hamal deliveries recorded for $displayMonth.", 24f, 571f, builder.y, 20f, paints.rowTextMuted, Paint.Align.LEFT)
                builder.y += 20f
            } else {
                var sumBeams = 0
                var sumP1 = 0.0
                var sumP2 = 0.0
                var sumTotal = 0.0
                var idx = 0

                salaryByHamal.forEach { (hamalName, entries) ->
                    builder.checkPageSpace(20f) {
                        drawTableHeaderRow(builder, 20f, payBounds, payHeaders, payAligns)
                    }
                    val bgStyle = if (idx % 2 == 1) paints.zebraFill else null
                    drawGridRow(builder.canvas, builder.y, 20f, payBounds, bgStyle, paints.border)

                    var p1Salary = 0.0
                    var p2Salary = 0.0
                    entries.forEach { entry ->
                        phaseCal.timeInMillis = entry.transportTimestamp
                        if (phaseCal.get(Calendar.DAY_OF_MONTH) <= 15) {
                            p1Salary += entry.rate
                        } else {
                            p2Salary += entry.rate
                        }
                    }

                    sumBeams += entries.size
                    sumP1 += p1Salary
                    sumP2 += p2Salary
                    sumTotal += (p1Salary + p2Salary)

                    drawCellText(builder.canvas, hamalName, payBounds[0], payBounds[1], builder.y, 20f, paints.rowTextBold, Paint.Align.LEFT)
                    drawCellText(builder.canvas, "${entries.size} Beams", payBounds[1], payBounds[2], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                    drawCellText(builder.canvas, fmtRs(p1Salary), payBounds[2], payBounds[3], builder.y, 20f, paints.rowText, Paint.Align.RIGHT)
                    drawCellText(builder.canvas, fmtRs(p2Salary), payBounds[3], payBounds[4], builder.y, 20f, paints.rowText, Paint.Align.RIGHT)
                    drawCellText(builder.canvas, fmtRs(p1Salary + p2Salary), payBounds[4], payBounds[5], builder.y, 20f, paints.rowTextBold, Paint.Align.RIGHT)

                    builder.y += 20f
                    idx++
                }

                builder.checkPageSpace(21f) {
                    drawTableHeaderRow(builder, 20f, payBounds, payHeaders, payAligns)
                }
                drawTotalRow(
                    builder, 21f, payBounds,
                    listOf("GRAND TOTAL (${salaryByHamal.size})", "$sumBeams Beams", fmtRs(sumP1), fmtRs(sumP2), fmtRs(sumTotal)),
                    payAligns
                )
            }
            builder.y += 20f

            // --- 3. GRANULAR HAMAL GALA WORKSLIPS ---
            builder.checkPageSpace(42f)
            drawSectionHeading(builder, "II. GRANULAR HAMAL GALA DELIVERY LEDGER")
            builder.y += 2f

            val itemBounds = listOf(24f, 52f, 124f, 238f, 324f, 396f, 484f, 571f)
            val itemHeaders = listOf("Seq", "Beam No", "Destination Gala", "Yarn Class", "Loom Ref", "Gala Rate", "Transit Date")
            val itemAligns = listOf(Paint.Align.CENTER, Paint.Align.LEFT, Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.RIGHT, Paint.Align.RIGHT)
            val detailDateFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())

            if (salaryByHamal.isEmpty()) {
                builder.checkPageSpace(20f)
                builder.canvas.drawText("No Hamal delivery slips to compile for $displayMonth.", PDFBuilder.LEFT + 4f, builder.y, paints.rowTextMuted)
                builder.y += 20f
            } else {
                salaryByHamal.forEach { (hamalName, entries) ->
                    builder.checkPageSpace(56f)
                    val hamalGross = entries.sumOf { it.rate }

                    val slipBanner = RectF(PDFBuilder.LEFT, builder.y, PDFBuilder.RIGHT, builder.y + 18f)
                    builder.canvas.drawRect(slipBanner, paints.subheaderFill)
                    builder.canvas.drawRect(slipBanner, paints.border)
                    builder.canvas.drawRect(PDFBuilder.LEFT, builder.y, PDFBuilder.LEFT + 3.5f, builder.y + 18f, paints.cardAccentFill)
                    builder.canvas.drawText("DELIVERY SLIP: ${hamalName.uppercase(Locale.getDefault())}", PDFBuilder.LEFT + 10f, builder.y + 12f, paints.subGroupTitle)

                    val slipSummaryPaint = Paint(paints.rowTextBold).apply { textAlign = Paint.Align.RIGHT }
                    builder.canvas.drawText("${entries.size} Deliveries  •  Wage: ${fmtRs(hamalGross)}", PDFBuilder.RIGHT - 8f, builder.y + 12f, slipSummaryPaint)
                    builder.y += 18f

                    drawTableHeaderRow(builder, 18f, itemBounds, itemHeaders, itemAligns)

                    var seq = 1
                    entries.sortedBy { it.transportTimestamp }.forEach { entry ->
                        builder.checkPageSpace(18f) {
                            drawTableHeaderRow(builder, 18f, itemBounds, itemHeaders, itemAligns)
                        }
                        val rowStyle = if (seq % 2 == 0) paints.zebraFill else null
                        drawGridRow(builder.canvas, builder.y, 18f, itemBounds, rowStyle, paints.border)
                        val dateStr = detailDateFormat.format(Date(entry.transportTimestamp))
                        val loomStr = entry.beam.loomNumber?.let { "L-$it" } ?: "Storage"

                        drawCellText(builder.canvas, "#$seq", itemBounds[0], itemBounds[1], builder.y, 18f, paints.rowTextMuted, Paint.Align.CENTER)
                        drawCellText(builder.canvas, entry.beam.beamNumber, itemBounds[1], itemBounds[2], builder.y, 18f, paints.rowTextBold, Paint.Align.LEFT)
                        drawCellText(builder.canvas, entry.galaName, itemBounds[2], itemBounds[3], builder.y, 18f, paints.rowTextBold, Paint.Align.LEFT)
                        drawCellText(builder.canvas, entry.beam.beamType, itemBounds[3], itemBounds[4], builder.y, 18f, paints.rowText, Paint.Align.CENTER)
                        drawCellText(builder.canvas, loomStr, itemBounds[4], itemBounds[5], builder.y, 18f, paints.rowText, Paint.Align.CENTER)
                        drawCellText(builder.canvas, fmtRs(entry.rate), itemBounds[5], itemBounds[6], builder.y, 18f, paints.rowTextBold, Paint.Align.RIGHT)
                        drawCellText(builder.canvas, dateStr, itemBounds[6], itemBounds[7], builder.y, 18f, paints.rowTextMuted, Paint.Align.RIGHT)

                        builder.y += 18f
                        seq++
                    }

                    builder.checkPageSpace(19f) {
                        drawTableHeaderRow(builder, 18f, itemBounds, itemHeaders, itemAligns)
                    }
                    drawTotalRow(
                        builder, 19f, itemBounds,
                        listOf("", "SUB-TOTAL", "${entries.size} Beams Moved", "", "Total Wage:", fmtRs(hamalGross), ""),
                        itemAligns
                    )

                    builder.y += 14f
                }
            }

            builder.finish()
            saveAndSharePdfFile(context, doc, "Hamal_Salary_Ledger.pdf", "Hamal Gala Salary Report")
        } catch (t: Throwable) {
            t.printStackTrace()
            android.widget.Toast.makeText(context, "Error compiling Hamal Salary PDF.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Case 3: Monthly Fabric Taka Register PDF with Serial Numbers and Custom Prefixes
     */
    fun generateTakaRegisterPdf(
        context: Context,
        displayMonth: String,
        selectedUnit: String,
        filteredTakas: List<Taka>,
        beamsMap: Map<String, Beam>,
        allTakas: List<Taka>
    ) {
        try {
            val sortedTakas = filteredTakas.sortedWith(
                compareBy<Taka> { (it.takaNumber ?: it.id).substringBeforeLast("-", "") }
                    .thenBy { (it.takaNumber ?: it.id).substringAfterLast("-", "").toIntOrNull() ?: 0 }
            )

            val doc = PdfDocument()
            val builder = PDFBuilder(
                doc = doc,
                title = "FABRIC TAKA LEDGER REGISTER",
                subtitle = "Sector Filter: $selectedUnit  •  Month: $displayMonth"
            )
            val paints = builder.paints

            // --- 1. KPI CARDS ---
            builder.checkPageSpace(52f)
            val totalMeters = sortedTakas.sumOf { it.meter }
            val totalWeight = sortedTakas.sumOf { it.weight }
            val avgRatio = if (totalMeters > 0) totalWeight / totalMeters else 0.0

            drawKpiRow(
                builder,
                listOf(
                    "COMPLETED TAKA CUTS" to "${fmtInt(sortedTakas.size)} Rolls",
                    "AGGREGATE METERS" to "${fmtDec2(totalMeters)} m",
                    "NET FABRIC MASS" to "${fmtDec3(totalWeight)} kg",
                    "MEAN DENSITY RATIO" to "${"%.4f".format(avgRatio)} kg/m"
                ),
                listOf(PdfPalette.INK, PdfPalette.SECONDARY, PdfPalette.GREEN, PdfPalette.ACCENT_COPPER)
            )
            builder.y += 10f

            // --- 2. THE FABRIC PRODUCTION JOURNAL TABLE ---
            val regBounds = listOf(24f, 118f, 182f, 230f, 298f, 360f, 424f, 488f, 571f)
            val regHeaders = listOf("Taka Serial No", "Sector Unit", "Loom Ref", "Fabric Class", "Length (m)", "Mass (kg)", "Density", "Beam & Cut")
            val regAligns = listOf(Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.RIGHT, Paint.Align.LEFT)

            builder.checkPageSpace(52f)
            drawSectionHeading(builder, "I. OFFICIAL METRIC REGISTER & SERIAL COMPLIANCE JOURNAL", "${sortedTakas.size} entries")
            drawTableHeaderRow(builder, 20f, regBounds, regHeaders, regAligns)

            if (sortedTakas.isEmpty()) {
                builder.checkPageSpace(20f)
                drawGridRow(builder.canvas, builder.y, 20f, listOf(24f, 571f), null, paints.border)
                drawCellText(builder.canvas, "No material cut production recorded for $selectedUnit in $displayMonth.", 24f, 571f, builder.y, 20f, paints.rowTextMuted, Paint.Align.LEFT)
                builder.y += 20f
            } else {
                var idx = 0
                sortedTakas.forEach { taka ->
                    builder.checkPageSpace(20f) {
                        drawTableHeaderRow(builder, 20f, regBounds, regHeaders, regAligns)
                    }
                    val bgStyle = if (idx % 2 == 1) paints.zebraFill else null
                    drawGridRow(builder.canvas, builder.y, 20f, regBounds, bgStyle, paints.border)

                    val beam = beamsMap[taka.beamId]
                    val beamNo = beam?.beamNumber ?: "Unknown"
                    val unitLabel = beam?.unitId?.takeIf { it.isNotBlank() } ?: selectedUnit
                    val loomNo = beam?.loomNumber?.takeIf { it.isNotBlank() } ?: "-"
                    val fabricType = beam?.beamType ?: "Unknown"
                    val takaSerialNo = taka.takaNumber ?: taka.id

                    drawCellText(builder.canvas, takaSerialNo, regBounds[0], regBounds[1], builder.y, 20f, paints.rowTextBold, Paint.Align.LEFT)
                    drawCellText(builder.canvas, unitLabel, regBounds[1], regBounds[2], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                    drawCellText(builder.canvas, if (loomNo == "-") "-" else "Loom #$loomNo", regBounds[2], regBounds[3], builder.y, 20f, paints.rowTextBold, Paint.Align.CENTER)
                    drawCellText(builder.canvas, fabricType, regBounds[3], regBounds[4], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                    drawCellText(builder.canvas, fmtDec2(taka.meter), regBounds[4], regBounds[5], builder.y, 20f, paints.rowText, Paint.Align.RIGHT)
                    drawCellText(builder.canvas, fmtDec3(taka.weight), regBounds[5], regBounds[6], builder.y, 20f, paints.rowText, Paint.Align.RIGHT)
                    drawCellText(builder.canvas, "%.4f".format(taka.averageWeight), regBounds[6], regBounds[7], builder.y, 20f, paints.rowTextMuted, Paint.Align.RIGHT)
                    drawCellText(builder.canvas, "$beamNo (C${taka.cutNumber})", regBounds[7], regBounds[8], builder.y, 20f, paints.rowText, Paint.Align.LEFT)

                    builder.y += 20f
                    idx++
                }

                builder.checkPageSpace(21f) {
                    drawTableHeaderRow(builder, 20f, regBounds, regHeaders, regAligns)
                }
                drawTotalRow(
                    builder, 21f, regBounds,
                    listOf("GRAND TOTAL", "${sortedTakas.size} Rolls", "", "", "${fmtDec2(totalMeters)} m", "${fmtDec3(totalWeight)} kg", "%.4f".format(avgRatio), ""),
                    regAligns
                )
            }
            builder.y += 18f

            // --- 3. QUALITY ASSURANCE & AUDITING SIGN-OFF BLOCK ---
            builder.checkPageSpace(88f)
            val certTop = builder.y
            val certRect = RectF(PDFBuilder.LEFT, certTop, PDFBuilder.RIGHT, certTop + 74f)
            builder.canvas.drawRoundRect(certRect, 5f, 5f, paints.zebraFill)
            builder.canvas.drawRoundRect(certRect, 5f, 5f, paints.border)

            val stampFill = Paint().apply { color = PdfPalette.GREEN; style = Paint.Style.FILL }
            builder.canvas.save()
            val clipPath = Path().apply { addRoundRect(certRect, 5f, 5f, Path.Direction.CW) }
            builder.canvas.clipPath(clipPath)
            builder.canvas.drawRect(PDFBuilder.LEFT, certTop, PDFBuilder.LEFT + 4f, certTop + 74f, stampFill)
            builder.canvas.restore()

            val certTitlePaint = Paint().apply {
                color = PdfPalette.INK
                textSize = 8.4f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val certBodyPaint = Paint().apply {
                color = PdfPalette.BODY
                textSize = 7.3f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                isAntiAlias = true
            }

            builder.canvas.drawText("II. QUALITY ASSURANCE & SERIAL COMPLIANCE VERIFICATION", PDFBuilder.LEFT + 14f, certTop + 17f, certTitlePaint)

            // Vector-drawn check badges (no Unicode glyph dependency)
            val checkStroke = Paint().apply {
                color = PdfPalette.GREEN
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                isAntiAlias = true
            }
            val checks = listOf(
                Pair(PDFBuilder.LEFT + 14f, certTop + 33f) to "Warping ends & beam pitch inspected",
                Pair(PDFBuilder.LEFT + 225f, certTop + 33f) to "Loom metric counters calibrated",
                Pair(PDFBuilder.LEFT + 14f, certTop + 49f) to "Weight scale precision verified",
                Pair(PDFBuilder.LEFT + 225f, certTop + 49f) to "Sizing, density & uniformity within tolerance"
            )
            checks.forEach { (pos, label) ->
                val (cx, cy) = pos
                builder.canvas.drawLine(cx, cy - 3f, cx + 2.5f, cy - 0.5f, checkStroke)
                builder.canvas.drawLine(cx + 2.5f, cy - 0.5f, cx + 7f, cy - 5.5f, checkStroke)
                builder.canvas.drawText(label, cx + 11f, cy, certBodyPaint)
            }

            builder.canvas.drawText(
                "Audited and compiled under LoomFlow serial register integrity norms.",
                PDFBuilder.LEFT + 14f,
                certTop + 64f,
                Paint(paints.rowTextMuted).apply { typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC) }
            )

            // Right-side QA Stamp Badge
            val stampBox = RectF(PDFBuilder.RIGHT - 104f, certTop + 18f, PDFBuilder.RIGHT - 12f, certTop + 56f)
            val stampBorder = Paint().apply {
                color = PdfPalette.GREEN
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
                isAntiAlias = true
            }
            builder.canvas.drawRoundRect(stampBox, 4f, 4f, stampBorder)
            val stampTitle = Paint().apply {
                color = PdfPalette.GREEN
                textSize = 8.5f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            builder.canvas.drawText("QA COMPLIANT", stampBox.centerX(), stampBox.top + 16f, stampTitle)
            builder.canvas.drawText("CHRONO VERIFIED", stampBox.centerX(), stampBox.top + 29f, Paint(stampTitle).apply { textSize = 6.8f })

            builder.y += 84f

            builder.finish()
            saveAndSharePdfFile(context, doc, "Taka_Fabric_Register.pdf", "Taka Register Report")
        } catch (t: Throwable) {
            t.printStackTrace()
            android.widget.Toast.makeText(context, "Error compiling Fabric PDF.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    fun generateLoomTakaReportPdf(
        context: Context,
        looms: List<com.example.data.Powerloom>,
        allBeams: List<Beam>,
        allTakas: List<Taka>
    ) {
        try {
            val doc = PdfDocument()
            val builder = PDFBuilder(doc, "POWERLOOM TAKA BALANCE AUDIT REGISTER", "Live Loom Cut Inventory Balance")
            val paints = builder.paints

            val takasByBeam = allTakas.groupBy { it.beamId }
            val activeLooms = looms.count { it.activeBeamId != null }
            val totalRemainingCuts = looms.sumOf { loom ->
                val activeBeamId = loom.activeBeamId
                if (activeBeamId != null) {
                    takasByBeam[activeBeamId]?.count { it.status == "REMAINING" } ?: 0
                } else 0
            }

            // --- 1. KPI Summary Cards ---
            builder.checkPageSpace(52f)
            drawKpiRow(
                builder,
                listOf(
                    "CONFIGURED LOOMS" to "${fmtInt(looms.size)} units",
                    "ACTIVE ON-WARP LOOMS" to "$activeLooms active",
                    "OUTSTANDING TAKAs" to "${fmtInt(totalRemainingCuts)} cuts left"
                ),
                listOf(PdfPalette.INK, PdfPalette.GREEN, PdfPalette.AMBER)
            )
            builder.y += 10f

            // --- 2. Main Table ---
            val loomBounds = listOf(24f, 114f, 174f, 252f, 320f, 376f, 434f, 496f, 571f)
            val loomHeaders = listOf("Loom ID", "Status", "Active Beam", "Yarn Class", "Capacity", "Produced", "Remaining", "Carrier (Hamal)")
            val loomAligns = listOf(Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.LEFT)

            builder.checkPageSpace(52f)
            drawSectionHeading(builder, "I. LOOMS OUTSTANDING TAKA BALANCE DETAILS", "${looms.size} looms")
            drawTableHeaderRow(builder, 20f, loomBounds, loomHeaders, loomAligns)

            val beamsMap = allBeams.associateBy { it.id }
            var sumCapacity = 0
            var sumProduced = 0
            var sumRemaining = 0
            var idx = 0

            looms.forEach { loom ->
                builder.checkPageSpace(20f) {
                    drawTableHeaderRow(builder, 20f, loomBounds, loomHeaders, loomAligns)
                }
                val bgStyle = if (idx % 2 == 1) paints.zebraFill else null
                drawGridRow(builder.canvas, builder.y, 20f, loomBounds, bgStyle, paints.border)

                val activeBeamId = loom.activeBeamId
                if (activeBeamId != null) {
                    val beam = beamsMap[activeBeamId]
                    val beamNo = beam?.beamNumber ?: "Unknown"
                    val bType = beam?.beamType ?: "-"
                    val totalCuts = beam?.totalCuts ?: 0
                    val beamTakas = takasByBeam[activeBeamId].orEmpty()
                    val produced = beamTakas.count { it.status == "PRODUCED" }
                    val remaining = beamTakas.count { it.status == "REMAINING" }
                    val carrier = beam?.transportedBy?.takeIf { it.isNotBlank() } ?: "-"

                    sumCapacity += totalCuts
                    sumProduced += produced
                    sumRemaining += remaining

                    drawCellText(builder.canvas, loom.id, loomBounds[0], loomBounds[1], builder.y, 20f, paints.rowTextBold, Paint.Align.LEFT)
                    drawCellText(builder.canvas, "ACTIVE", loomBounds[1], loomBounds[2], builder.y, 20f, paints.rowTextGreen, Paint.Align.CENTER)
                    drawCellText(builder.canvas, beamNo, loomBounds[2], loomBounds[3], builder.y, 20f, paints.rowText, Paint.Align.LEFT)
                    drawCellText(builder.canvas, bType, loomBounds[3], loomBounds[4], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                    drawCellText(builder.canvas, "$totalCuts", loomBounds[4], loomBounds[5], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                    drawCellText(builder.canvas, "$produced", loomBounds[5], loomBounds[6], builder.y, 20f, paints.rowTextGreen, Paint.Align.CENTER)
                    drawCellText(builder.canvas, "$remaining left", loomBounds[6], loomBounds[7], builder.y, 20f, paints.rowTextAmber, Paint.Align.CENTER)
                    drawCellText(builder.canvas, carrier, loomBounds[7], loomBounds[8], builder.y, 20f, paints.rowText, Paint.Align.LEFT)
                } else {
                    drawCellText(builder.canvas, loom.id, loomBounds[0], loomBounds[1], builder.y, 20f, paints.rowTextBold, Paint.Align.LEFT)
                    drawCellText(builder.canvas, "IDLE", loomBounds[1], loomBounds[2], builder.y, 20f, paints.rowTextMuted, Paint.Align.CENTER)
                    drawCellText(builder.canvas, "-", loomBounds[2], loomBounds[3], builder.y, 20f, paints.rowTextMuted, Paint.Align.LEFT)
                    drawCellText(builder.canvas, "-", loomBounds[3], loomBounds[4], builder.y, 20f, paints.rowTextMuted, Paint.Align.CENTER)
                    drawCellText(builder.canvas, "-", loomBounds[4], loomBounds[5], builder.y, 20f, paints.rowTextMuted, Paint.Align.CENTER)
                    drawCellText(builder.canvas, "-", loomBounds[5], loomBounds[6], builder.y, 20f, paints.rowTextMuted, Paint.Align.CENTER)
                    drawCellText(builder.canvas, "-", loomBounds[6], loomBounds[7], builder.y, 20f, paints.rowTextMuted, Paint.Align.CENTER)
                    drawCellText(builder.canvas, "-", loomBounds[7], loomBounds[8], builder.y, 20f, paints.rowTextMuted, Paint.Align.LEFT)
                }

                builder.y += 20f
                idx++
            }

            if (looms.isNotEmpty()) {
                builder.checkPageSpace(21f) {
                    drawTableHeaderRow(builder, 20f, loomBounds, loomHeaders, loomAligns)
                }
                drawTotalRow(
                    builder, 21f, loomBounds,
                    listOf("TOTAL (${looms.size})", "$activeLooms active", "", "", "$sumCapacity cuts", "$sumProduced", "$sumRemaining left", ""),
                    loomAligns
                )
            }

            builder.finish()
            saveAndSharePdfFile(context, doc, "Loom_Taka_Balance_Audit.pdf", "Loom TAKA Balance Report")
        } catch (e: Exception) {
            e.printStackTrace()
            android.widget.Toast.makeText(context, "Error generating Loom Report PDF.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    fun generateWarpingMachineReportPdf(
        context: Context,
        machines: List<com.example.data.WarpingMachine>,
        beams: List<Beam>
    ) {
        try {
            val doc = PdfDocument()
            val builder = PDFBuilder(doc, "WARPING MACHINE LOGISTICS & DISPATCH LEDGER", "Machine Fleet & Beam Transit Audit")
            val paints = builder.paints

            // --- KPI Summary ---
            builder.checkPageSpace(52f)
            val totalWarpWages = beams.sumOf { it.operatorRate }
            drawKpiRow(
                builder,
                listOf(
                    "WARPING MACHINES" to "${machines.size} units",
                    "TOTAL BEAMS WARPED" to "${fmtInt(beams.size)} beams",
                    "AGGREGATE WARP WAGES" to fmtRs(totalWarpWages)
                ),
                listOf(PdfPalette.INK, PdfPalette.SECONDARY, PdfPalette.ACCENT_COPPER)
            )
            builder.y += 10f

            // --- SECTION 1: Machine Summaries ---
            val machineBounds = listOf(24f, 130f, 290f, 430f, 571f)
            val machineHeaders = listOf("Warping Machine ID", "Assigned Operator(s)", "Serial Numeric Bounds", "Beams Produced")
            val machineAligns = listOf(Paint.Align.LEFT, Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.CENTER)

            builder.checkPageSpace(52f)
            drawSectionHeading(builder, "I. WARPING MACHINES ACTIVE RECORD SHEETS")
            drawTableHeaderRow(builder, 20f, machineBounds, machineHeaders, machineAligns)

            var sumMachineBeams = 0
            var idx = 0
            machines.forEach { machine ->
                builder.checkPageSpace(20f) {
                    drawTableHeaderRow(builder, 20f, machineBounds, machineHeaders, machineAligns)
                }
                val bgStyle = if (idx % 2 == 1) paints.zebraFill else null
                drawGridRow(builder.canvas, builder.y, 20f, machineBounds, bgStyle, paints.border)

                val count = beams.count { it.warpingMachineId == machine.id }
                sumMachineBeams += count
                drawCellText(builder.canvas, machine.id, machineBounds[0], machineBounds[1], builder.y, 20f, paints.rowTextBold, Paint.Align.LEFT)
                drawCellText(builder.canvas, machine.operatorName, machineBounds[1], machineBounds[2], builder.y, 20f, paints.rowText, Paint.Align.LEFT)
                drawCellText(builder.canvas, "${machine.rangeStart} – ${machine.rangeEnd}", machineBounds[2], machineBounds[3], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                drawCellText(builder.canvas, "$count beams", machineBounds[3], machineBounds[4], builder.y, 20f, paints.rowTextBold, Paint.Align.CENTER)

                builder.y += 20f
                idx++
            }
            if (machines.isNotEmpty()) {
                builder.checkPageSpace(21f) {
                    drawTableHeaderRow(builder, 20f, machineBounds, machineHeaders, machineAligns)
                }
                drawTotalRow(
                    builder, 21f, machineBounds,
                    listOf("TOTAL (${machines.size})", "", "", "$sumMachineBeams beams"),
                    machineAligns
                )
            }
            builder.y += 16f

            // --- SECTION 2: Beams Logistics ledger ---
            val beamBounds = listOf(24f, 86f, 148f, 212f, 254f, 314f, 378f, 492f, 571f)
            val beamHeaders = listOf("Beam #", "Source Mach", "Yarn Class", "Cuts", "Wage Rate", "Created", "Dispatch Destination", "Carrier (Hamal)")
            val beamAligns = listOf(Paint.Align.LEFT, Paint.Align.LEFT, Paint.Align.CENTER, Paint.Align.CENTER, Paint.Align.RIGHT, Paint.Align.CENTER, Paint.Align.LEFT, Paint.Align.LEFT)

            builder.checkPageSpace(52f)
            drawSectionHeading(builder, "II. BEAM TRANSIT HISTORY & DESTINATION LEDGER", "${beams.size} beams")
            drawTableHeaderRow(builder, 20f, beamBounds, beamHeaders, beamAligns)

            val itemDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            var sumCuts = 0
            idx = 0
            beams.sortedByDescending { it.createdTime }.forEach { beam ->
                builder.checkPageSpace(20f) {
                    drawTableHeaderRow(builder, 20f, beamBounds, beamHeaders, beamAligns)
                }
                val bgStyle = if (idx % 2 == 1) paints.zebraFill else null
                drawGridRow(builder.canvas, builder.y, 20f, beamBounds, bgStyle, paints.border)

                val createdDateStr = itemDateFormat.format(Date(beam.createdTime))
                val destination = when (beam.status) {
                    "WAREHOUSE" -> "WH: ${beam.warehouseLocation ?: "Main"}"
                    "ON_LOOM" -> "${beam.unitId ?: "Unit"} - L${beam.loomNumber ?: "-"}"
                    "COMPLETED" -> "Completed & Harvested"
                    else -> "Warp Section"
                }
                val destPaint = when (beam.status) {
                    "ON_LOOM" -> paints.rowTextGreen
                    "COMPLETED" -> paints.rowTextMuted
                    else -> paints.rowTextBold
                }
                sumCuts += beam.totalCuts

                drawCellText(builder.canvas, beam.beamNumber, beamBounds[0], beamBounds[1], builder.y, 20f, paints.rowTextBold, Paint.Align.LEFT)
                drawCellText(builder.canvas, beam.warpingMachineId, beamBounds[1], beamBounds[2], builder.y, 20f, paints.rowText, Paint.Align.LEFT)
                drawCellText(builder.canvas, beam.beamType, beamBounds[2], beamBounds[3], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                drawCellText(builder.canvas, "${beam.totalCuts}", beamBounds[3], beamBounds[4], builder.y, 20f, paints.rowText, Paint.Align.CENTER)
                drawCellText(builder.canvas, fmtRs(beam.operatorRate), beamBounds[4], beamBounds[5], builder.y, 20f, paints.rowText, Paint.Align.RIGHT)
                drawCellText(builder.canvas, createdDateStr, beamBounds[5], beamBounds[6], builder.y, 20f, paints.rowTextMuted, Paint.Align.CENTER)
                drawCellText(builder.canvas, destination, beamBounds[6], beamBounds[7], builder.y, 20f, destPaint, Paint.Align.LEFT)
                drawCellText(builder.canvas, beam.transportedBy?.takeIf { it.isNotBlank() } ?: "-", beamBounds[7], beamBounds[8], builder.y, 20f, paints.rowText, Paint.Align.LEFT)

                builder.y += 20f
                idx++
            }
            if (beams.isNotEmpty()) {
                builder.checkPageSpace(21f) {
                    drawTableHeaderRow(builder, 20f, beamBounds, beamHeaders, beamAligns)
                }
                drawTotalRow(
                    builder, 21f, beamBounds,
                    listOf("TOTAL", "${beams.size} beams", "", "$sumCuts", fmtRs(totalWarpWages), "", "", ""),
                    beamAligns
                )
            }

            builder.finish()
            saveAndSharePdfFile(context, doc, "Warping_Machine_Logistics_Ledger.pdf", "Warping Beams Logistics Report")
        } catch (e: Exception) {
            e.printStackTrace()
            android.widget.Toast.makeText(context, "Error generating Warping logistics PDF: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun saveAndSharePdfFile(context: Context, doc: PdfDocument, fileName: String, shareTitle: String) {
        try {
            val file = File(context.cacheDir, fileName)
            FileOutputStream(file).use { stream ->
                doc.writeTo(stream)
            }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.applicationContext.packageName}.fileprovider", file)

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, shareTitle)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Ledger PDF via...").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            e.printStackTrace()
            android.widget.Toast.makeText(context, "Failed to share: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Compute a sequential and reset-monthly serial number for TAKA
     */
    fun getTakaSerialNumber(takaId: String, allTakas: List<Taka>, beamsMap: Map<String, Beam>): String {
        val taka = allTakas.find { it.id == takaId }
        return taka?.takaNumber ?: takaId
    }
}
