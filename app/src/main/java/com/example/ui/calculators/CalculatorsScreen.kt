package com.example.ui.calculators

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.domain.ConductorMaterial
import com.example.domain.ElectricalCalculatorEngine
import com.example.domain.InstallMethod
import com.example.domain.InsulationType
import com.example.domain.McbCurve
import com.example.ui.components.ElectroTopBar
import com.example.ui.components.SafetyWarningBanner
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SafetyGreen

private enum class CalcTab { LOAD, CURRENT, POWER, VOLTAGE_DROP, CABLE, MCB, RCCB, EARTHING }

@Composable
fun CalculatorsScreen(
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var activeTab by remember { mutableStateOf(CalcTab.CABLE) }
    var isThreePhase by remember { mutableStateOf(false) }

    // Shared engineering inputs
    var wattsInput by remember { mutableStateOf("3500") }
    var voltageInput by remember { mutableStateOf("230") }
    var pfInput by remember { mutableStateOf("0.9") }
    var diversityInput by remember { mutableStateOf("0.8") }
    var currentInput by remember { mutableStateOf("16") }
    var lengthMInput by remember { mutableStateOf("25") }
    var cableSizeInput by remember { mutableStateOf("2.5") }
    var ambientTempInput by remember { mutableStateOf("35") }
    var groupedInput by remember { mutableStateOf("2") }
    var isLighting by remember { mutableStateOf(false) }
    var material by remember { mutableStateOf(ConductorMaterial.COPPER) }
    var insulation by remember { mutableStateOf(InsulationType.PVC_70) }
    var installMethod by remember { mutableStateOf(InstallMethod.CONDUIT_WALL) }
    var inductiveLoad by remember { mutableStateOf(false) }
    var faultKaInput by remember { mutableStateOf("6") }
    var cableIzInput by remember { mutableStateOf("24") }
    var mainBreakerInput by remember { mutableStateOf("40") }
    var wetAreaOrSockets by remember { mutableStateOf(true) }
    var singleCircuitRcbo by remember { mutableStateOf(false) }
    var zeInput by remember { mutableStateOf("0.8") }
    var rcdMaInput by remember { mutableStateOf("30") }
    var mcbCurve by remember { mutableStateOf(McbCurve.TYPE_B) }

    val watts = wattsInput.toDoubleOrNull() ?: 0.0
    val voltage = (voltageInput.toDoubleOrNull() ?: if (isThreePhase) 400.0 else 230.0)
    val pf = pfInput.toDoubleOrNull() ?: 0.9
    val diversity = diversityInput.toDoubleOrNull() ?: 0.8
    val current = currentInput.toDoubleOrNull() ?: 0.0
    val lengthM = lengthMInput.toDoubleOrNull() ?: 0.0
    val cableSize = cableSizeInput.toDoubleOrNull() ?: 2.5
    val ambientC = ambientTempInput.toDoubleOrNull() ?: 30.0
    val grouped = groupedInput.toIntOrNull() ?: 1

    Scaffold(
        topBar = {
            ElectroTopBar(
                title = strings.wiringCalculator,
                subtitle = "IEC 60364 • BS 7671 • SLS",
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
            // Phase switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = !isThreePhase,
                    onClick = { isThreePhase = false; voltageInput = "230" },
                    label = { Text(strings.singlePhase) },
                    modifier = Modifier.weight(1f).testTag("phase_single_chip"),
                )
                FilterChip(
                    selected = isThreePhase,
                    onClick = { isThreePhase = true; voltageInput = "400" },
                    label = { Text(strings.threePhase) },
                    modifier = Modifier.weight(1f).testTag("phase_three_chip"),
                )
            }

            // Calculator tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val tabs = listOf(
                    CalcTab.LOAD to strings.calcLoad,
                    CalcTab.CURRENT to strings.calcCurrent,
                    CalcTab.POWER to strings.calcPower,
                    CalcTab.VOLTAGE_DROP to strings.calcVoltageDrop,
                    CalcTab.CABLE to strings.calcCableSize,
                    CalcTab.MCB to strings.calcMcb,
                    CalcTab.RCCB to strings.calcRccb,
                    CalcTab.EARTHING to strings.calcEarthing,
                )
                tabs.forEach { (tab, label) ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(label) },
                        modifier = Modifier.testTag("calc_tab_${tab.name.lowercase()}"),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    when (activeTab) {
                        CalcTab.LOAD -> {
                            val res = ElectricalCalculatorEngine.calculateLoad(watts, diversity, voltage, pf, isThreePhase)
                            CalcInputCard("Connected Load Inputs") {
                                NumField("Total Connected Load (W)", wattsInput) { wattsInput = it }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumField("Voltage (V)", voltageInput, Modifier.weight(1f)) { voltageInput = it }
                                    NumField("Diversity (0.1–1.0)", diversityInput, Modifier.weight(1f)) { diversityInput = it }
                                }
                                NumField("Power Factor (cos φ)", pfInput) { pfInput = it }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            ResultCard(
                                title = "Load Calculation Results",
                                rows = listOf(
                                    "Diversified Demand" to "${"%.0f".format(res.diversifiedWatts)} W",
                                    "Apparent Power" to "${"%.2f".format(res.apparentKva)} kVA",
                                    "Design Current (Ib)" to "${"%.2f".format(res.designCurrentA)} A",
                                    "Suggested Main Breaker" to "${res.recommendedMainBreakerA} A",
                                ),
                                passed = res.designCurrentA > 0,
                                warnings = res.warnings,
                            )
                        }

                        CalcTab.CURRENT -> {
                            val i = ElectricalCalculatorEngine.calculateCurrent(watts, voltage, pf, isThreePhase)
                            CalcInputCard("Current Formula (${if (isThreePhase) "P / √3·V·PF" else "P / V·PF"})") {
                                NumField("Power (W)", wattsInput) { wattsInput = it }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumField("Voltage (V)", voltageInput, Modifier.weight(1f)) { voltageInput = it }
                                    NumField("Power Factor", pfInput, Modifier.weight(1f)) { pfInput = it }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            ResultCard(
                                title = "Design Current",
                                rows = listOf(
                                    "Current (I)" to "${"%.2f".format(i)} A",
                                    "Suggested MCB" to "${ElectricalCalculatorEngine.nextStandardBreaker(i)} A",
                                ),
                                passed = i > 0,
                                warnings = listOf(ElectricalCalculatorEngine.STANDARD_SL_WARNING),
                            )
                        }

                        CalcTab.POWER -> {
                            val res = ElectricalCalculatorEngine.calculatePowerFromCurrent(voltage, current, pf, isThreePhase)
                            CalcInputCard("AC Power Triangle") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumField("Voltage (V)", voltageInput, Modifier.weight(1f)) { voltageInput = it }
                                    NumField("Current (A)", currentInput, Modifier.weight(1f)) { currentInput = it }
                                }
                                NumField("Power Factor (cos φ)", pfInput) { pfInput = it }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            ResultCard(
                                title = "Power Results",
                                rows = listOf(
                                    "Active Power (P)" to "${"%.3f".format(res.realPowerKw)} kW",
                                    "Apparent Power (S)" to "${"%.3f".format(res.apparentPowerKva)} kVA",
                                    "Reactive Power (Q)" to "${"%.3f".format(res.reactivePowerKvar)} kVAR",
                                    "Phase Angle (φ)" to "${"%.1f".format(res.phaseAngleDeg)}°",
                                ),
                                passed = res.realPowerKw > 0,
                                warnings = res.warnings,
                            )
                        }

                        CalcTab.VOLTAGE_DROP -> {
                            val res = ElectricalCalculatorEngine.calculateVoltageDrop(current, lengthM, cableSize, voltage, isThreePhase, material, isLighting)
                            CalcInputCard("Voltage Drop Inputs") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumField("Current (A)", currentInput, Modifier.weight(1f)) { currentInput = it }
                                    NumField("Run Length (m)", lengthMInput, Modifier.weight(1f)) { lengthMInput = it }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumField("Cable Size (mm²)", cableSizeInput, Modifier.weight(1f)) { cableSizeInput = it }
                                    NumField("Voltage (V)", voltageInput, Modifier.weight(1f)) { voltageInput = it }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ConductorMaterial.entries.forEach { m ->
                                        FilterChip(selected = material == m, onClick = { material = m }, label = { Text(m.name.take(2)) })
                                    }
                                    FilterChip(selected = isLighting, onClick = { isLighting = !isLighting }, label = { Text("Lighting (3%)") })
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            ResultCard(
                                title = if (res.isCompliant) "Within Drop Limit" else "Exceeds BS 7671 Limit",
                                rows = listOf(
                                    "Voltage Drop" to "${"%.2f".format(res.dropVolts)} V",
                                    "Drop Percentage" to "${"%.2f".format(res.dropPercent)} % (max ${res.maxAllowedPercent}%)",
                                    "Voltage at Load" to "${"%.1f".format(res.endVoltage)} V",
                                ),
                                passed = res.isCompliant,
                                warnings = res.warnings,
                            )
                        }

                        CalcTab.CABLE -> {
                            val res = ElectricalCalculatorEngine.selectCableSize(
                                loadWatts = watts,
                                voltage = voltage,
                                powerFactor = pf,
                                runLengthMeters = lengthM,
                                isThreePhase = isThreePhase,
                                material = material,
                                insulation = insulation,
                                installMethod = installMethod,
                                ambientTempC = ambientC,
                                groupedCircuits = grouped,
                                isLightingCircuit = isLighting,
                            )
                            CalcInputCard("Cable Size Selection Parameters") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumField("Load (W)", wattsInput, Modifier.weight(1f)) { wattsInput = it }
                                    NumField("Run Length (m)", lengthMInput, Modifier.weight(1f)) { lengthMInput = it }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumField("Ambient (°C)", ambientTempInput, Modifier.weight(1f)) { ambientTempInput = it }
                                    NumField("Grouped Ckts", groupedInput, Modifier.weight(1f)) { groupedInput = it }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ConductorMaterial.entries.forEach { m ->
                                        FilterChip(selected = material == m, onClick = { material = m }, label = { Text(m.name.take(2)) })
                                    }
                                    InsulationType.entries.forEach { ins ->
                                        FilterChip(selected = insulation == ins, onClick = { insulation = ins }, label = { Text(ins.label) })
                                    }
                                }
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    InstallMethod.entries.forEach { im ->
                                        FilterChip(selected = installMethod == im, onClick = { installMethod = im }, label = { Text(im.label.substringAfter("- ")) })
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Lighting Circuit (3% Vd limit)", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = isLighting, onCheckedChange = { isLighting = it })
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            ResultCard(
                                title = if (res.recommendedSizeMm2 != null) "Suggested: ${res.recommendedSizeMm2} mm²" else "Manual Engineer Sizing Required",
                                rows = listOf(
                                    "Design Current (Ib)" to "${"%.2f".format(res.designCurrentIb)} A",
                                    "Suggested MCB (In)" to "${res.breakerRatingIn} A",
                                    "Factors (Ca × Cg × Ci)" to "${res.ambientFactorCa} × ${res.groupingFactorCg} × ${res.installFactorCi}",
                                    "Required Table It" to "${"%.1f".format(res.deratedRequiredIz)} A",
                                    "Resulting Vd" to (res.voltageDropPercent?.let { "${"%.2f".format(it)}% (${"%.2f".format(res.voltageDropVolts)}V)" } ?: "—"),
                                ),
                                passed = res.recommendedSizeMm2 != null,
                                warnings = res.warnings,
                            )
                        }

                        CalcTab.MCB -> {
                            val res = ElectricalCalculatorEngine.selectMcb(
                                designCurrentIb = current,
                                cableDeratedAmpacityIz = cableIzInput.toDoubleOrNull() ?: 24.0,
                                isInductiveLoad = inductiveLoad,
                                prospectiveFaultKa = faultKaInput.toDoubleOrNull() ?: 6.0,
                            )
                            CalcInputCard("MCB Coordination Check (Ib ≤ In ≤ Iz)") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumField("Design Current Ib (A)", currentInput, Modifier.weight(1f)) { currentInput = it }
                                    NumField("Cable Ampacity Iz (A)", cableIzInput, Modifier.weight(1f)) { cableIzInput = it }
                                }
                                NumField("Prospective Fault (kA)", faultKaInput) { faultKaInput = it }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Inductive Load (AC / Motor / Pump)", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = inductiveLoad, onCheckedChange = { inductiveLoad = it })
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            ResultCard(
                                title = "MCB Recommendation",
                                rows = listOf(
                                    "Rated Current (In)" to "${res.recommendedInAmps} A",
                                    "Trip Curve" to res.curve.label,
                                    "Breaking Capacity" to "${res.breakingCapacityKa} kA",
                                    "Ib ≤ In ≤ Iz" to if (res.passesCoordination) "PASS" else "FAIL — Review",
                                ),
                                passed = res.passesCoordination,
                                warnings = res.warnings,
                            )
                        }

                        CalcTab.RCCB -> {
                            val res = ElectricalCalculatorEngine.selectRccb(
                                mainBreakerAmps = mainBreakerInput.toIntOrNull() ?: 40,
                                includesSocketsOrWetArea = wetAreaOrSockets,
                                isThreePhase = isThreePhase,
                                needsSingleCircuitIsolation = singleCircuitRcbo,
                            )
                            CalcInputCard("RCCB / RCBO Selection") {
                                NumField("Upstream Main Breaker (A)", mainBreakerInput) { mainBreakerInput = it }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Sockets / Bathroom / Outdoor", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = wetAreaOrSockets, onCheckedChange = { wetAreaOrSockets = it })
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Prefer per-circuit RCBO", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = singleCircuitRcbo, onCheckedChange = { singleCircuitRcbo = it })
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            ResultCard(
                                title = "Residual Current Device",
                                rows = listOf(
                                    "Rated Current" to "${res.recommendedRatingAmps} A",
                                    "Sensitivity (IΔn)" to "${res.sensitivityMa} mA",
                                    "Type" to res.type,
                                    "Summary" to res.deviceRecommendation,
                                ),
                                passed = true,
                                warnings = res.warnings,
                            )
                        }

                        CalcTab.EARTHING -> {
                            val res = ElectricalCalculatorEngine.calculateEarthing(
                                lineConductorMm2 = cableSize,
                                externalZeOhm = zeInput.toDoubleOrNull() ?: 0.8,
                                routeLengthMeters = lengthM,
                                mcbRatingAmps = mainBreakerInput.toIntOrNull() ?: 20,
                                curve = mcbCurve,
                                rcdSensitivityMa = rcdMaInput.toIntOrNull() ?: 30,
                                supplyVoltage = voltage,
                            )
                            CalcInputCard("Earthing & Loop Impedance (Zs = Ze + R1+R2)") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumField("Line Cable (mm²)", cableSizeInput, Modifier.weight(1f)) { cableSizeInput = it }
                                    NumField("External Ze (Ω)", zeInput, Modifier.weight(1f)) { zeInput = it }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumField("Route Length (m)", lengthMInput, Modifier.weight(1f)) { lengthMInput = it }
                                    NumField("MCB Rating (A)", mainBreakerInput, Modifier.weight(1f)) { mainBreakerInput = it }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    McbCurve.entries.forEach { cv ->
                                        FilterChip(selected = mcbCurve == cv, onClick = { mcbCurve = cv }, label = { Text(cv.name.replace("_", " ")) })
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            ResultCard(
                                title = "Earthing Check",
                                rows = listOf(
                                    "Min CPC Earth Wire" to "${res.recommendedCpcMm2} mm²",
                                    "Calculated Zs" to "${"%.2f".format(res.calculatedZsOhm)} Ω",
                                    "Max Zs (MCB)" to "${"%.2f".format(res.maxZsForMcbOhm)} Ω (${if (res.passesMcbLoop) "OK" else "HIGH"})",
                                    "Max Zs (RCD 50V)" to "${"%.0f".format(res.maxZsForRcdOhm)} Ω",
                                ),
                                passed = res.passesMcbLoop && res.passesRcdTouchVoltage,
                                warnings = res.warnings,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcInputCard(title: String, content: @Composable () -> Unit) {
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

@Composable
private fun NumField(label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth(), onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun ResultCard(
    title: String,
    rows: List<Pair<String, String>>,
    passed: Boolean,
    warnings: List<String>,
) {
    val accent = if (passed) SafetyGreen else DangerRed
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
            rows.forEach { (k, v) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(v, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = Color.Unspecified)
                }
            }
            if (warnings.isNotEmpty()) {
                SafetyWarningBanner(
                    title = "Verification & Safety Warnings",
                    body = warnings.joinToString("\n• ", prefix = "• "),
                )
            }
        }
    }
}
