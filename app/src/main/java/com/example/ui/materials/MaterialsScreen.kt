package com.example.ui.materials

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.LocalAppStrings
import com.example.core.MeasurementUtils
import com.example.data.local.MaterialEntity
import com.example.data.local.ProjectEntity
import com.example.domain.WiringEstimator
import com.example.ui.PlanEditorState
import com.example.ui.components.ElectroTopBar
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.UUID

@Composable
fun MaterialsScreen(
    materials: List<MaterialEntity>,
    activeProject: ProjectEntity?,
    planState: PlanEditorState,
    language: AppLanguage,
    onSaveMaterial: (MaterialEntity) -> Unit,
    onDeleteMaterial: (MaterialEntity) -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var showTakeoffTab by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var editingMaterial by remember { mutableStateOf<MaterialEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(materials, searchQuery) {
        if (searchQuery.isBlank()) materials
        else materials.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true) ||
                it.nameSi.contains(searchQuery, ignoreCase = true)
        }
    }

    val takeoffItems = remember(activeProject, planState, materials) {
        if (activeProject == null) emptyList()
        else WiringEstimator.buildTakeoffFromProject(activeProject, planState.circuits, planState.points, planState.routes, materials)
    }
    val takeoffTotal = takeoffItems.sumOf { it.lineTotal }

    Scaffold(
        topBar = {
            ElectroTopBar(
                title = strings.materialCalculator,
                subtitle = "${materials.size} editable items",
                onBack = onBack,
                actions = {
                    IconButton(onClick = {
                        val exportText = buildString {
                            appendLine("ELECTRO GUIDE – MATERIAL LIST")
                            activeProject?.let { appendLine("Project: ${it.name}") }
                            appendLine("--------------------------------")
                            val rows = if (showTakeoffTab && takeoffItems.isNotEmpty()) takeoffItems else emptyList()
                            if (rows.isNotEmpty()) {
                                rows.forEach {
                                    appendLine("${it.name} | ${"%.1f".format(it.quantity)} ${it.unit} | ${MeasurementUtils.formatCurrency(it.lineTotal)}")
                                }
                                appendLine("--------------------------------")
                                appendLine("TOTAL: ${MeasurementUtils.formatCurrency(takeoffTotal)}")
                            } else {
                                filtered.forEach {
                                    appendLine("${it.name} (${it.unit}) - Rate: ${MeasurementUtils.formatCurrency(it.unitPrice)}")
                                }
                            }
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Electro Guide Material List")
                            putExtra(Intent.EXTRA_TEXT, exportText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Export Material List"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Export material list")
                    }
                },
            )
        },
        floatingActionButton = {
            if (!showTakeoffTab) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("materials_add_fab"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add product")
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = !showTakeoffTab,
                    onClick = { showTakeoffTab = false },
                    label = { Text("Price Catalog (${materials.size})") },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = showTakeoffTab,
                    onClick = { showTakeoffTab = true },
                    label = { Text("Project Takeoff (${takeoffItems.size})") },
                    modifier = Modifier.weight(1f),
                )
            }

            if (!showTakeoffTab) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(strings.search) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                )
                Text(
                    text = "Tap any item to set your current supplier unit price (prices are never hardcoded).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.id }) { mat ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingMaterial = mat },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (language == AppLanguage.SI && mat.nameSi.isNotBlank()) mat.nameSi else mat.name,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "${mat.category} • ${mat.unit}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (mat.unitPrice > 0.0) MeasurementUtils.formatCurrency(mat.unitPrice) else "Set Price",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = if (mat.unitPrice > 0.0) MaterialTheme.colorScheme.primary else CautionAmber,
                                    )
                                    if (mat.isCustom) {
                                        IconButton(onClick = { onDeleteMaterial(mat) }) {
                                            Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (takeoffItems.isEmpty()) {
                        item {
                            Text(
                                text = "No circuits or electrical points placed in the active project yet. Add rooms & points in the 2D Designer to compute an automatic Bill of Quantities.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(takeoffItems) { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${"%.1f".format(item.quantity)} ${item.unit} × ${MeasurementUtils.formatCurrency(item.unitPrice)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        MeasurementUtils.formatCurrency(item.lineTotal),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("ESTIMATED MATERIAL TOTAL", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        MeasurementUtils.formatCurrency(takeoffTotal),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingMaterial != null) {
        MaterialEditorDialog(
            existing = editingMaterial,
            onDismiss = { showAddDialog = false; editingMaterial = null },
            onSave = { mat ->
                onSaveMaterial(mat)
                showAddDialog = false
                editingMaterial = null
            },
        )
    }
}

@Composable
private fun MaterialEditorDialog(
    existing: MaterialEntity?,
    onDismiss: () -> Unit,
    onSave: (MaterialEntity) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var nameSi by remember { mutableStateOf(existing?.nameSi ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "Accessories") }
    var unit by remember { mutableStateOf(existing?.unit ?: "Pcs") }
    var price by remember { mutableStateOf(if ((existing?.unitPrice ?: 0.0) > 0) existing!!.unitPrice.toString() else "") }
    var notes by remember { mutableStateOf(existing?.specNotes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Material Product" else "Edit Material & Price") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name (EN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameSi, onValueChange = { nameSi = it }, label = { Text("Product Name (සිංහල)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Unit Price (LKR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Spec Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    onSave(
                        MaterialEntity(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            nameSi = nameSi.trim(),
                            category = category.ifBlank { "General" },
                            unit = unit.ifBlank { "Pcs" },
                            unitPrice = (price.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                            specNotes = notes.trim(),
                            isCustom = existing?.isCustom ?: true,
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
