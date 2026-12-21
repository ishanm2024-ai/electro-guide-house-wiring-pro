package com.example.ui.viewer3d

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.data.local.ElectricalSymbolType
import com.example.data.local.OpeningType
import com.example.data.local.ProjectEntity
import com.example.data.local.WallSide
import com.example.ui.PlanEditorState
import com.example.ui.components.ElectroTopBar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.cos
import kotlin.math.sin

private data class Vec3(val x: Double, val y: Double, val z: Double)

private data class QuadFace(
    val verts: List<Vec3>,
    val fill: Color,
    val stroke: Color,
    val depth: Double,
)

private enum class FloorMaterial3D(val label: String, val color: Color) {
    TILE("Tile", Color(0xFF334155)),
    CONCRETE("Concrete", Color(0xFF475569)),
    TIMBER("Timber", Color(0xFF6D4C41)),
    MARBLE("Marble", Color(0xFFCBD5E1)),
    GRANITE("Granite", Color(0xFF1E293B)),
}

private enum class WallMaterial3D(val label: String, val color: Color) {
    PLASTER("Plaster", Color(0xFFE2E8F0)),
    CREAM("Cream", Color(0xFFF1E8D6)),
    CONCRETE("Concrete", Color(0xFF94A3B8)),
    SLATE("Slate", Color(0xFF475569)),
    SAND("Sandstone", Color(0xFFD6B98C)),
}

/**
 * Interactive 3D House Visualization Engine powered directly by saved Room geometry
 * (rooms, custom walls, doors, windows, floor/ceiling, materials, and 3D electrical points).
 */
@Composable
fun Viewer3DScreen(
    project: ProjectEntity?,
    planState: PlanEditorState,
    onCreateProjectClick: () -> Unit,
    onOpen2D: () -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current

    if (project == null) {
        Scaffold(topBar = { ElectroTopBar(strings.designer3D, onBack = onBack) }) { p ->
            Column(modifier = Modifier.fillMaxSize().padding(p).padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Default.ViewInAr,
                    title = strings.noProjectSelected,
                    body = strings.selectProjectPrompt,
                    action = { Button(onClick = onCreateProjectClick) { Text(strings.newProject) } },
                )
            }
        }
        return
    }

    var yawDeg by remember { mutableFloatStateOf(38f) }
    var pitchDeg by remember { mutableFloatStateOf(28f) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var interiorMode by remember { mutableStateOf(false) }
    var showCeiling by remember { mutableStateOf(false) }
    var showElectricalPoints by remember { mutableStateOf(true) }
    var wallHeightFt by remember(project.wallHeightFt) { mutableFloatStateOf(project.wallHeightFt.toFloat().coerceIn(8f, 14f)) }
    var floorMat by remember { mutableStateOf(FloorMaterial3D.TILE) }
    var wallMat by remember { mutableStateOf(WallMaterial3D.PLASTER) }

    // Center scene around saved project geometry bounds
    val sceneCenter = remember(planState.rooms, planState.walls) {
        if (planState.rooms.isEmpty() && planState.walls.isEmpty()) {
            Vec3(12.0, 12.0, wallHeightFt / 2.0)
        } else {
            var minX = Double.MAX_VALUE
            var maxX = -Double.MAX_VALUE
            var minY = Double.MAX_VALUE
            var maxY = -Double.MAX_VALUE
            planState.rooms.forEach { r ->
                minX = minOf(minX, r.xFt)
                maxX = maxOf(maxX, r.xFt + r.widthFt)
                minY = minOf(minY, r.yFt)
                maxY = maxOf(maxY, r.yFt + r.lengthFt)
            }
            planState.walls.forEach { w ->
                minX = minOf(minX, w.startXFt, w.endXFt)
                maxX = maxOf(maxX, w.startXFt, w.endXFt)
                minY = minOf(minY, w.startYFt, w.endYFt)
                maxY = maxOf(maxY, w.startYFt, w.endYFt)
            }
            Vec3((minX + maxX) / 2.0, (minY + maxY) / 2.0, wallHeightFt / 2.0)
        }
    }

    Scaffold(
        topBar = {
            ElectroTopBar(
                title = strings.designer3D,
                subtitle = project.name,
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
        ) {
            if (planState.rooms.isEmpty() && planState.walls.isEmpty()) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Default.ViewInAr,
                        title = "No 2D Geometry Yet",
                        body = "Add rooms or walls in the 2D House Designer first. This 3D view renders your actual saved project geometry.",
                        action = { Button(onClick = onOpen2D) { Text("Open 2D Designer") } },
                    )
                }
                return@Column
            }

            // Interactive 3D Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .background(Color(0xFF070B12), RoundedCornerShape(18.dp)),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                yawDeg = (yawDeg + dragAmount.x * 0.45f) % 360f
                                pitchDeg = (pitchDeg + dragAmount.y * 0.35f).coerceIn(8f, 82f)
                            }
                        },
                ) {
                    val yaw = Math.toRadians(yawDeg.toDouble())
                    val pitch = Math.toRadians((if (interiorMode) pitchDeg.coerceAtLeast(42f) else pitchDeg).toDouble())
                    val cy = cos(yaw); val sy = sin(yaw)
                    val cp = cos(pitch); val sp = sin(pitch)

                    val camDist = if (interiorMode) 36.0 / zoom else 64.0 / zoom
                    val focal = minOf(size.width, size.height) * 1.15

                    fun transform(p: Vec3): Vec3 {
                        val dx = p.x - sceneCenter.x
                        val dy = p.y - sceneCenter.y
                        val dz = p.z - sceneCenter.z * 0.6
                        val rx = dx * cy - dy * sy
                        val ry = dx * sy + dy * cy
                        val rz = dz
                        val ry2 = ry * cp - rz * sp
                        val rz2 = ry * sp + rz * cp
                        return Vec3(rx, ry2, rz2)
                    }

                    fun project(p: Vec3): Pair<Offset, Double> {
                        val t = transform(p)
                        val depth = (t.y + camDist).coerceAtLeast(4.0)
                        val sx = (size.width / 2.0) + (t.x * focal / depth)
                        val sy2 = (size.height / 2.0) - (t.z * focal / depth)
                        return Offset(sx.toFloat(), sy2.toFloat()) to depth
                    }

                    val faces = mutableListOf<QuadFace>()
                    fun addQuad(v0: Vec3, v1: Vec3, v2: Vec3, v3: Vec3, fill: Color, stroke: Color = Color(0xFF1E293B)) {
                        val d = (transform(v0).y + transform(v1).y + transform(v2).y + transform(v3).y) / 4.0
                        faces += QuadFace(listOf(v0, v1, v2, v3), fill, stroke, d)
                    }

                    val h = wallHeightFt.toDouble()
                    val wallAlpha = if (interiorMode) 0.58f else 0.92f
                    val wallShadeA = wallMat.color.copy(alpha = wallAlpha)
                    val wallShadeB = Color(
                        red = (wallMat.color.red * 0.84f).coerceIn(0f, 1f),
                        green = (wallMat.color.green * 0.84f).coerceIn(0f, 1f),
                        blue = (wallMat.color.blue * 0.88f).coerceIn(0f, 1f),
                        alpha = wallAlpha,
                    )

                    // Build 3D floor, walls, openings & ceiling directly from saved RoomEntity list
                    planState.rooms.forEach { r ->
                        val x0 = r.xFt; val x1 = r.xFt + r.widthFt
                        val y0 = r.yFt; val y1 = r.yFt + r.lengthFt

                        // Floor slab
                        addQuad(Vec3(x0, y0, 0.0), Vec3(x1, y0, 0.0), Vec3(x1, y1, 0.0), Vec3(x0, y1, 0.0), floorMat.color, Color(0xFF2979FF).copy(alpha = 0.45f))

                        // 4 extruded walls
                        addQuad(Vec3(x0, y0, 0.0), Vec3(x1, y0, 0.0), Vec3(x1, y0, h), Vec3(x0, y0, h), wallShadeA)
                        addQuad(Vec3(x1, y0, 0.0), Vec3(x1, y1, 0.0), Vec3(x1, y1, h), Vec3(x1, y0, h), wallShadeB)
                        addQuad(Vec3(x1, y1, 0.0), Vec3(x0, y1, 0.0), Vec3(x0, y1, h), Vec3(x1, y1, h), wallShadeA)
                        addQuad(Vec3(x0, y1, 0.0), Vec3(x0, y0, 0.0), Vec3(x0, y0, h), Vec3(x0, y1, h), wallShadeB)

                        // Doors & Windows rendered on actual wall coordinates
                        planState.openings.filter { it.roomId == r.id }.forEach { op ->
                            val isDoor = op.type == OpeningType.DOOR.name
                            val opColor = if (isDoor) Color(0xFFD97706).copy(alpha = 0.88f) else Color(0xFF38BDF8).copy(alpha = 0.62f)
                            val z0 = if (isDoor) 0.0 else op.sillHeightFt
                            val z1 = (z0 + op.heightFt).coerceAtMost(h)
                            val side = enumValues<WallSide>().firstOrNull { it.name == op.wallSide } ?: WallSide.BOTTOM
                            when (side) {
                                WallSide.TOP -> addQuad(Vec3(x0 + op.offsetFt, y0 - 0.06, z0), Vec3(x0 + op.offsetFt + op.widthFt, y0 - 0.06, z0), Vec3(x0 + op.offsetFt + op.widthFt, y0 - 0.06, z1), Vec3(x0 + op.offsetFt, y0 - 0.06, z1), opColor, Color.White.copy(alpha = 0.4f))
                                WallSide.BOTTOM -> addQuad(Vec3(x0 + op.offsetFt, y1 + 0.06, z0), Vec3(x0 + op.offsetFt + op.widthFt, y1 + 0.06, z0), Vec3(x0 + op.offsetFt + op.widthFt, y1 + 0.06, z1), Vec3(x0 + op.offsetFt, y1 + 0.06, z1), opColor, Color.White.copy(alpha = 0.4f))
                                WallSide.LEFT -> addQuad(Vec3(x0 - 0.06, y0 + op.offsetFt, z0), Vec3(x0 - 0.06, y0 + op.offsetFt + op.widthFt, z0), Vec3(x0 - 0.06, y0 + op.offsetFt + op.widthFt, z1), Vec3(x0 - 0.06, y0 + op.offsetFt, z1), opColor, Color.White.copy(alpha = 0.4f))
                                WallSide.RIGHT -> addQuad(Vec3(x1 + 0.06, y0 + op.offsetFt, z0), Vec3(x1 + 0.06, y0 + op.offsetFt + op.widthFt, z0), Vec3(x1 + 0.06, y0 + op.offsetFt + op.widthFt, z1), Vec3(x1 + 0.06, y0 + op.offsetFt, z1), opColor, Color.White.copy(alpha = 0.4f))
                            }
                        }

                        if (showCeiling) {
                            addQuad(Vec3(x0, y0, h), Vec3(x1, y0, h), Vec3(x1, y1, h), Vec3(x0, y1, h), Color(0xFF94A3B8).copy(alpha = 0.35f), Color(0xFF64B5F6))
                        }
                    }

                    // Custom wall segments
                    planState.walls.forEach { w ->
                        val wh = w.heightFt.coerceAtLeast(wallHeightFt.toDouble())
                        addQuad(Vec3(w.startXFt, w.startYFt, 0.0), Vec3(w.endXFt, w.endYFt, 0.0), Vec3(w.endXFt, w.endYFt, wh), Vec3(w.startXFt, w.startYFt, wh), wallShadeB, Color(0xFF2979FF))
                    }

                    // Painter's algorithm sort (farthest faces drawn first)
                    faces.sortByDescending { it.depth }
                    faces.forEach { face ->
                        val projected = face.verts.map { project(it).first }
                        val path = Path().apply {
                            moveTo(projected[0].x, projected[0].y)
                            for (i in 1 until projected.size) lineTo(projected[i].x, projected[i].y)
                            close()
                        }
                        drawPath(path, color = face.fill)
                        drawPath(path, color = face.stroke, style = Stroke(width = 1.6f))
                    }

                    // 3D Electrical Points + Vertical Conduit Drops
                    if (showElectricalPoints) {
                        val txtPaint = Paint().apply {
                            isAntiAlias = true
                            color = android.graphics.Color.WHITE
                            textSize = 18f
                            textAlign = Paint.Align.CENTER
                            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        }
                        planState.points.forEach { pt ->
                            val sym = enumValues<ElectricalSymbolType>().firstOrNull { it.name == pt.symbolType }
                            val cColor = planState.circuits.firstOrNull { it.id == pt.circuitId }?.let { Color(it.colorHex) }
                                ?: Color(0xFF00D4FF)
                            val pz = pt.heightFt.coerceIn(0.4, h)
                            val (screenPt, _) = project(Vec3(pt.xFt, pt.yFt, pz))
                            val (ceilingPt, _) = project(Vec3(pt.xFt, pt.yFt, h))

                            // Vertical drop line to ceiling conduit plane
                            drawLine(cColor.copy(alpha = 0.55f), screenPt, ceilingPt, strokeWidth = 2f)
                            drawCircle(cColor.copy(alpha = 0.35f), radius = 14f, center = screenPt)
                            drawCircle(cColor, radius = 8f, center = screenPt)
                            drawContext.canvas.nativeCanvas.drawText(
                                sym?.shortCode ?: "PT",
                                screenPt.x,
                                screenPt.y - 14f,
                                txtPaint,
                            )
                        }
                    }
                }

                // Zoom Controls
                Column(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(shape = RoundedCornerShape(12.dp), color = Color(0xCC101622), border = BorderStroke(1.dp, Color(0xFF2A3650))) {
                        Column {
                            IconButton(onClick = { zoom = (zoom * 1.2f).coerceAtMost(2.5f) }) { Icon(Icons.Default.ZoomIn, "Zoom in", tint = Color.White) }
                            IconButton(onClick = { zoom = (zoom * 0.85f).coerceAtLeast(0.45f) }) { Icon(Icons.Default.ZoomOut, "Zoom out", tint = Color.White) }
                        }
                    }
                }

                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xCC101622),
                    border = BorderStroke(1.dp, Color(0xFF2A3650)),
                ) {
                    Text(
                        text = "Drag to orbit • Yaw ${yawDeg.toInt()}° • Pitch ${pitchDeg.toInt()}° • H ${"%.1f".format(wallHeightFt)}ft",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = Color(0xFF64B5F6),
                    )
                }
            }

            // 3D Scene Controls Panel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = !interiorMode,
                            onClick = { interiorMode = false },
                            label = { Text(strings.exteriorMode) },
                            leadingIcon = { Icon(Icons.Default.Home, null, modifier = Modifier.width(16.dp)) },
                        )
                        FilterChip(
                            selected = interiorMode,
                            onClick = { interiorMode = true },
                            label = { Text(strings.interiorMode) },
                            leadingIcon = { Icon(Icons.Default.MeetingRoom, null, modifier = Modifier.width(16.dp)) },
                        )
                        FilterChip(
                            selected = showCeiling,
                            onClick = { showCeiling = !showCeiling },
                            label = { Text(strings.toggleCeiling) },
                            leadingIcon = { Icon(Icons.Default.Layers, null, modifier = Modifier.width(16.dp)) },
                        )
                        FilterChip(
                            selected = showElectricalPoints,
                            onClick = { showElectricalPoints = !showElectricalPoints },
                            label = { Text("3D Points") },
                            leadingIcon = { Icon(Icons.Default.Bolt, null, modifier = Modifier.width(16.dp)) },
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${strings.wallHeight}: ${"%.1f".format(wallHeightFt)} ft", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(126.dp))
                        Slider(value = wallHeightFt, onValueChange = { wallHeightFt = it }, valueRange = 8f..14f, modifier = Modifier.weight(1f))
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${strings.floorMaterial}:", style = MaterialTheme.typography.labelMedium)
                        FloorMaterial3D.entries.forEach { m ->
                            FilterChip(selected = floorMat == m, onClick = { floorMat = m }, label = { Text(m.label) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${strings.wallMaterial}:", style = MaterialTheme.typography.labelMedium)
                        WallMaterial3D.entries.forEach { m ->
                            FilterChip(selected = wallMat == m, onClick = { wallMat = m }, label = { Text(m.label) })
                        }
                    }
                }
            }
        }
    }
}
