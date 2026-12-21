package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.LocalAppStrings
import com.example.core.ThemeMode
import com.example.core.UnitSystem
import com.example.data.local.UserSettings
import com.example.ui.components.ElectroTopBar

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onUnitChange: (UnitSystem) -> Unit,
    onSaveAllowances: (Double, Double, Double) -> Unit,
    onSaveBranding: (String, String, String) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenAdmin: () -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var dropFt by remember(settings.defaultDropAllowanceFt) { mutableStateOf(settings.defaultDropAllowanceFt.toString()) }
    var switchDropFt by remember(settings.defaultSwitchDropFt) { mutableStateOf(settings.defaultSwitchDropFt.toString()) }
    var wastagePct by remember(settings.defaultWastagePct) { mutableStateOf(settings.defaultWastagePct.toString()) }
    var company by remember(settings.companyName) { mutableStateOf(settings.companyName) }
    var electrician by remember(settings.electricianName) { mutableStateOf(settings.electricianName) }
    var phone by remember(settings.electricianPhone) { mutableStateOf(settings.electricianPhone) }

    Scaffold(
        topBar = { ElectroTopBar(strings.settings, onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SettingCard("Language / භාෂාව") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onLanguageChange(lang) },
                                label = { Text(lang.label) },
                                modifier = Modifier.testTag("lang_chip_${lang.code}"),
                            )
                        }
                    }
                }
            }
            item {
                SettingCard("Theme / තේමාව") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(if (settings.language == AppLanguage.SI) mode.labelSi else mode.labelEn) },
                            )
                        }
                    }
                }
            }
            item {
                SettingCard("Measurement Units / මිනුම් ඒකක") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UnitSystem.entries.forEach { unit ->
                            FilterChip(
                                selected = settings.unitSystem == unit,
                                onClick = { onUnitChange(unit) },
                                label = { Text(if (settings.language == AppLanguage.SI) unit.labelSi else unit.labelEn) },
                            )
                        }
                    }
                }
            }
            item {
                SettingCard("Default Wiring Allowances") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = dropFt, onValueChange = { dropFt = it }, label = { Text("Drop (ft)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = switchDropFt, onValueChange = { switchDropFt = it }, label = { Text("Sw Drop (ft)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = wastagePct, onValueChange = { wastagePct = it }, label = { Text("Waste %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    Button(onClick = {
                        onSaveAllowances(dropFt.toDoubleOrNull() ?: 8.0, switchDropFt.toDoubleOrNull() ?: 5.0, wastagePct.toDoubleOrNull() ?: 10.0)
                    }) { Text("Save Allowances") }
                }
            }
            item {
                SettingCard("PDF Report Branding") {
                    OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company / Brand Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = electrician, onValueChange = { electrician = it }, label = { Text("Electrician Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { onSaveBranding(company, electrician, phone) }) { Text("Save Branding") }
                }
            }
            item {
                SettingCard("Account & Cloud Administration") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenAccount, modifier = Modifier.weight(1f)) { Text(strings.accountAndSync) }
                        OutlinedButton(onClick = onOpenAdmin, modifier = Modifier.weight(1f)) { Text(strings.adminPanel) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingCard(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}
