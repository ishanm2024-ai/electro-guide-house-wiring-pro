package com.example.ui.customers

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payment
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
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerStatus
import com.example.data.local.QuotationEntity
import com.example.ui.components.ElectroTopBar
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SafetyGreen
import java.util.UUID

@Composable
fun CustomersScreen(
    customers: List<CustomerEntity>,
    quotations: List<QuotationEntity>,
    onSaveCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onRecordPayment: (QuotationEntity, Double) -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var showAdd by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<QuotationEntity?>(null) }

    Scaffold(
        topBar = {
            ElectroTopBar(
                title = strings.customers,
                subtitle = "${customers.size} clients",
                onBack = onBack,
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("customers_add_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add customer")
            }
        },
    ) { padding ->
        if (customers.isEmpty()) {
            Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                EmptyStatePanel(
                    icon = Icons.Default.Groups,
                    title = "No Customers Yet",
                    body = "Track client contacts, project statuses, quotations, invoices, payments, and outstanding balances.",
                    action = { Button(onClick = { showAdd = true }) { Text("Add Customer") } },
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(customers, key = { it.id }) { cust ->
                    val linked = quotations.filter { it.customerId == cust.id }
                    val invoices = linked.filter { it.docType == "INVOICE" }
                    val quotes = linked.filter { it.docType == "QUOTATION" }
                    val totalInvoiced = invoices.sumOf { it.totalAmount }
                    val totalPaid = invoices.sumOf { it.amountPaid }
                    val balance = (totalInvoiced - totalPaid).coerceAtLeast(0.0)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cust.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        listOfNotNull(cust.phone.ifBlank { null }, cust.address.ifBlank { null }).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(cust.status, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onDeleteCustomer(cust) }) {
                                    Icon(Icons.Default.Delete, "Delete customer", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (cust.projectDetails.isNotBlank()) {
                                Text(cust.projectDetails, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Quotes: ${quotes.size}  •  Invoices: ${invoices.size}", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    "Balance: ${MeasurementUtils.formatCurrency(balance)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (balance > 0.01) CautionAmber else SafetyGreen,
                                )
                            }
                            if (invoices.isNotEmpty()) {
                                val unpaid = invoices.firstOrNull { it.totalAmount > it.amountPaid + 0.01 }
                                if (unpaid != null) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    OutlinedButton(onClick = { paymentTarget = unpaid }) {
                                        Icon(Icons.Default.Payment, null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Record Payment (${unpaid.refNumber})")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddCustomerDialog(
            onDismiss = { showAdd = false },
            onSave = { onSaveCustomer(it); showAdd = false },
        )
    }

    paymentTarget?.let { inv ->
        RecordPaymentDialog(
            invoice = inv,
            onDismiss = { paymentTarget = null },
            onConfirm = { amount ->
                onRecordPayment(inv, amount)
                paymentTarget = null
            },
        )
    }
}

@Composable
private fun AddCustomerDialog(onDismiss: () -> Unit, onSave: (CustomerEntity) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(CustomerStatus.LEAD) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Customer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Customer Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Project Details") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CustomerStatus.entries.take(3).forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.labelEn) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    onSave(CustomerEntity(id = UUID.randomUUID().toString(), name = name.trim(), phone = phone.trim(), address = address.trim(), projectDetails = details.trim(), status = status.name))
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun RecordPaymentDialog(invoice: QuotationEntity, onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    val remaining = (invoice.totalAmount - invoice.amountPaid).coerceAtLeast(0.0)
    var amountStr by remember { mutableStateOf("%.2f".format(remaining)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment (${invoice.refNumber})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Outstanding balance: ${MeasurementUtils.formatCurrency(remaining)}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Payment Amount (LKR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountStr.toDoubleOrNull() ?: 0.0
                if (amt > 0.0) onConfirm(amt)
            }) { Text("Record") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
