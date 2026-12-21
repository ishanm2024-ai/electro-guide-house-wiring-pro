package com.example.ui.designer2d

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.MeasurementUtils
import com.example.core.UnitSystem
import com.example.data.local.CircuitEntity
import com.example.data.local.CircuitType
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ElectricalSymbolType
import com.example.data.local.OpeningEntity
import com.example.data.local.OpeningType
import com.example.data.local.RoomEntity
import com.example.data.local.WallSide
import com.example.domain.CircuitCableEstimate
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.UUID

@Composable
fun AddEditRoomDialog(
    existingRoom: RoomEntity?,
    unitSystem: UnitSystem,
    onDismiss: () -> Unit,
    onSave: (name: String, widthFt: Double, lengthFt: Double, wallHeightFt: Double) -> Unit,
    onDelete: (() -> Unit)? = null,
    onRotate: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf(existingRoom?.name ?: "Living Room") }
    var widthInput by remember {
        val v = existingRoom?.widthFt ?: 12.0
        mutableStateOf(if (unitSystem == UnitSystem.METRIC) "%.2f".format(MeasurementUtils.feetToMeters(v)) else v.toString())
    }
    var lengthInput by remember {
        val v = existingRoom?.lengthFt ?: 14.0
        mutableStateOf(if (unitSystem == UnitSystem.METRIC) "%.2f".format(MeasurementUtils.feetToMeters(v)) else v.toString())
    }
    var heightInput by remember { mutableStateOf((existingRoom?.wallHeightFt ?: 10.0).toString()) }
    val unitLabel = if (unitSystem == UnitSystem.METRIC) "m" else "ft"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingRoom == null) "Add Room" else "Edit Room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Room Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = widthInput,
                        onValueChange = { widthInput = it },
                        label = { Text("Width ($unitLabel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = lengthInput,
                        onValueChange = { lengthInput = it },
                        label = { Text("Length ($unitLabel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = heightInput,
                    onValueChange = { heightInput = it },
                    label = { Text("Wall Height (ft)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (existingRoom != null && onRotate != null && onDelete != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onRotate, modifier = Modifier.weight(1f)) { Text("Rotate 90°") }
                        OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val rawW = (widthInput.toDoubleOrNull() ?: 12.0).coerceAtLeast(3.0)
                val rawL = (lengthInput.toDoubleOrNull() ?: 14.0).coerceAtLeast(3.0)
                val wFt = if (unitSystem == UnitSystem.METRIC) MeasurementUtils.metersToFeet(rawW) else rawW
                val lFt = if (unitSystem == UnitSystem.METRIC) MeasurementUtils.metersToFeet(rawL) else rawL
                val hFt = (heightInput.toDoubleOrNull() ?: 10.0).coerceIn(7.0, 20.0)
                onSave(name.ifBlank { "Room" }, wFt, lFt, hFt)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AddOpeningDialog(
    room: RoomEntity,
    projectId: String,
    initialType: OpeningType,
    onDismiss: () -> Unit,
    onAdd: (OpeningEntity) -> Unit,
) {
    var type by remember { mutableStateOf(initialType) }
    var side by remember { mutableStateOf(WallSide.BOTTOM) }
    var widthFt by remember { mutableStateOf(if (initialType == OpeningType.DOOR) "3.0" else "4.0") }
    var offsetFt by remember { mutableStateOf("2.0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add ${type.labelEn} to ${room.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OpeningType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = t
                                widthFt = if (t == OpeningType.DOOR) "3.0" else "4.0"
                            },
                            label = { Text(t.labelEn) },
                        )
                    }
                }
                Text("Wall Side", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WallSide.entries.forEach { s ->
                        FilterChip(selected = side == s, onClick = { side = s }, label = { Text(s.labelEn.take(1)) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = widthFt, onValueChange = { widthFt = it }, label = { Text("Width (ft)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = offsetFt, onValueChange = { offsetFt = it }, label = { Text("Offset (ft)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val maxSpan = if (side == WallSide.TOP || side == WallSide.BOTTOM) room.widthFt else room.lengthFt
                val w = (widthFt.toDoubleOrNull() ?: 3.0).coerceIn(1.5, (maxSpan - 0.5).coerceAtLeast(1.5))
                val off = (offsetFt.toDoubleOrNull() ?: 1.0).coerceIn(0.0, (maxSpan - w).coerceAtLeast(0.0))
                onAdd(
                    OpeningEntity(
                        projectId = projectId,
                        roomId = room.id,
                        type = type.name,
                        wallSide = side.name,
                        offsetFt = off,
                        widthFt = w,
                        heightFt = if (type == OpeningType.DOOR) 7.0 else 4.0,
                        sillHeightFt = if (type == OpeningType.DOOR) 0.0 else 3.0,
                    )
                )
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun EditElectricalPointDialog(
    point: ElectricalPointEntity,
    circuits: List<CircuitEntity>,
    onDismiss: () -> Unit,
    onSave: (ElectricalPointEntity) -> Unit,
    onDelete: () -> Unit,
) {
    val sym = enumValues<ElectricalSymbolType>().firstOrNull { it.name == point.symbolType }
    var heightFt by remember { mutableStateOf(point.heightFt.toString()) }
    var quantity by remember { mutableStateOf(point.quantity.toString()) }
    var watts by remember { mutableStateOf(point.wattRating.toString()) }
    var description by remember { mutableStateOf(point.description) }
    var selectedCircuitId by remember { mutableStateOf(point.circuitId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(sym?.labelEn ?: point.symbolType) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = heightFt, onValueChange = { heightFt = it }, label = { Text("Height (ft)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = quantity, onValueChange = { quantity = it }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = watts, onValueChange = { watts = it }, label = { Text("Power Rating (W)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description / Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Assign Circuit", style = MaterialTheme.typography.labelMedium)
                circuits.forEach { c ->
                    FilterChip(
                        selected = selectedCircuitId == c.id,
                        onClick = { selectedCircuitId = c.id },
                        label = { Text("${c.name} (${c.cableSizeMm2}mm² • ${c.mcbAmps}A)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Text("Delete Point", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    point.copy(
                        heightFt = (heightFt.toDoubleOrNull() ?: point.heightFt).coerceIn(0.2, 16.0),
                        quantity = (quantity.toIntOrNull() ?: 1).coerceIn(1, 50),
                        wattRating = (watts.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        description = description.trim(),
                        circuitId = selectedCircuitId,
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun CircuitScheduleDialog(
    projectId: String,
    estimates: List<CircuitCableEstimate>,
    onDismiss: () -> Unit,
    onAddCircuit: (CircuitEntity) -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var newType by remember { mutableStateOf(CircuitType.SOCKET) }
    var wastage by remember { mutableStateOf("10") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Circuits & Cable Lengths") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Lengths include horizontal routed path + vertical ceiling/point drops + switch drops + wastage allowance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyColumn(modifier = Modifier.height(190.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(estimates) { est ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text("${est.circuit.name} (${est.circuit.dbName})", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${est.circuit.cableSizeMm2}mm² • ${est.circuit.mcbAmps}A MCB • ${est.connectedPointCount} pts • ${est.routeCount} route(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    "Total: ${"%.1f".format(est.totalEstimatedMeters)}m  (H:${"%.1f".format(est.horizontalMeters)} + V:${"%.1f".format(est.verticalDropMeters)} + Sw:${"%.1f".format(est.switchDropMeters)} + W:${"%.1f".format(est.wastageMeters)})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("New Circuit Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(CircuitType.LIGHTING, CircuitType.SOCKET, CircuitType.AC, CircuitType.WATER_HEATER).forEach { ct ->
                        FilterChip(selected = newType == ct, onClick = { newType = ct }, label = { Text(ct.name.take(4)) })
                    }
                }
                OutlinedTextField(value = wastage, onValueChange = { wastage = it }, label = { Text("Wastage %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                if (newName.isNotBlank()) {
                    onAddCircuit(
                        CircuitEntity(
                            id = UUID.randomUUID().toString(),
                            projectId = projectId,
                            name = newName.trim(),
                            circuitType = newType.name,
                            dbName = "Main DB",
                            mcbAmps = newType.defaultMcbAmps,
                            cableSizeMm2 = newType.defaultCableMm2,
                            colorHex = newType.colorHex,
                            wastagePct = (wastage.toDoubleOrNull() ?: 10.0).coerceIn(0.0, 50.0),
                        )
                    )
                    newName = ""
                }
            }) { Text("Add Circuit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
