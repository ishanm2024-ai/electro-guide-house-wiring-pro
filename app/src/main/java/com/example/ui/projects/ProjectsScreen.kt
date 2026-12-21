package com.example.ui.projects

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.MeasurementUtils
import com.example.data.local.PhaseType
import com.example.data.local.ProjectEntity
import com.example.ui.components.ElectroTopBar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SafetyGreen

@Composable
fun ProjectsScreen(
    projects: List<ProjectEntity>,
    activeProjectId: String?,
    defaultDropFt: Double,
    defaultSwitchDropFt: Double,
    defaultWastagePct: Double,
    openCreateDialogImmediately: Boolean = false,
    onBack: () -> Unit,
    onSelectProject: (String) -> Unit,
    onOpen2D: (String) -> Unit,
    onOpen3D: (String) -> Unit,
    onOpenPdf: (String) -> Unit,
    onCreateProject: (String, String, String, String, Double, Double, Double, Double, Double) -> Unit,
    onDeleteProject: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    var showCreate by remember { mutableStateOf(openCreateDialogImmediately) }
    var deleteCandidate by remember { mutableStateOf<ProjectEntity?>(null) }

    Scaffold(
        topBar = {
            ElectroTopBar(
                title = strings.myProjects,
                subtitle = "${projects.size} saved offline",
                onBack = onBack,
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("projects_add_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.newProject)
            }
        },
    ) { padding ->
        if (projects.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
            ) {
                EmptyStatePanel(
                    icon = Icons.Default.FolderOpen,
                    title = strings.noProjectSelected,
                    body = strings.selectProjectPrompt,
                    action = {
                        Button(
                            onClick = { showCreate = true },
                            modifier = Modifier.testTag("empty_create_project_btn"),
                        ) {
                            Icon(Icons.Default.Add, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.newProject)
                        }
                    },
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(projects, key = { it.id }) { proj ->
                    val isActive = proj.id == activeProjectId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectProject(proj.id) }
                            .testTag("project_card_${proj.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            if (isActive) 1.5.dp else 1.dp,
                            if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(proj.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = listOfNotNull(
                                            proj.clientName.ifBlank { null },
                                            proj.location.ifBlank { null },
                                        ).joinToString(" • ").ifBlank { "Residential Wiring Project" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isActive) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            "ACTIVE",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { deleteCandidate = proj },
                                    modifier = Modifier.testTag("delete_project_${proj.id}"),
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${proj.phaseType.replace("_", " ")} • ${proj.supplyVoltage.toInt()}V • H:${proj.wallHeightFt}ft • Wastage:${proj.wastagePercent}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Updated ${MeasurementUtils.formatDateTime(proj.updatedAt)}  •  ${if (proj.isDirty) "Local" else "Synced"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (proj.isDirty) MaterialTheme.colorScheme.onSurfaceVariant else SafetyGreen,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onOpen2D(proj.id) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.Architecture, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("2D", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onOpen3D(proj.id) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.ViewInAr, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("3D", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onOpenPdf(proj.id) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PDF", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        NewProjectDialog(
            defaultDropFt = defaultDropFt,
            defaultSwitchDropFt = defaultSwitchDropFt,
            defaultWastagePct = defaultWastagePct,
            onDismiss = { showCreate = false },
            onCreate = { name, client, loc, phase, volt, wallH, dropFt, swDropFt, waste ->
                onCreateProject(name, client, loc, phase, volt, wallH, dropFt, swDropFt, waste)
                showCreate = false
            },
        )
    }

    deleteCandidate?.let { proj ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Project?") },
            text = { Text("Permanently remove \"${proj.name}\" and all saved rooms, points, and wiring routes?") },
            confirmButton = {
                Button(onClick = {
                    onDeleteProject(proj.id)
                    deleteCandidate = null
                }) { Text(strings.delete) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text(strings.cancel) }
            },
        )
    }
}

@Composable
fun NewProjectDialog(
    defaultDropFt: Double,
    defaultSwitchDropFt: Double,
    defaultWastagePct: Double,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, Double, Double, Double, Double, Double) -> Unit,
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var phase by remember { mutableStateOf(PhaseType.SINGLE_PHASE) }
    var wallHeight by remember { mutableStateOf("10") }
    var dropFt by remember { mutableStateOf(defaultDropFt.toString()) }
    var switchDropFt by remember { mutableStateOf(defaultSwitchDropFt.toString()) }
    var wastage by remember { mutableStateOf(defaultWastagePct.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newProject) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Project Name *") },
                    singleLine = true,
                    isError = error != null,
                    modifier = Modifier.fillMaxWidth().testTag("new_project_name_input"),
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                OutlinedTextField(value = client, onValueChange = { client = it }, label = { Text("Client Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Site Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = phase == PhaseType.SINGLE_PHASE,
                        onClick = { phase = PhaseType.SINGLE_PHASE },
                        label = { Text("1Ø 230V") },
                    )
                    FilterChip(
                        selected = phase == PhaseType.THREE_PHASE,
                        onClick = { phase = PhaseType.THREE_PHASE },
                        label = { Text("3Ø 400V") },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wallHeight,
                        onValueChange = { wallHeight = it },
                        label = { Text("Wall H (ft)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = wastage,
                        onValueChange = { wastage = it },
                        label = { Text("Wastage %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dropFt,
                        onValueChange = { dropFt = it },
                        label = { Text("Drop (ft)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = switchDropFt,
                        onValueChange = { switchDropFt = it },
                        label = { Text("Sw Drop (ft)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        error = "Enter a project name"
                        return@Button
                    }
                    val voltage = if (phase == PhaseType.THREE_PHASE) 400.0 else 230.0
                    onCreate(
                        name, client, location, phase.name, voltage,
                        wallHeight.toDoubleOrNull() ?: 10.0,
                        dropFt.toDoubleOrNull() ?: defaultDropFt,
                        switchDropFt.toDoubleOrNull() ?: defaultSwitchDropFt,
                        wastage.toDoubleOrNull() ?: defaultWastagePct,
                    )
                },
                modifier = Modifier.testTag("confirm_create_project_btn"),
            ) { Text(strings.create) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}
