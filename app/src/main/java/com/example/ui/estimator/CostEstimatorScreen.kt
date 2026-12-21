package com.example.ui.estimator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.MeasurementUtils
import com.example.data.local.CustomerEntity
import com.example.data.local.MaterialEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.QuotationEntity
import com.example.domain.PdfReportType
import com.example.domain.WiringEstimator
import com.example.ui.PlanEditorState
import com.example.ui.components.ElectroTopBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SafetyGreen
import java.util.UUID

@Composable
fun CostEstimatorScreen(
    activeProject: ProjectEntity?,
    planState: PlanEditorState,
    materials: List<MaterialEntity>,
    customers: List<CustomerEntity>,
    quotations: List<QuotationEntity>,
    onSaveQuotation: (QuotationEntity) -> Unit,
    onExportPdf: (QuotationEntity, PdfReportType) -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current

    val autoMaterialCost = remember(activeProject, planState, materials) {
        if (activeProject == null) 0.0
        else WiringEstimator.buildTakeoffFromProject(activeProject, planState.circuits, planState.points, planState.routes, materials)
            .sumOf { it.lineTotal }
    }

    var title by remember(activeProject) { mutableStateOf(activeProject?.name?.let { "$it - Estimate" } ?: "House Wiring Estimate") }
    var docType by remember { mutableStateOf("QUOTATION") }
    var selectedCustomerId by remember { mutableStateOf(customers.firstOrNull()?.id ?: "") }
    var matCostStr by remember(autoMaterialCost) { mutableStateOf(if (autoMaterialCost > 0) "%.2f".format(autoMaterialCost) else "0") }
    var labourStr by remember { mutableStateOf("0") }
    var transportStr by remember { mutableStateOf("0") }
    var extraStr by remember { mutableStateOf("0") }
    var marginStr by remember { mutableStateOf("15") }
    var adjustStr by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("Includes installation & basic testing. Valid for 14 days.") }

    val matCost = matCostStr.toDoubleOrNull() ?: 0.0
    val labourCost = labourStr.toDoubleOrNull() ?: 0.0
    val transportCost = transportStr.toDoubleOrNull() ?: 0.0
    val extraCost = extraStr.toDoubleOrNull() ?: 0.0
    val marginPct = marginStr.toDoubleOrNull() ?: 0.0
    val adjustment = adjustStr.toDoubleOrNull() ?: 0.0
    val base = matCost + labourCost + transportCost + extraCost
    val profitAmount = base * (marginPct / 100.0)
    val finalTotal = WiringEstimator.calculateEstimateTotal(matCost, labourCost, transportCost, extraCost, marginPct, adjustment)

    fun buildCurrentRecord(): QuotationEntity {
        val takeoff = if (activeProject != null) {
            WiringEstimator.buildTakeoffFromProject(activeProject, planState.circuits, planState.points, planState.routes, materials)
        } else emptyList()
        val prefix = if (docType == "INVOICE") "INV" else "QT"
        return QuotationEntity(
            id = UUID.randomUUID().toString(),
            projectId = activeProject?.id ?: "",
            customerId = selectedCustomerId,
            docType = docType,
            refNumber = "$prefix-${(1000..9999).random()}",
            title = title.ifBlank { "Electrical Estimate" },
            itemsJson = WiringEstimator.encodeTakeoffItems(takeoff),
            materialCost = matCost,
            labourCost = labourCost,
            transportCost = transportCost,
            additionalExpenses = extraCost,
            profitMarginPct = marginPct,
            manualAdjustment = adjustment,
            totalAmount = finalTotal,
            notes = notes,
            status = if (docType == "INVOICE") "UNPAID" else "SENT",
        )
    }

    Scaffold(
        topBar = {
            ElectroTopBar(
                title = strings.costEstimator,
                subtitle = activeProject?.name ?: "Standalone Estimate",
                onBack = onBack,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Estimate / Quote Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = docType == "QUOTATION", onClick = { docType = "QUOTATION" }, label = { Text("Quotation") })
                            FilterChip(selected = docType == "INVOICE", onClick = { docType = "INVOICE" }, label = { Text("Invoice") })
                        }
                        if (customers.isNotEmpty()) {
                            Text("Link Customer", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                customers.take(4).forEach { cust ->
                                    FilterChip(
                                        selected = selectedCustomerId == cust.id,
                                        onClick = { selectedCustomerId = cust.id },
                                        label = { Text(cust.name.substringBefore(" ")) },
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = matCostStr, onValueChange = { matCostStr = it }, label = { Text(strings.materialCost) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                            OutlinedTextField(value = labourStr, onValueChange = { labourStr = it }, label = { Text(strings.labourCost) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = transportStr, onValueChange = { transportStr = it }, label = { Text(strings.transportCost) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                            OutlinedTextField(value = extraStr, onValueChange = { extraStr = it }, label = { Text(strings.additionalExpenses) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = marginStr, onValueChange = { marginStr = it }, label = { Text("${strings.profitMargin} (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                            OutlinedTextField(value = adjustStr, onValueChange = { adjustStr = it }, label = { Text(strings.manualAdjustment) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Terms & Notes") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SummaryRow("Base Cost", MeasurementUtils.formatCurrency(base))
                        SummaryRow("Profit Margin (${"%.1f".format(marginPct)}%)", MeasurementUtils.formatCurrency(profitAmount))
                        SummaryRow("Manual Adjustment", MeasurementUtils.formatCurrency(adjustment))
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.finalEstimate, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                MeasurementUtils.formatCurrency(finalTotal),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveQuotation(buildCurrentRecord()) },
                        modifier = Modifier.weight(1f).testTag("save_quotation_btn"),
                    ) {
                        Icon(Icons.Default.Save, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save $docType")
                    }
                    OutlinedButton(
                        onClick = {
                            val rec = buildCurrentRecord()
                            onSaveQuotation(rec)
                            onExportPdf(rec, if (docType == "INVOICE") PdfReportType.FINAL_INVOICE else PdfReportType.CUSTOMER_QUOTATION)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.PictureAsPdf, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF Quote")
                    }
                }
            }

            if (quotations.isNotEmpty()) {
                item {
                    Text("Saved Quotations & Invoices (${quotations.size})", style = MaterialTheme.typography.titleMedium)
                }
                items(quotations, key = { it.id }) { q ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${q.refNumber} • ${q.title}", style = MaterialTheme.typography.titleSmall)
                                Text(q.docType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                "Total: ${MeasurementUtils.formatCurrency(q.totalAmount)}  •  Paid: ${MeasurementUtils.formatCurrency(q.amountPaid)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (q.amountPaid >= q.totalAmount - 0.01 && q.totalAmount > 0) SafetyGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(onClick = {
                                onExportPdf(q, if (q.docType == "INVOICE") PdfReportType.FINAL_INVOICE else PdfReportType.CUSTOMER_QUOTATION)
                            }) {
                                Icon(Icons.Default.PictureAsPdf, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export A4 PDF")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily))
    }
}
