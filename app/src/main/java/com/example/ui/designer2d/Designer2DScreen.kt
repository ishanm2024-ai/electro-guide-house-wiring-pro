package com.example.ui.designer2d

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Window
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.LocalUnitSystem
import com.example.data.local.CircuitEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ElectricalSymbolType
import com.example.data.local.OpeningType
import com.example.data.local.ProjectEntity
import com.example.data.local.RoomEntity
import com.example.data.local.WallSegmentEntity
import com.example.data.local.WireRouteEntity
import com.example.domain.RoutePoint
import com.example.domain.WiringEstimator
import com.example.ui.PlanEditorState
import com.example.ui.components.ElectroTopBar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.round

enum class DesignerLayer { ARCHITECTURE, ELECTRICAL, WIRING }
private enum class ArchTool { SELECT_MOVE, DRAW_WALL }

@Composable
fun Designer2DScreen(
    project: ProjectEntity?,
    planState: PlanEditorState,
    initialLayer: DesignerLayer = DesignerLayer.ARCHITECTURE,
    gridSnapEnabled: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onToggleGridSnap: (Boolean) -> Unit,
    onMutatePlan: ((PlanEditorState) -> PlanEditorState) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSavePlan: () -> Unit,
    onOpen3D: () -> Unit,
    onCreateProjectClick: () -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val unitSystem = LocalUnitSystem.current

    if (project == null) {
        Scaffold(topBar = { ElectroTopBar(strings.designer2D, onBack = onBack) }) { p ->
            Column(modifier = Modifier.fillMaxSize().padding(p).padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Default.Architecture,
                    title = strings.noProjectSelected,
                    body = strings.selectProjectPrompt,
                    action = { Button(onClick = onCreateProjectClick) { Text(strings.newProject) } },
                )
            }
        }
        return
    }

    var layer by remember(initialLayer) { mutableStateOf(initialLayer) }
    var archTool by remember { mutableStateOf(ArchTool.SELECT_MOVE) }
    var scale by remember { mutableFloatStateOf(20f) } // pixels per foot
    var pan by remember { mutableStateOf(Offset(60f, 80f)) }

    var selectedRoomId by remember { mutableStateOf<String?>(null) }
    var selectedPointId by remember { mutableStateOf<String?>(null) }
    var activeSymbol by remember { mutableStateOf(ElectricalSymbolType.LIGHT_POINT) }
    var activeCircuitId by remember(planState.circuits) {
        mutableStateOf(planState.circuits.firstOrNull()?.id ?: "")
    }

    var wallStartPt by remember { mutableStateOf<RoutePoint?>(null) }
    var pendingRoutePts by remember { mutableStateOf<List<RoutePoint>>(emptyList()) }

    var showRoomDialog by remember { mutableStateOf(false) }
    var editingRoom by remember { mutableStateOf<RoomEntity?>(null) }
    var showOpeningDialog by remember { mutableStateOf<OpeningType?>(null) }
    var editingPoint by remember { mutableStateOf<ElectricalPointEntity?>(null) }
    var showCircuitDialog by remember { mutableStateOf(false) }

    fun snap(ft: Double): Double = if (gridSnapEnabled) round(ft * 2.0) / 2.0 else ft
    fun screenToFeet(pt: Offset): RoutePoint = RoutePoint(
        snap(((pt.x - pan.x) / scale).toDouble()),
        snap(((pt.y - pan.y) / scale).toDouble()),
    )

    val estimates = remember(project, planState.circuits, planState.points, planState.routes) {
        WiringEstimator.estimateCircuits(project, planState.circuits, planState.points, planState.routes)
    }
    val totalCableM = estimates.sumOf { it.totalEstimatedMeters }
    val activeCircuit = planState.circuits.firstOrNull { it.id == activeCircuitId } ?: planState.circuits.firstOrNull()
    val activeCircuitColor = activeCircuit?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary

    Scaffold(
        topBar = {
            ElectroTopBar(
                title = project.name,
                subtitle = if (planState.hasUnsavedChanges) "Unsaved changes" else "2D CAD Designer",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("designer_undo_btn")) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = strings.undo)
                    }
                    IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("designer_redo_btn")) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = strings.redo)
                    }
                    IconButton(onClick = onOpen3D, modifier = Modifier.testTag("designer_open_3d_btn")) {
                        Icon(Icons.Default.ViewInAr, contentDescription = strings.designer3D)
                    }
                    IconButton(onClick = onSavePlan, modifier = Modifier.testTag("designer_save_btn")) {
                        Icon(
                            Icons.Default.Save,
                            contentDescription = strings.save,
                            tint = if (planState.hasUnsavedChanges) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
        ) {
            // Layer Selector Bar (keeps Architecture, Electrical Points & Wiring separated!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = layer == DesignerLayer.ARCHITECTURE,
                    onClick = { layer = DesignerLayer.ARCHITECTURE; pendingRoutePts = emptyList() },
                    label = { Text(strings.layerArch) },
                    leadingIcon = { Icon(Icons.Default.Architecture, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("layer_arch_chip"),
                )
                FilterChip(
                    selected = layer == DesignerLayer.ELECTRICAL,
                    onClick = { layer = DesignerLayer.ELECTRICAL; pendingRoutePts = emptyList() },
                    label = { Text(strings.layerElectrical) },
                    leadingIcon = { Icon(Icons.Default.Bolt, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("layer_elec_chip"),
                )
                FilterChip(
                    selected = layer == DesignerLayer.WIRING,
                    onClick = { layer = DesignerLayer.WIRING },
                    label = { Text(strings.layerWiring) },
                    leadingIcon = { Icon(Icons.Default.Cable, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("layer_wiring_chip"),
                )
                FilterChip(
                    selected = gridSnapEnabled,
                    onClick = { onToggleGridSnap(!gridSnapEnabled) },
                    label = { Text(strings.snapGrid) },
                    leadingIcon = { Icon(Icons.Default.GridOn, null, modifier = Modifier.size(16.dp)) },
                )
            }

            // Interactive Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .background(Color(0xFF0A0F1A), RoundedCornerShape(16.dp)),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(layer, archTool, activeSymbol, activeCircuitId, gridSnapEnabled, scale, pan, planState) {
                            detectTapGestures { offset ->
                                val world = screenToFeet(offset)
                                when (layer) {
                                    DesignerLayer.ARCHITECTURE -> {
                                        if (archTool == ArchTool.DRAW_WALL) {
                                            val start = wallStartPt
                                            if (start == null) {
                                                wallStartPt = world
                                            } else {
                                                val newWall = WallSegmentEntity(
                                                    projectId = project.id,
                                                    startXFt = start.x,
                                                    startYFt = start.y,
                                                    endXFt = world.x,
                                                    endYFt = world.y,
                                                    heightFt = project.wallHeightFt,
                                                )
                                                onMutatePlan { st -> st.copy(walls = st.walls + newWall) }
                                                wallStartPt = null
                                            }
                                        } else {
                                            val hit = planState.rooms.lastOrNull { r ->
                                                world.x >= r.xFt && world.x <= r.xFt + r.widthFt &&
                                                    world.y >= r.yFt && world.y <= r.yFt + r.lengthFt
                                            }
                                            selectedRoomId = hit?.id
                                        }
                                    }

                                    DesignerLayer.ELECTRICAL -> {
                                        val hitPt = planState.points.lastOrNull { pt ->
                                            hypot(world.x - pt.xFt, world.y - pt.yFt) < (24.0 / scale)
                                        }
                                        if (hitPt != null) {
                                            selectedPointId = hitPt.id
                                            editingPoint = hitPt
                                        } else {
                                            val roomHit = planState.rooms.lastOrNull { r ->
                                                world.x >= r.xFt && world.x <= r.xFt + r.widthFt &&
                                                    world.y >= r.yFt && world.y <= r.yFt + r.lengthFt
                                            }
                                            val defaultCircuitId = planState.circuits
                                                .firstOrNull { it.circuitType == activeSymbol.defaultCircuit.name }?.id
                                                ?: activeCircuit?.id ?: ""
                                            val newPt = ElectricalPointEntity(
                                                id = UUID.randomUUID().toString(),
                                                projectId = project.id,
                                                roomId = roomHit?.id ?: "",
                                                symbolType = activeSymbol.name,
                                                xFt = world.x,
                                                yFt = world.y,
                                                heightFt = activeSymbol.defaultHeightFt,
                                                circuitId = defaultCircuitId,
                                                description = activeSymbol.labelEn,
                                                quantity = 1,
                                                wattRating = activeSymbol.defaultWatts,
                                            )
                                            onMutatePlan { st -> st.copy(points = st.points + newPt) }
                                            selectedPointId = newPt.id
                                        }
                                    }

                                    DesignerLayer.WIRING -> {
                                        // Snap to nearest electrical point if tapped nearby
                                        val nearest = planState.points.minByOrNull { hypot(world.x - it.xFt, world.y - it.yFt) }
                                        val snappedPt = if (nearest != null && hypot(world.x - nearest.xFt, world.y - nearest.yFt) < 2.0) {
                                            RoutePoint(nearest.xFt, nearest.yFt)
                                        } else {
                                            world
                                        }
                                        pendingRoutePts = pendingRoutePts + snappedPt
                                    }
                                }
                            }
                        }
                        .pointerInput(layer, selectedRoomId, gridSnapEnabled, scale) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val selRoom = planState.rooms.firstOrNull { it.id == selectedRoomId }
                                if (layer == DesignerLayer.ARCHITECTURE && archTool == ArchTool.SELECT_MOVE && selRoom != null) {
                                    val dxFt = (dragAmount.x / scale).toDouble()
                                    val dyFt = (dragAmount.y / scale).toDouble()
                                    onMutatePlan { st ->
                                        st.copy(
                                            rooms = st.rooms.map { r ->
                                                if (r.id == selRoom.id) r.copy(xFt = r.xFt + dxFt, yFt = r.yFt + dyFt) else r
                                            }
                                        )
                                    }
                                } else {
                                    pan = pan + dragAmount
                                }
                            }
                        },
                ) {
                    drawBlueprintGrid(scale, pan, isDark = true)
                    drawRoomsAndOpenings(
                        rooms = planState.rooms,
                        openings = planState.openings,
                        walls = planState.walls,
                        selectedRoomId = if (layer == DesignerLayer.ARCHITECTURE) selectedRoomId else null,
                        scalePxPerFt = scale,
                        pan = pan,
                        unitSystem = unitSystem,
                        isDark = true,
                        dimAlpha = if (layer == DesignerLayer.WIRING) 0.55f else 1f,
                    )
                    if (layer == DesignerLayer.WIRING) {
                        drawWireRoutes(
                            routes = planState.routes,
                            pendingRoute = pendingRoutePts,
                            circuits = planState.circuits,
                            scalePxPerFt = scale,
                            pan = pan,
                            activeCircuitColor = activeCircuitColor,
                        )
                    }
                    if (layer != DesignerLayer.ARCHITECTURE) {
                        drawElectricalPoints(
                            points = planState.points,
                            circuits = planState.circuits,
                            selectedPointId = selectedPointId,
                            scalePxPerFt = scale,
                            pan = pan,
                        )
                    }
                    // Pending wall start marker
                    wallStartPt?.let { s ->
                        drawCircle(
                            Color(0xFF00D4FF),
                            radius = 8f,
                            center = Offset(pan.x + s.x.toFloat() * scale, pan.y + s.y.toFloat() * scale),
                        )
                    }
                }

                // Zoom Controls overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(shape = RoundedCornerShape(12.dp), color = Color(0xCC101622), border = BorderStroke(1.dp, Color(0xFF2A3650))) {
                        Column {
                            IconButton(onClick = { scale = (scale * 1.25f).coerceAtMost(60f) }) {
                                Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = Color.White)
                            }
                            IconButton(onClick = { scale = (scale * 0.8f).coerceAtLeast(8f) }) {
                                Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = Color.White)
                            }
                        }
                    }
                }

                // Live readout badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xD9101622),
                    border = BorderStroke(1.dp, Color(0xFF2A3650)),
                ) {
                    Text(
                        text = "Rooms:${planState.rooms.size}  Pts:${planState.points.sumOf { it.quantity }}  Cable:${"%.1f".format(totalCableM)}m",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = Color(0xFF64B5F6),
                    )
                }
            }

            // Contextual Tool Palette per Layer
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                when (layer) {
                    DesignerLayer.ARCHITECTURE -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { editingRoom = null; showRoomDialog = true },
                                modifier = Modifier.testTag("add_room_btn"),
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.addRoom)
                            }
                            FilterChip(
                                selected = archTool == ArchTool.DRAW_WALL,
                                onClick = {
                                    archTool = if (archTool == ArchTool.DRAW_WALL) ArchTool.SELECT_MOVE else ArchTool.DRAW_WALL
                                    wallStartPt = null
                                },
                                label = { Text(if (wallStartPt != null) "Tap end pt" else strings.drawWall) },
                            )
                            val selRoom = planState.rooms.firstOrNull { it.id == selectedRoomId }
                            if (selRoom != null) {
                                FilterChip(
                                    selected = false,
                                    onClick = { editingRoom = selRoom; showRoomDialog = true },
                                    label = { Text("Edit ${selRoom.name}") },
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { showOpeningDialog = OpeningType.DOOR },
                                    label = { Text(strings.addDoor) },
                                    leadingIcon = { Icon(Icons.Default.DoorFront, null, modifier = Modifier.size(16.dp)) },
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { showOpeningDialog = OpeningType.WINDOW },
                                    label = { Text(strings.addWindow) },
                                    leadingIcon = { Icon(Icons.Default.Window, null, modifier = Modifier.size(16.dp)) },
                                )
                            }
                        }
                    }

                    DesignerLayer.ELECTRICAL -> {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ElectricalSymbolType.entries.forEach { sym ->
                                    FilterChip(
                                        selected = activeSymbol == sym,
                                        onClick = { activeSymbol = sym },
                                        label = { Text("${sym.shortCode} ${sym.labelEn.substringBefore(" ")}") },
                                    )
                                }
                            }
                            Text(
                                text = "Tap canvas to place ${activeSymbol.labelEn} • Tap existing symbol to edit height/circuit",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    DesignerLayer.WIRING -> {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                planState.circuits.forEach { c ->
                                    FilterChip(
                                        selected = activeCircuit?.id == c.id,
                                        onClick = { activeCircuitId = c.id },
                                        label = { Text("${c.name} (${c.cableSizeMm2}mm²)") },
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = {
                                        if (pendingRoutePts.size >= 2 && activeCircuit != null) {
                                            val route = WireRouteEntity(
                                                id = UUID.randomUUID().toString(),
                                                projectId = project.id,
                                                circuitId = activeCircuit.id,
                                                pointsJson = WiringEstimator.encodeWaypoints(pendingRoutePts),
                                                verticalDropCount = 2,
                                                switchConnectionCount = if (activeCircuit.circuitType == "LIGHTING") 1 else 0,
                                            )
                                            onMutatePlan { st -> st.copy(routes = st.routes + route) }
                                            pendingRoutePts = emptyList()
                                        }
                                    },
                                    enabled = pendingRoutePts.size >= 2 && activeCircuit != null,
                                ) {
                                    Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Finish Route (${pendingRoutePts.size})")
                                }
                                FilterChip(
                                    selected = false,
                                    onClick = { showCircuitDialog = true },
                                    label = { Text("Cable Schedule") },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRoomDialog) {
        val target = editingRoom
        AddEditRoomDialog(
            existingRoom = target,
            unitSystem = unitSystem,
            onDismiss = { showRoomDialog = false },
            onSave = { name, wFt, lFt, hFt ->
                onMutatePlan { st ->
                    if (target == null) {
                        val nextX = if (st.rooms.isEmpty()) 2.0 else (st.rooms.maxOf { it.xFt + it.widthFt } + 0.5)
                        st.copy(
                            rooms = st.rooms + RoomEntity(
                                id = UUID.randomUUID().toString(),
                                projectId = project.id,
                                name = name,
                                xFt = nextX,
                                yFt = 2.0,
                                widthFt = wFt,
                                lengthFt = lFt,
                                wallHeightFt = hFt,
                            )
                        )
                    } else {
                        st.copy(rooms = st.rooms.map { if (it.id == target.id) it.copy(name = name, widthFt = wFt, lengthFt = lFt, wallHeightFt = hFt) else it })
                    }
                }
                showRoomDialog = false
            },
            onRotate = if (target != null) {
                {
                    onMutatePlan { st ->
                        st.copy(rooms = st.rooms.map { if (it.id == target.id) it.copy(widthFt = it.lengthFt, lengthFt = it.widthFt, rotationDeg = (it.rotationDeg + 90) % 360) else it })
                    }
                    showRoomDialog = false
                }
            } else null,
            onDelete = if (target != null) {
                {
                    onMutatePlan { st ->
                        st.copy(
                            rooms = st.rooms.filterNot { it.id == target.id },
                            openings = st.openings.filterNot { it.roomId == target.id },
                        )
                    }
                    selectedRoomId = null
                    showRoomDialog = false
                }
            } else null,
        )
    }

    showOpeningDialog?.let { opType ->
        val room = planState.rooms.firstOrNull { it.id == selectedRoomId }
        if (room != null) {
            AddOpeningDialog(
                room = room,
                projectId = project.id,
                initialType = opType,
                onDismiss = { showOpeningDialog = null },
                onAdd = { opening ->
                    onMutatePlan { st -> st.copy(openings = st.openings + opening) }
                    showOpeningDialog = null
                },
            )
        }
    }

    editingPoint?.let { pt ->
        EditElectricalPointDialog(
            point = pt,
            circuits = planState.circuits,
            onDismiss = { editingPoint = null },
            onSave = { updated ->
                onMutatePlan { st -> st.copy(points = st.points.map { if (it.id == updated.id) updated else it }) }
                editingPoint = null
            },
            onDelete = {
                onMutatePlan { st -> st.copy(points = st.points.filterNot { it.id == pt.id }) }
                selectedPointId = null
                editingPoint = null
            },
        )
    }

    if (showCircuitDialog) {
        CircuitScheduleDialog(
            projectId = project.id,
            estimates = estimates,
            onDismiss = { showCircuitDialog = false },
            onAddCircuit = { circuit ->
                onMutatePlan { st -> st.copy(circuits = st.circuits + circuit) }
                activeCircuitId = circuit.id
            },
        )
    }
}
