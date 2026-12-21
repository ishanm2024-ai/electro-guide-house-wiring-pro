package com.example.ui.designer2d

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.core.MeasurementUtils
import com.example.core.UnitSystem
import com.example.data.local.CircuitEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ElectricalSymbolType
import com.example.data.local.OpeningEntity
import com.example.data.local.OpeningType
import com.example.data.local.RoomEntity
import com.example.data.local.WallSegmentEntity
import com.example.data.local.WallSide
import com.example.data.local.WireRouteEntity
import com.example.domain.RoutePoint
import com.example.domain.WiringEstimator
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawBlueprintGrid(
    scalePxPerFt: Float,
    pan: Offset,
    isDark: Boolean,
) {
    val majorColor = if (isDark) Color(0xFF1F2D45) else Color(0xFFCBD5E1)
    val minorColor = if (isDark) Color(0xFF141D2E) else Color(0xFFE2E8F0)
    val stepMinor = scalePxPerFt.coerceAtLeast(10f)
    val stepMajor = stepMinor * 5f

    val startX = ((pan.x % stepMinor) + stepMinor) % stepMinor
    var x = startX
    while (x < size.width) {
        drawLine(minorColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += stepMinor
    }
    val startY = ((pan.y % stepMinor) + stepMinor) % stepMinor
    var y = startY
    while (y < size.height) {
        drawLine(minorColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += stepMinor
    }

    val startMajorX = ((pan.x % stepMajor) + stepMajor) % stepMajor
    x = startMajorX
    while (x < size.width) {
        drawLine(majorColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.6f)
        x += stepMajor
    }
    val startMajorY = ((pan.y % stepMajor) + stepMajor) % stepMajor
    y = startMajorY
    while (y < size.height) {
        drawLine(majorColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.6f)
        y += stepMajor
    }
}

fun DrawScope.drawRoomsAndOpenings(
    rooms: List<RoomEntity>,
    openings: List<OpeningEntity>,
    walls: List<WallSegmentEntity>,
    selectedRoomId: String?,
    scalePxPerFt: Float,
    pan: Offset,
    unitSystem: UnitSystem,
    isDark: Boolean,
    dimAlpha: Float = 1f,
) {
    val roomFill = if (isDark) Color(0xFF141E30).copy(alpha = dimAlpha) else Color(0xFFF8FAFC).copy(alpha = dimAlpha)
    val selectedFill = Color(0xFF2979FF).copy(alpha = 0.16f * dimAlpha)
    val wallColor = (if (isDark) Color(0xFFE2E8F0) else Color(0xFF0F172A)).copy(alpha = dimAlpha)
    val selectedWall = Color(0xFF00D4FF)

    val labelPaint = Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.argb(
            (240 * dimAlpha).toInt(),
            if (isDark) 240 else 15,
            if (isDark) 246 else 23,
            if (isDark) 255 else 42,
        )
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val dimPaint = Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.argb((200 * dimAlpha).toInt(), 100, 181, 246)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
    }

    rooms.forEach { room ->
        val left = pan.x + (room.xFt.toFloat() * scalePxPerFt)
        val top = pan.y + (room.yFt.toFloat() * scalePxPerFt)
        val w = room.widthFt.toFloat() * scalePxPerFt
        val h = room.lengthFt.toFloat() * scalePxPerFt
        val isSel = room.id == selectedRoomId

        drawRect(
            color = if (isSel) selectedFill else roomFill,
            topLeft = Offset(left, top),
            size = Size(w, h),
        )
        drawRect(
            color = if (isSel) selectedWall else wallColor,
            topLeft = Offset(left, top),
            size = Size(w, h),
            style = Stroke(width = if (isSel) 5f else 3.5f),
        )

        // Resize handle dot on bottom-right when selected
        if (isSel) {
            drawCircle(selectedWall, radius = 9f, center = Offset(left + w, top + h))
        }

        // Openings (Doors & Windows)
        openings.filter { it.roomId == room.id }.forEach { op ->
            val isDoor = op.type == OpeningType.DOOR.name
            val opColor = if (isDoor) Color(0xFFFFAB40) else Color(0xFF00E5FF)
            val opLen = op.widthFt.toFloat() * scalePxPerFt
            val off = op.offsetFt.toFloat() * scalePxPerFt
            val side = enumValues<WallSide>().firstOrNull { it.name == op.wallSide } ?: WallSide.BOTTOM
            val (p1, p2) = when (side) {
                WallSide.TOP -> Offset(left + off, top) to Offset(left + off + opLen, top)
                WallSide.BOTTOM -> Offset(left + off, top + h) to Offset(left + off + opLen, top + h)
                WallSide.LEFT -> Offset(left, top + off) to Offset(left, top + off + opLen)
                WallSide.RIGHT -> Offset(left + w, top + off) to Offset(left + w, top + off + opLen)
            }
            // Clear wall gap behind opening
            drawLine(roomFill, p1, p2, strokeWidth = 7f)
            drawLine(opColor, p1, p2, strokeWidth = if (isDoor) 4f else 5f, cap = StrokeCap.Round)
            if (isDoor) {
                // Draw subtle swing arc
                drawArc(
                    color = opColor.copy(alpha = 0.55f),
                    startAngle = when (side) {
                        WallSide.TOP -> 0f
                        WallSide.BOTTOM -> 180f
                        WallSide.LEFT -> 270f
                        WallSide.RIGHT -> 90f
                    },
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(p1.x - opLen * 0.5f, p1.y - opLen * 0.5f),
                    size = Size(opLen, opLen),
                    style = Stroke(width = 1.6f),
                )
            }
        }

        // Room title & dimensions
        val textSize = (scalePxPerFt * 0.58f).coerceIn(18f, 34f)
        labelPaint.textSize = textSize
        dimPaint.textSize = (textSize * 0.78f).coerceIn(14f, 24f)
        drawContext.canvas.nativeCanvas.drawText(
            room.name,
            left + w / 2f,
            top + h / 2f - 4f,
            labelPaint,
        )
        val dimText = "${MeasurementUtils.formatLength(room.widthFt, unitSystem)} × ${MeasurementUtils.formatLength(room.lengthFt, unitSystem)}"
        drawContext.canvas.nativeCanvas.drawText(
            dimText,
            left + w / 2f,
            top + h / 2f + textSize * 0.85f,
            dimPaint,
        )
    }

    // Manual walls
    walls.forEach { wall ->
        val p1 = Offset(pan.x + wall.startXFt.toFloat() * scalePxPerFt, pan.y + wall.startYFt.toFloat() * scalePxPerFt)
        val p2 = Offset(pan.x + wall.endXFt.toFloat() * scalePxPerFt, pan.y + wall.endYFt.toFloat() * scalePxPerFt)
        drawLine(wallColor, p1, p2, strokeWidth = 5f, cap = StrokeCap.Round)
    }
}

fun DrawScope.drawWireRoutes(
    routes: List<WireRouteEntity>,
    pendingRoute: List<RoutePoint>,
    circuits: List<CircuitEntity>,
    scalePxPerFt: Float,
    pan: Offset,
    activeCircuitColor: Color,
) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
    routes.forEach { rt ->
        val color = circuits.firstOrNull { it.id == rt.circuitId }?.let { Color(it.colorHex) } ?: Color(0xFF2979FF)
        val pts = WiringEstimator.parseWaypoints(rt.pointsJson)
        for (i in 0 until pts.size - 1) {
            val a = Offset(pan.x + pts[i].x.toFloat() * scalePxPerFt, pan.y + pts[i].y.toFloat() * scalePxPerFt)
            val b = Offset(pan.x + pts[i + 1].x.toFloat() * scalePxPerFt, pan.y + pts[i + 1].y.toFloat() * scalePxPerFt)
            val corner = Offset(b.x, a.y)
            drawLine(color, a, corner, strokeWidth = 4f, pathEffect = dash, cap = StrokeCap.Round)
            drawLine(color, corner, b, strokeWidth = 4f, pathEffect = dash, cap = StrokeCap.Round)
            drawCircle(color, radius = 5f, center = a)
        }
        pts.lastOrNull()?.let {
            drawCircle(color, radius = 5f, center = Offset(pan.x + it.x.toFloat() * scalePxPerFt, pan.y + it.y.toFloat() * scalePxPerFt))
        }
    }

    if (pendingRoute.isNotEmpty()) {
        for (i in 0 until pendingRoute.size - 1) {
            val a = Offset(pan.x + pendingRoute[i].x.toFloat() * scalePxPerFt, pan.y + pendingRoute[i].y.toFloat() * scalePxPerFt)
            val b = Offset(pan.x + pendingRoute[i + 1].x.toFloat() * scalePxPerFt, pan.y + pendingRoute[i + 1].y.toFloat() * scalePxPerFt)
            val corner = Offset(b.x, a.y)
            drawLine(activeCircuitColor, a, corner, strokeWidth = 4.5f)
            drawLine(activeCircuitColor, corner, b, strokeWidth = 4.5f)
        }
        pendingRoute.forEach { pt ->
            val p = Offset(pan.x + pt.x.toFloat() * scalePxPerFt, pan.y + pt.y.toFloat() * scalePxPerFt)
            drawCircle(Color.White, radius = 7f, center = p)
            drawCircle(activeCircuitColor, radius = 5f, center = p)
        }
    }
}

fun DrawScope.drawElectricalPoints(
    points: List<ElectricalPointEntity>,
    circuits: List<CircuitEntity>,
    selectedPointId: String?,
    scalePxPerFt: Float,
    pan: Offset,
) {
    val labelPaint = Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.WHITE
        textSize = 17f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }

    points.forEach { pt ->
        val sym = enumValues<ElectricalSymbolType>().firstOrNull { it.name == pt.symbolType } ?: ElectricalSymbolType.LIGHT_POINT
        val circuitColor = circuits.firstOrNull { it.id == pt.circuitId }?.let { Color(it.colorHex) }
            ?: Color(sym.defaultCircuit.colorHex)
        val center = Offset(pan.x + pt.xFt.toFloat() * scalePxPerFt, pan.y + pt.yFt.toFloat() * scalePxPerFt)
        val isSel = pt.id == selectedPointId
        val r = 18f

        if (isSel) {
            drawCircle(Color(0xFF00D4FF).copy(alpha = 0.28f), radius = r + 10f, center = center)
        }
        drawCircle(Color(0xFF0A0F1A), radius = r, center = center)
        drawCircle(circuitColor, radius = r, center = center, style = Stroke(width = if (isSel) 4f else 2.6f))

        // Vector CAD glyph inside badge for key symbols
        when (sym) {
            ElectricalSymbolType.LIGHT_POINT, ElectricalSymbolType.LED_LIGHT -> {
                val d = r * 0.58f
                drawLine(circuitColor, center + Offset(-d, -d), center + Offset(d, d), strokeWidth = 2.2f)
                drawLine(circuitColor, center + Offset(-d, d), center + Offset(d, -d), strokeWidth = 2.2f)
            }
            ElectricalSymbolType.CEILING_FAN, ElectricalSymbolType.EXHAUST_FAN -> {
                for (angle in listOf(0, 120, 240)) {
                    val rad = Math.toRadians(angle.toDouble())
                    drawLine(
                        circuitColor,
                        center,
                        center + Offset((cos(rad) * r * 0.72).toFloat(), (sin(rad) * r * 0.72).toFloat()),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(circuitColor, radius = 3.5f, center = center)
            }
            ElectricalSymbolType.DISTRIBUTION_BOARD, ElectricalSymbolType.MAIN_SWITCH -> {
                drawRect(
                    circuitColor.copy(alpha = 0.25f),
                    topLeft = center - Offset(r * 0.72f, r * 0.5f),
                    size = Size(r * 1.44f, r),
                )
                drawContext.canvas.nativeCanvas.drawText(sym.shortCode, center.x, center.y + 6f, labelPaint)
            }
            ElectricalSymbolType.EARTH_POINT -> {
                drawLine(circuitColor, center + Offset(0f, -8f), center + Offset(0f, 1f), strokeWidth = 2.4f)
                drawLine(circuitColor, center + Offset(-9f, 1f), center + Offset(9f, 1f), strokeWidth = 2.4f)
                drawLine(circuitColor, center + Offset(-6f, 6f), center + Offset(6f, 6f), strokeWidth = 2.4f)
                drawLine(circuitColor, center + Offset(-3f, 11f), center + Offset(3f, 11f), strokeWidth = 2.4f)
            }
            else -> {
                labelPaint.textSize = if (sym.shortCode.length >= 4) 11.5f else 13.5f
                drawContext.canvas.nativeCanvas.drawText(sym.shortCode, center.x, center.y + 4.5f, labelPaint)
            }
        }
    }
}
