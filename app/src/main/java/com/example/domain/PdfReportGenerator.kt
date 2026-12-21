package com.example.domain

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.AppLanguage
import com.example.core.MeasurementUtils
import com.example.core.UnitSystem
import com.example.data.local.CircuitEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ElectricalSymbolType
import com.example.data.local.OpeningEntity
import com.example.data.local.OpeningType
import com.example.data.local.ProjectEntity
import com.example.data.local.QuotationEntity
import com.example.data.local.RoomEntity
import com.example.data.local.WallSegmentEntity
import com.example.data.local.WallSide
import com.example.data.local.WireRouteEntity
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

enum class PdfReportType(val titleEn: String, val titleSi: String) {
    FLOOR_PLAN("House Floor Plan", "නිවාස බිම් සැලැස්ම"),
    ELECTRICAL_LAYOUT("Electrical Layout", "විදුලි පිරිසැලසුම"),
    WIRING_DIAGRAM("Wiring Diagram", "වයරින් රූපසටහන"),
    MATERIAL_LIST("Material List (BoQ)", "ද්‍රව්‍ය ලැයිස්තුව"),
    COST_ESTIMATE("Cost Estimate", "පිරිවැය ඇස්තමේන්තුව"),
    CUSTOMER_QUOTATION("Customer Quotation", "පාරිභෝගික මිල ගණන"),
    FINAL_INVOICE("Final Invoice", "අවසන් ඉන්වොයිසිය"),
}

data class PdfReportRequest(
    val reportType: PdfReportType,
    val language: AppLanguage,
    val unitSystem: UnitSystem,
    val companyName: String,
    val electricianName: String,
    val electricianPhone: String,
    val project: ProjectEntity? = null,
    val rooms: List<RoomEntity> = emptyList(),
    val openings: List<OpeningEntity> = emptyList(),
    val walls: List<WallSegmentEntity> = emptyList(),
    val circuits: List<CircuitEntity> = emptyList(),
    val points: List<ElectricalPointEntity> = emptyList(),
    val routes: List<WireRouteEntity> = emptyList(),
    val materials: List<TakeoffLineItem> = emptyList(),
    val customer: CustomerEntity? = null,
    val quotation: QuotationEntity? = null,
)

/**
 * Generates native A4 (595 × 842 pt) PDF reports with ELECTRO GUIDE branding
 * and bilingual English + Sinhala Unicode typography.
 */
object PdfReportGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private val OBSIDIAN = Color.rgb(9, 13, 22)
    private val ELECTRIC_BLUE = Color.rgb(41, 121, 255)
    private val DARK_GREY = Color.rgb(75, 85, 105)
    private val LIGHT_BG = Color.rgb(242, 246, 252)
    private val BORDER = Color.rgb(203, 213, 225)

    fun generate(context: Context, request: PdfReportRequest): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeName = request.reportType.name.lowercase()
        val outputFile = File(reportsDir, "electro_guide_${safeName}_${System.currentTimeMillis()}.pdf")

        val baseTypeface = loadTypeface(context, request.language)
        val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        var y = drawHeader(c, request, baseTypeface, boldTypeface)

        when (request.reportType) {
            PdfReportType.FLOOR_PLAN -> drawPlanCanvas(c, request, y, showPoints = false, showWiring = false, baseTypeface, boldTypeface)
            PdfReportType.ELECTRICAL_LAYOUT -> drawPlanCanvas(c, request, y, showPoints = true, showWiring = false, baseTypeface, boldTypeface)
            PdfReportType.WIRING_DIAGRAM -> drawPlanCanvas(c, request, y, showPoints = true, showWiring = true, baseTypeface, boldTypeface)
            PdfReportType.MATERIAL_LIST -> drawMaterialTable(c, request, y, baseTypeface, boldTypeface)
            PdfReportType.COST_ESTIMATE,
            PdfReportType.CUSTOMER_QUOTATION,
            PdfReportType.FINAL_INVOICE -> drawEstimateOrInvoice(c, request, y, baseTypeface, boldTypeface)
        }

        drawFooter(c, request, baseTypeface)
        doc.finishPage(page)

        FileOutputStream(outputFile).use { out -> doc.writeTo(out) }
        doc.close()
        return outputFile
    }

    private fun loadTypeface(context: Context, language: AppLanguage): Typeface {
        return try {
            val fontRes = if (language == AppLanguage.SI) R.font.noto_sans_sinhala else R.font.inter
            ResourcesCompat.getFont(context, fontRes) ?: Typeface.SANS_SERIF
        } catch (_: Exception) {
            Typeface.SANS_SERIF
        }
    }

    private fun drawHeader(
        c: Canvas,
        req: PdfReportRequest,
        regular: Typeface,
        bold: Typeface,
    ): Float {
        val headerPaint = Paint().apply { color = OBSIDIAN }
        c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 88f, headerPaint)
        val accentPaint = Paint().apply { color = ELECTRIC_BLUE }
        c.drawRect(0f, 84f, PAGE_WIDTH.toFloat(), 88f, accentPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = bold
        }
        c.drawText("${req.companyName.ifBlank { "ELECTRO GUIDE" }}  •  HOUSE WIRING PRO", MARGIN, 38f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(156, 198, 255)
            textSize = 10.5f
            typeface = regular
        }
        val reportTitle = if (req.language == AppLanguage.SI) req.reportType.titleSi else req.reportType.titleEn
        c.drawText(reportTitle, MARGIN, 60f, subPaint)

        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
            typeface = regular
        }
        c.drawText(MeasurementUtils.formatDate(System.currentTimeMillis()), PAGE_WIDTH - MARGIN, 38f, rightPaint)
        if (req.electricianName.isNotBlank()) {
            c.drawText(req.electricianName, PAGE_WIDTH - MARGIN, 54f, rightPaint)
        }
        if (req.electricianPhone.isNotBlank()) {
            c.drawText(req.electricianPhone, PAGE_WIDTH - MARGIN, 68f, rightPaint)
        }

        // Metadata bar
        val metaTop = 100f
        val metaBox = RectF(MARGIN, metaTop, PAGE_WIDTH - MARGIN, metaTop + 48f)
        c.drawRoundRect(metaBox, 6f, 6f, Paint().apply { color = LIGHT_BG })
        c.drawRoundRect(metaBox, 6f, 6f, Paint().apply {
            color = BORDER; style = Paint.Style.STROKE; strokeWidth = 0.8f
        })

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DARK_GREY; textSize = 8.5f; typeface = bold
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OBSIDIAN; textSize = 10f; typeface = regular
        }
        val proj = req.project
        c.drawText("PROJECT / ව්‍යාපෘතිය", MARGIN + 12f, metaTop + 17f, labelPaint)
        c.drawText(proj?.name ?: "General Estimate", MARGIN + 12f, metaTop + 34f, valPaint)

        val clientLabel = req.customer?.name?.ifBlank { null } ?: proj?.clientName?.ifBlank { null } ?: "-"
        c.drawText("CLIENT / පාරිභෝගිකයා", 230f, metaTop + 17f, labelPaint)
        c.drawText(clientLabel, 230f, metaTop + 34f, valPaint)

        val phase = proj?.phaseType?.replace("_", " ") ?: "SINGLE PHASE"
        c.drawText("SUPPLY / සැපයුම", 415f, metaTop + 17f, labelPaint)
        c.drawText("$phase (${proj?.supplyVoltage?.toInt() ?: 230}V)", 415f, metaTop + 34f, valPaint)

        return metaTop + 62f
    }

    private fun drawPlanCanvas(
        c: Canvas,
        req: PdfReportRequest,
        startY: Float,
        showPoints: Boolean,
        showWiring: Boolean,
        regular: Typeface,
        bold: Typeface,
    ) {
        val boxHeight = if (showPoints || showWiring) 430f else 520f
        val area = RectF(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + boxHeight)
        c.drawRect(area, Paint().apply { color = Color.WHITE })
        c.drawRect(area, Paint().apply { color = OBSIDIAN; style = Paint.Style.STROKE; strokeWidth = 1.2f })

        if (req.rooms.isEmpty() && req.walls.isEmpty()) {
            val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = DARK_GREY; textSize = 12f; textAlign = Paint.Align.CENTER; typeface = regular
            }
            c.drawText("No rooms drawn in this project yet.", area.centerX(), area.centerY(), emptyPaint)
            return
        }

        // Compute bounding box
        var minX = Double.MAX_VALUE
        var minY = Double.MAX_VALUE
        var maxX = -Double.MAX_VALUE
        var maxY = -Double.MAX_VALUE
        req.rooms.forEach { r ->
            minX = min(minX, r.xFt)
            minY = min(minY, r.yFt)
            maxX = max(maxX, r.xFt + r.widthFt)
            maxY = max(maxY, r.yFt + r.lengthFt)
        }
        req.walls.forEach { w ->
            minX = min(minX, min(w.startXFt, w.endXFt))
            minY = min(minY, min(w.startYFt, w.endYFt))
            maxX = max(maxX, max(w.startXFt, w.endXFt))
            maxY = max(maxY, max(w.startYFt, w.endYFt))
        }
        val spanX = (maxX - minX).coerceAtLeast(10.0)
        val spanY = (maxY - minY).coerceAtLeast(10.0)
        val pad = 32f
        val scale = min((area.width() - pad * 2) / spanX.toFloat(), (area.height() - pad * 2) / spanY.toFloat())
        val originX = area.left + (area.width() - (spanX.toFloat() * scale)) / 2f
        val originY = area.top + (area.height() - (spanY.toFloat() * scale)) / 2f

        fun tx(ftX: Double): Float = originX + ((ftX - minX).toFloat() * scale)
        fun ty(ftY: Double): Float = originY + ((ftY - minY).toFloat() * scale)

        // Subtle engineering grid
        val gridPaint = Paint().apply { color = Color.rgb(232, 238, 247); strokeWidth = 0.5f }
        val step = 2f
        var gx = minX
        while (gx <= maxX + 1) {
            c.drawLine(tx(gx), area.top, tx(gx), area.bottom, gridPaint)
            gx += step
        }
        var gy = minY
        while (gy <= maxY + 1) {
            c.drawLine(area.left, ty(gy), area.right, ty(gy), gridPaint)
            gy += step
        }

        // Rooms
        val fillPaint = Paint().apply { color = Color.rgb(248, 250, 254) }
        val wallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = OBSIDIAN; style = Paint.Style.STROKE; strokeWidth = 2.6f }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = OBSIDIAN; textSize = 9.5f; textAlign = Paint.Align.CENTER; typeface = bold }
        val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DARK_GREY; textSize = 8f; textAlign = Paint.Align.CENTER; typeface = regular }

        req.rooms.forEach { r ->
            val rect = RectF(tx(r.xFt), ty(r.yFt), tx(r.xFt + r.widthFt), ty(r.yFt + r.lengthFt))
            c.drawRect(rect, fillPaint)
            c.drawRect(rect, wallPaint)
            c.drawText(r.name, rect.centerX(), rect.centerY() - 3f, labelPaint)
            val dimTxt = "${MeasurementUtils.formatLength(r.widthFt, req.unitSystem)} × ${MeasurementUtils.formatLength(r.lengthFt, req.unitSystem)}"
            c.drawText(dimTxt, rect.centerX(), rect.centerY() + 10f, dimPaint)

            // Openings on room walls
            req.openings.filter { it.roomId == r.id }.forEach { op ->
                val opColor = if (op.type == OpeningType.DOOR.name) Color.rgb(198, 120, 40) else Color.rgb(0, 150, 220)
                val opPaint = Paint().apply { color = opColor; strokeWidth = 3.5f }
                val side = enumValues<WallSide>().firstOrNull { it.name == op.wallSide } ?: WallSide.BOTTOM
                when (side) {
                    WallSide.TOP -> c.drawLine(tx(r.xFt + op.offsetFt), ty(r.yFt), tx(r.xFt + op.offsetFt + op.widthFt), ty(r.yFt), opPaint)
                    WallSide.BOTTOM -> c.drawLine(tx(r.xFt + op.offsetFt), ty(r.yFt + r.lengthFt), tx(r.xFt + op.offsetFt + op.widthFt), ty(r.yFt + r.lengthFt), opPaint)
                    WallSide.LEFT -> c.drawLine(tx(r.xFt), ty(r.yFt + op.offsetFt), tx(r.xFt), ty(r.yFt + op.offsetFt + op.widthFt), opPaint)
                    WallSide.RIGHT -> c.drawLine(tx(r.xFt + r.widthFt), ty(r.yFt + op.offsetFt), tx(r.xFt + r.widthFt), ty(r.yFt + op.offsetFt + op.widthFt), opPaint)
                }
            }
        }

        // Manual walls
        req.walls.forEach { w ->
            c.drawLine(tx(w.startXFt), ty(w.startYFt), tx(w.endXFt), ty(w.endYFt), wallPaint)
        }

        // Wiring routes
        if (showWiring) {
            req.routes.forEach { rt ->
                val circuit = req.circuits.firstOrNull { it.id == rt.circuitId }
                val colorInt = circuit?.colorHex?.toInt() ?: ELECTRIC_BLUE
                val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colorInt
                    strokeWidth = 2.0f
                    style = Paint.Style.STROKE
                    pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
                }
                val pts = WiringEstimator.parseWaypoints(rt.pointsJson)
                for (i in 0 until pts.size - 1) {
                    val a = pts[i]
                    val b = pts[i + 1]
                    c.drawLine(tx(a.x), ty(a.y), tx(b.x), ty(a.y), wirePaint)
                    c.drawLine(tx(b.x), ty(a.y), tx(b.x), ty(b.y), wirePaint)
                }
            }
        }

        // Electrical points
        if (showPoints) {
            req.points.forEach { pt ->
                val sym = enumValues<ElectricalSymbolType>().firstOrNull { it.name == pt.symbolType }
                val circuit = req.circuits.firstOrNull { it.id == pt.circuitId }
                val px = tx(pt.xFt)
                val py = ty(pt.yFt)
                val ringColor = circuit?.colorHex?.toInt() ?: ELECTRIC_BLUE
                c.drawCircle(px, py, 8.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
                c.drawCircle(px, py, 8.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ringColor; style = Paint.Style.STROKE; strokeWidth = 1.6f
                })
                val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = OBSIDIAN; textSize = 5.5f; textAlign = Paint.Align.CENTER; typeface = bold
                }
                c.drawText(sym?.shortCode ?: "PT", px, py + 2f, codePaint)
            }
        }

        // Schedule / legend below canvas
        var sy = area.bottom + 18f
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = OBSIDIAN; textSize = 10.5f; typeface = bold }
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DARK_GREY; textSize = 9f; typeface = regular }
        if (showWiring && req.project != null) {
            c.drawText(if (req.language == AppLanguage.SI) "පරිපථ කේබල් ඇස්තමේන්තුව" else "CIRCUIT CABLE ESTIMATE (WITH DROPS & WASTAGE)", MARGIN, sy, headPaint)
            sy += 14f
            val estimates = WiringEstimator.estimateCircuits(req.project, req.circuits, req.points, req.routes)
            estimates.take(8).forEach { est ->
                c.drawText(
                    "${est.circuit.name}  |  ${est.circuit.cableSizeMm2}mm²  |  ${est.circuit.mcbAmps}A MCB  |  Total: ${"%.1f".format(est.totalEstimatedMeters)} m (H:${"%.1f".format(est.horizontalMeters)} + V:${"%.1f".format(est.verticalDropMeters)} + Sw:${"%.1f".format(est.switchDropMeters)} + W:${"%.1f".format(est.wastageMeters)})",
                    MARGIN,
                    sy,
                    rowPaint,
                )
                sy += 13f
            }
        } else if (showPoints) {
            c.drawText("ELECTRICAL POINT SUMMARY (${req.points.sumOf { it.quantity }} points)", MARGIN, sy, headPaint)
            sy += 14f
            req.points.groupBy { it.symbolType }.entries.take(10).forEach { (type, list) ->
                val sym = enumValues<ElectricalSymbolType>().firstOrNull { it.name == type }
                val label = if (req.language == AppLanguage.SI) sym?.labelSi else sym?.labelEn
                c.drawText("${sym?.shortCode ?: ""} — ${label ?: type}: ${list.sumOf { it.quantity }} nos", MARGIN, sy, rowPaint)
                sy += 12.5f
            }
        }
    }

    private fun drawMaterialTable(
        c: Canvas,
        req: PdfReportRequest,
        startY: Float,
        regular: Typeface,
        bold: Typeface,
    ) {
        var y = startY + 6f
        val headBg = Paint().apply { color = OBSIDIAN }
        c.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, headBg)
        val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 9f; typeface = bold }
        c.drawText("MATERIAL / ද්‍රව්‍යය", MARGIN + 8f, y + 15f, hp)
        c.drawText("UNIT", 300f, y + 15f, hp)
        c.drawText("QTY", 365f, y + 15f, hp)
        c.drawText("RATE", 420f, y + 15f, hp)
        c.drawText("TOTAL", 495f, y + 15f, hp)
        y += 28f

        val rp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = OBSIDIAN; textSize = 9f; typeface = regular }
        val linePaint = Paint().apply { color = BORDER; strokeWidth = 0.6f }
        var grandTotal = 0.0
        req.materials.take(28).forEach { item ->
            val name = if (item.name.length > 36) item.name.take(35) + "…" else item.name
            c.drawText(name, MARGIN + 8f, y + 12f, rp)
            c.drawText(item.unit, 300f, y + 12f, rp)
            c.drawText("%.1f".format(item.quantity), 365f, y + 12f, rp)
            c.drawText("%.2f".format(item.unitPrice), 420f, y + 12f, rp)
            c.drawText("%.2f".format(item.lineTotal), 495f, y + 12f, rp)
            grandTotal += item.lineTotal
            y += 19f
            c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        }

        y += 18f
        val totBg = RectF(320f, y, PAGE_WIDTH - MARGIN, y + 32f)
        c.drawRoundRect(totBg, 6f, 6f, Paint().apply { color = ELECTRIC_BLUE })
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 11.5f; typeface = bold }
        c.drawText("TOTAL: ${MeasurementUtils.formatCurrency(grandTotal)}", 334f, y + 20f, tp)
    }

    private fun drawEstimateOrInvoice(
        c: Canvas,
        req: PdfReportRequest,
        startY: Float,
        regular: Typeface,
        bold: Typeface,
    ) {
        val q = req.quotation
        var y = startY + 8f
        val sectionTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = OBSIDIAN; textSize = 11f; typeface = bold }
        val rowLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DARK_GREY; textSize = 10f; typeface = regular }
        val rowVal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = OBSIDIAN; textSize = 10f; textAlign = Paint.Align.RIGHT; typeface = bold }
        val divider = Paint().apply { color = BORDER; strokeWidth = 0.7f }

        if (q != null) {
            c.drawText("REF: ${q.refNumber}   •   ${q.title}", MARGIN, y, sectionTitle)
            y += 22f
            val base = q.materialCost + q.labourCost + q.transportCost + q.additionalExpenses
            val profit = base * (q.profitMarginPct / 100.0)
            val rows = listOf(
                "Material Cost / ද්‍රව්‍ය පිරිවැය" to q.materialCost,
                "Labour Cost / ශ්‍රම පිරිවැය" to q.labourCost,
                "Transport Cost / ප්‍රවාහන පිරිවැය" to q.transportCost,
                "Additional Expenses / අතිරේක වියදම්" to q.additionalExpenses,
                "Profit Margin (${"%.1f".format(q.profitMarginPct)}%)" to profit,
                "Manual Adjustment / ගැලපීම" to q.manualAdjustment,
            )
            rows.forEach { (label, amount) ->
                c.drawText(label, MARGIN + 8f, y, rowLabel)
                c.drawText(MeasurementUtils.formatCurrency(amount), PAGE_WIDTH - MARGIN - 8f, y, rowVal)
                y += 10f
                c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, divider)
                y += 18f
            }

            val box = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 40f)
            c.drawRoundRect(box, 8f, 8f, Paint().apply { color = OBSIDIAN })
            val totalLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 12f; typeface = bold }
            val totalVal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(100, 181, 246); textSize = 14f; textAlign = Paint.Align.RIGHT; typeface = bold }
            c.drawText(if (req.reportType == PdfReportType.FINAL_INVOICE) "INVOICE TOTAL" else "FINAL ESTIMATE", MARGIN + 16f, y + 25f, totalLabel)
            c.drawText(MeasurementUtils.formatCurrency(q.totalAmount), PAGE_WIDTH - MARGIN - 16f, y + 26f, totalVal)
            y += 56f

            if (req.reportType == PdfReportType.FINAL_INVOICE || q.amountPaid > 0.0) {
                val balance = (q.totalAmount - q.amountPaid).coerceAtLeast(0.0)
                c.drawText("Amount Paid / ගෙවූ මුදල", MARGIN + 8f, y, rowLabel)
                c.drawText(MeasurementUtils.formatCurrency(q.amountPaid), PAGE_WIDTH - MARGIN - 8f, y, rowVal)
                y += 22f
                c.drawText("Outstanding Balance / හිඟ මුදල", MARGIN + 8f, y, sectionTitle)
                c.drawText(MeasurementUtils.formatCurrency(balance), PAGE_WIDTH - MARGIN - 8f, y, rowVal)
                y += 26f
            }

            if (q.notes.isNotBlank()) {
                c.drawText("NOTES / සටහන්:", MARGIN, y, sectionTitle)
                y += 16f
                c.drawText(q.notes.take(120), MARGIN, y, rowLabel)
            }
        } else {
            drawMaterialTable(c, req, startY, regular, bold)
        }
    }

    private fun drawFooter(c: Canvas, req: PdfReportRequest, regular: Typeface) {
        val y = PAGE_HEIGHT - 44f
        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, Paint().apply { color = BORDER; strokeWidth = 0.8f })
        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DARK_GREY; textSize = 7.5f; typeface = regular }
        val disclaimer = if (req.language == AppLanguage.SI) {
            "වැදගත්: සියලු සැලසුම් ශ්‍රී ලංකා ප්‍රමිතීන් (SLS) සහ BS 7671 අනුව බලපත්‍රලාභී විදුලි කාර්මිකයෙකු විසින් පරීක්ෂා කළ යුතුය."
        } else {
            "SAFETY NOTICE: Verify all designs and calculations on site against current Sri Lankan Standards (SLS) and BS 7671 before energizing."
        }
        c.drawText(disclaimer, MARGIN, y + 14f, fp)
        c.drawText("Generated by ELECTRO GUIDE – HOUSE WIRING PRO  |  Page 1 of 1", MARGIN, y + 27f, fp)
    }
}
