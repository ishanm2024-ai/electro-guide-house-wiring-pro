package com.example.domain

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

enum class ConductorMaterial(val label: String, val resistivityFactor: Double) {
    COPPER("Copper (Cu)", 1.0),
    ALUMINIUM("Aluminium (Al)", 1.62),
}

enum class InsulationType(val label: String, val maxTempC: Int) {
    PVC_70("PVC 70°C", 70),
    XLPE_90("XLPE 90°C", 90),
}

enum class InstallMethod(val label: String, val ratingFactor: Double) {
    CLIPPED_DIRECT("Method C - Clipped Direct", 1.00),
    CONDUIT_WALL("Method B - Conduit in Wall", 0.82),
    TRUNKING("Method B - Surface Trunking", 0.85),
    THERMAL_INSULATION("Method A - In Thermal Insulation", 0.65),
    BURIED_DUCT("Method D - Buried in Duct", 0.90),
}

enum class McbCurve(val label: String, val zsMultiplier: Double, val useCase: String) {
    TYPE_B("Type B (3–5×In)", 4.6, "Resistive / General domestic lighting & sockets"),
    TYPE_C("Type C (5–10×In)", 2.3, "Inductive / AC compressors, motors, pumps"),
    TYPE_D("Type D (10–20×In)", 1.15, "High inrush transformers & heavy motors"),
}

data class CableSpec(
    val sizeMm2: Double,
    val baseAmpacityCuPvc: Double,     // Method C clipped direct 30°C reference (A)
    val baseAmpacityCuXlpe: Double,    // Method C XLPE 90°C reference (A)
    val mvPerAMSingleCu: Double,       // mV/A/m 1-phase copper
    val mvPerAMThreeCu: Double,        // mV/A/m 3-phase copper
    val r1PlusR2OhmPerKm: Double,      // Approximate copper L+CPC (same size) mΩ/m = Ω/km
)

data class LoadCalcResult(
    val connectedWatts: Double,
    val diversifiedWatts: Double,
    val apparentKva: Double,
    val designCurrentA: Double,
    val recommendedMainBreakerA: Int,
    val warnings: List<String>,
)

data class PowerCalcResult(
    val realPowerKw: Double,
    val apparentPowerKva: Double,
    val reactivePowerKvar: Double,
    val phaseAngleDeg: Double,
    val currentA: Double,
    val warnings: List<String>,
)

data class VoltageDropResult(
    val dropVolts: Double,
    val dropPercent: Double,
    val endVoltage: Double,
    val maxAllowedPercent: Double,
    val isCompliant: Boolean,
    val warnings: List<String>,
)

data class CableSelectionResult(
    val designCurrentIb: Double,
    val breakerRatingIn: Int,
    val deratedRequiredIz: Double,
    val ambientFactorCa: Double,
    val groupingFactorCg: Double,
    val installFactorCi: Double,
    val recommendedSizeMm2: Double?,
    val cableAmpacityIz: Double?,
    val voltageDropVolts: Double?,
    val voltageDropPercent: Double?,
    val requiresVerification: Boolean,
    val warnings: List<String>,
)

data class McbSelectionResult(
    val recommendedInAmps: Int,
    val curve: McbCurve,
    val breakingCapacityKa: Int,
    val passesCoordination: Boolean,
    val warnings: List<String>,
)

data class RccbSelectionResult(
    val recommendedRatingAmps: Int,
    val sensitivityMa: Int,
    val type: String,
    val deviceRecommendation: String,
    val warnings: List<String>,
)

data class EarthingResult(
    val recommendedCpcMm2: Double,
    val calculatedZsOhm: Double,
    val maxZsForMcbOhm: Double,
    val maxZsForRcdOhm: Double,
    val passesMcbLoop: Boolean,
    val passesRcdTouchVoltage: Boolean,
    val warnings: List<String>,
)

/**
 * Verified IEC 60364 / BS 7671 / Sri Lankan Standards (SLS) reference formulas.
 * Always emits safety & standards verification warnings — never silently auto-approves designs.
 */
object ElectricalCalculatorEngine {

    private val standardMcbRatings = listOf(6, 10, 16, 20, 25, 32, 40, 50, 63, 80, 100, 125)

    // Reference copper cable table (BS 7671 / IEC 60364-5-52 conservative values)
    val cableTable: List<CableSpec> = listOf(
        CableSpec(1.0, 15.0, 19.0, 44.0, 38.0, 36.2),
        CableSpec(1.5, 19.5, 24.0, 29.0, 25.0, 24.2),
        CableSpec(2.5, 27.0, 33.0, 18.0, 15.0, 14.8),
        CableSpec(4.0, 36.0, 45.0, 11.0, 9.5, 9.22),
        CableSpec(6.0, 46.0, 58.0, 7.3, 6.4, 6.16),
        CableSpec(10.0, 63.0, 80.0, 4.4, 3.8, 3.66),
        CableSpec(16.0, 85.0, 107.0, 2.8, 2.4, 2.30),
        CableSpec(25.0, 112.0, 138.0, 1.75, 1.50, 1.45),
        CableSpec(35.0, 138.0, 171.0, 1.25, 1.10, 1.04),
    )

    const val STANDARD_SL_WARNING =
        "Must be verified by a licensed electrician against current Sri Lankan Standards (SLS) and BS 7671 before installation."

    fun ambientFactor(ambientTempC: Double, insulation: InsulationType): Double {
        return when (insulation) {
            InsulationType.PVC_70 -> when {
                ambientTempC <= 25 -> 1.03
                ambientTempC <= 30 -> 1.00
                ambientTempC <= 35 -> 0.94
                ambientTempC <= 40 -> 0.87
                ambientTempC <= 45 -> 0.79
                ambientTempC <= 50 -> 0.71
                else -> 0.61
            }
            InsulationType.XLPE_90 -> when {
                ambientTempC <= 30 -> 1.00
                ambientTempC <= 35 -> 0.96
                ambientTempC <= 40 -> 0.91
                ambientTempC <= 45 -> 0.87
                ambientTempC <= 50 -> 0.82
                else -> 0.76
            }
        }
    }

    fun groupingFactor(circuitsGrouped: Int): Double = when {
        circuitsGrouped <= 1 -> 1.00
        circuitsGrouped == 2 -> 0.80
        circuitsGrouped == 3 -> 0.70
        circuitsGrouped == 4 -> 0.65
        circuitsGrouped == 5 -> 0.60
        circuitsGrouped in 6..7 -> 0.57
        circuitsGrouped in 8..9 -> 0.52
        else -> 0.45
    }

    fun nextStandardBreaker(minCurrentA: Double): Int {
        return standardMcbRatings.firstOrNull { it >= minCurrentA } ?: standardMcbRatings.last()
    }

    fun calculateCurrent(
        watts: Double,
        voltage: Double,
        powerFactor: Double,
        isThreePhase: Boolean,
    ): Double {
        if (watts <= 0.0 || voltage <= 0.0 || powerFactor <= 0.0) return 0.0
        val pf = powerFactor.coerceIn(0.1, 1.0)
        return if (isThreePhase) {
            watts / (sqrt(3.0) * voltage * pf)
        } else {
            watts / (voltage * pf)
        }
    }

    fun calculateLoad(
        connectedWatts: Double,
        diversityFactor: Double,
        voltage: Double,
        powerFactor: Double,
        isThreePhase: Boolean,
    ): LoadCalcResult {
        val warnings = mutableListOf<String>()
        if (connectedWatts <= 0.0 || voltage <= 0.0) {
            warnings += "Incomplete input: enter positive connected load and supply voltage."
        }
        val div = diversityFactor.coerceIn(0.1, 1.0)
        val pf = powerFactor.coerceIn(0.1, 1.0)
        val diversifiedW = connectedWatts * div
        val apparentKva = (diversifiedW / pf) / 1000.0
        val designI = calculateCurrent(diversifiedW, voltage, pf, isThreePhase)
        val mainBreaker = nextStandardBreaker(designI * 1.0)
        if (div < 0.6) warnings += "Low diversity factor applied (< 0.60). Confirm simultaneous peak demand."
        if (pf < 0.85) warnings += "Power factor below 0.85 increases conductor current and utility penalties."
        warnings += STANDARD_SL_WARNING
        return LoadCalcResult(
            connectedWatts = connectedWatts.coerceAtLeast(0.0),
            diversifiedWatts = diversifiedW.coerceAtLeast(0.0),
            apparentKva = apparentKva.coerceAtLeast(0.0),
            designCurrentA = designI.coerceAtLeast(0.0),
            recommendedMainBreakerA = mainBreaker,
            warnings = warnings,
        )
    }

    fun calculatePowerFromCurrent(
        voltage: Double,
        currentA: Double,
        powerFactor: Double,
        isThreePhase: Boolean,
    ): PowerCalcResult {
        val warnings = mutableListOf<String>()
        if (voltage <= 0.0 || currentA <= 0.0) {
            warnings += "Enter positive voltage and current values."
        }
        val pf = powerFactor.coerceIn(0.1, 1.0)
        val angleRad = acos(pf)
        val apparentVa = if (isThreePhase) sqrt(3.0) * voltage * currentA else voltage * currentA
        val realW = apparentVa * pf
        val reactiveVar = apparentVa * sin(angleRad)
        warnings += STANDARD_SL_WARNING
        return PowerCalcResult(
            realPowerKw = (realW / 1000.0).coerceAtLeast(0.0),
            apparentPowerKva = (apparentVa / 1000.0).coerceAtLeast(0.0),
            reactivePowerKvar = (reactiveVar / 1000.0).coerceAtLeast(0.0),
            phaseAngleDeg = angleRad * (180.0 / PI),
            currentA = currentA.coerceAtLeast(0.0),
            warnings = warnings,
        )
    }

    fun calculateVoltageDrop(
        currentA: Double,
        runLengthMeters: Double,
        cableSizeMm2: Double,
        voltage: Double,
        isThreePhase: Boolean,
        material: ConductorMaterial = ConductorMaterial.COPPER,
        isLightingCircuit: Boolean = false,
    ): VoltageDropResult {
        val warnings = mutableListOf<String>()
        val spec = cableTable.minByOrNull { kotlin.math.abs(it.sizeMm2 - cableSizeMm2) } ?: cableTable.first()
        if (currentA <= 0.0 || runLengthMeters <= 0.0 || voltage <= 0.0) {
            warnings += "Enter valid positive current, route length, and voltage."
        }
        val baseMv = if (isThreePhase) spec.mvPerAMThreeCu else spec.mvPerAMSingleCu
        val adjustedMv = baseMv * material.resistivityFactor
        val dropV = (adjustedMv * currentA * runLengthMeters) / 1000.0
        val dropPct = if (voltage > 0) (dropV / voltage) * 100.0 else 0.0
        val maxAllowed = if (isLightingCircuit) 3.0 else 5.0
        val compliant = dropPct <= maxAllowed && currentA > 0 && runLengthMeters > 0
        if (!compliant && currentA > 0 && runLengthMeters > 0) {
            warnings += "Voltage drop (${"%.2f".format(dropPct)}%) exceeds BS 7671 limit of ${"%.1f".format(maxAllowed)}%. Increase cable size."
        }
        if (material == ConductorMaterial.ALUMINIUM && cableSizeMm2 < 16.0) {
            warnings += "Aluminium conductors below 16mm² are generally NOT permitted for domestic final circuits."
        }
        warnings += STANDARD_SL_WARNING
        return VoltageDropResult(
            dropVolts = dropV.coerceAtLeast(0.0),
            dropPercent = dropPct.coerceAtLeast(0.0),
            endVoltage = (voltage - dropV).coerceAtLeast(0.0),
            maxAllowedPercent = maxAllowed,
            isCompliant = compliant,
            warnings = warnings,
        )
    }

    fun selectCableSize(
        loadWatts: Double,
        voltage: Double,
        powerFactor: Double,
        runLengthMeters: Double,
        isThreePhase: Boolean,
        material: ConductorMaterial,
        insulation: InsulationType,
        installMethod: InstallMethod,
        ambientTempC: Double,
        groupedCircuits: Int,
        isLightingCircuit: Boolean,
    ): CableSelectionResult {
        val warnings = mutableListOf<String>()
        if (loadWatts <= 0.0 || voltage <= 0.0 || runLengthMeters <= 0.0) {
            warnings += "Incomplete design inputs. Provide load, voltage, and total routed cable length."
            warnings += STANDARD_SL_WARNING
            return CableSelectionResult(0.0, 0, 0.0, 1.0, 1.0, 1.0, null, null, null, null, true, warnings)
        }

        val ib = calculateCurrent(loadWatts, voltage, powerFactor, isThreePhase)
        val breakerIn = nextStandardBreaker(ib)
        val ca = ambientFactor(ambientTempC, insulation)
        val cg = groupingFactor(groupedCircuits)
        val ci = installMethod.ratingFactor
        val requiredIz = breakerIn / (ca * cg * ci)
        val maxDropPct = if (isLightingCircuit) 3.0 else 5.0

        val minSizeForMaterial = if (material == ConductorMaterial.ALUMINIUM) 16.0 else 1.0
        val candidates = cableTable.filter { it.sizeMm2 >= minSizeForMaterial }

        var chosen: CableSpec? = null
        var chosenIz = 0.0
        var chosenDropV = 0.0
        var chosenDropPct = 0.0

        for (spec in candidates) {
            val baseAmp = if (insulation == InsulationType.XLPE_90) spec.baseAmpacityCuXlpe else spec.baseAmpacityCuPvc
            val ampFactor = if (material == ConductorMaterial.ALUMINIUM) 0.78 else 1.0
            val tableAmp = baseAmp * ampFactor
            val mv = (if (isThreePhase) spec.mvPerAMThreeCu else spec.mvPerAMSingleCu) * material.resistivityFactor
            val dropV = (mv * ib * runLengthMeters) / 1000.0
            val dropPct = (dropV / voltage) * 100.0
            if (tableAmp >= requiredIz && dropPct <= maxDropPct) {
                chosen = spec
                chosenIz = tableAmp * ca * cg * ci
                chosenDropV = dropV
                chosenDropPct = dropPct
                break
            }
        }

        if (ambientTempC > 35.0) {
            warnings += "High ambient temperature (${ambientTempC.toInt()}°C) — typical of Sri Lankan roof spaces. Derating factor Ca=$ca applied."
        }
        if (groupedCircuits > 1) {
            warnings += "Grouping factor Cg=$cg applied for $groupedCircuits circuits sharing conduit/trunking."
        }
        if (chosen == null) {
            warnings += "No standard cable in reference table (up to 35mm²) satisfies both ampacity (${"%.1f".format(requiredIz)}A) and voltage drop limit (${maxDropPct}%). Seek licensed engineer review."
        }
        warnings += "Short-circuit withstand (k²S² >= I²t) and earth fault loop impedance Zs must be verified on site."
        warnings += STANDARD_SL_WARNING

        return CableSelectionResult(
            designCurrentIb = ib,
            breakerRatingIn = breakerIn,
            deratedRequiredIz = requiredIz,
            ambientFactorCa = ca,
            groupingFactorCg = cg,
            installFactorCi = ci,
            recommendedSizeMm2 = chosen?.sizeMm2,
            cableAmpacityIz = chosen?.let { chosenIz },
            voltageDropVolts = chosen?.let { chosenDropV },
            voltageDropPercent = chosen?.let { chosenDropPct },
            requiresVerification = true,
            warnings = warnings,
        )
    }

    fun selectMcb(
        designCurrentIb: Double,
        cableDeratedAmpacityIz: Double,
        isInductiveLoad: Boolean,
        prospectiveFaultKa: Double,
    ): McbSelectionResult {
        val warnings = mutableListOf<String>()
        val curve = when {
            prospectiveFaultKa > 15.0 -> McbCurve.TYPE_D
            isInductiveLoad -> McbCurve.TYPE_C
            else -> McbCurve.TYPE_B
        }
        val recommendedIn = nextStandardBreaker(designCurrentIb)
        val passes = designCurrentIb > 0 && designCurrentIb <= recommendedIn && recommendedIn <= cableDeratedAmpacityIz
        val breakingKa = when {
            prospectiveFaultKa <= 6.0 -> 6
            prospectiveFaultKa <= 10.0 -> 10
            else -> 15
        }
        if (designCurrentIb <= 0) warnings += "Enter positive design current Ib."
        if (recommendedIn > cableDeratedAmpacityIz && cableDeratedAmpacityIz > 0) {
            warnings += "Coordination failure: MCB In (${recommendedIn}A) exceeds cable Iz (${"%.1f".format(cableDeratedAmpacityIz)}A). Upsize cable!"
        }
        if (prospectiveFaultKa > 6.0) {
            warnings += "High prospective short-circuit current — ensure ${breakingKa}kA breaking capacity MCB."
        }
        warnings += STANDARD_SL_WARNING
        return McbSelectionResult(
            recommendedInAmps = recommendedIn,
            curve = curve,
            breakingCapacityKa = breakingKa,
            passesCoordination = passes,
            warnings = warnings,
        )
    }

    fun selectRccb(
        mainBreakerAmps: Int,
        includesSocketsOrWetArea: Boolean,
        isThreePhase: Boolean,
        needsSingleCircuitIsolation: Boolean,
    ): RccbSelectionResult {
        val warnings = mutableListOf<String>()
        val poles = if (isThreePhase) "4-Pole (3P+N)" else "2-Pole (1P+N)"
        val rccbRating = listOf(25, 40, 63, 80, 100).firstOrNull { it >= mainBreakerAmps } ?: 100
        val sensitivity = if (includesSocketsOrWetArea) 30 else 100
        val type = if (includesSocketsOrWetArea) "Type A (or AC/A per load — 30mA instantaneous)" else "Type S (Time-delayed fire protection)"
        val rec = if (needsSingleCircuitIsolation) {
            "Use RCBO (${mainBreakerAmps}A / 30mA) per critical circuit to prevent nuisance whole-house tripping."
        } else {
            "$poles RCCB rated ${rccbRating}A / ${sensitivity}mA (backup with ${mainBreakerAmps}A MCB/isolator)."
        }
        warnings += "RCCB alone provides NO overload or short-circuit protection — always pair with upstream/downstream MCB."
        if (includesSocketsOrWetArea) {
            warnings += "30mA RCD protection is mandatory for 13A/15A socket outlets, bathrooms, and outdoor circuits."
        }
        warnings += STANDARD_SL_WARNING
        return RccbSelectionResult(rccbRating, sensitivity, type, rec, warnings)
    }

    fun calculateEarthing(
        lineConductorMm2: Double,
        externalZeOhm: Double,
        routeLengthMeters: Double,
        mcbRatingAmps: Int,
        curve: McbCurve,
        rcdSensitivityMa: Int,
        supplyVoltage: Double = 230.0,
    ): EarthingResult {
        val warnings = mutableListOf<String>()
        // BS 7671 Table 54.7 rule for CPC sizing (copper same material)
        val recommendedCpc = when {
            lineConductorMm2 <= 16.0 -> lineConductorMm2
            lineConductorMm2 <= 35.0 -> 16.0
            else -> max(16.0, lineConductorMm2 / 2.0)
        }
        val spec = cableTable.minByOrNull { kotlin.math.abs(it.sizeMm2 - lineConductorMm2) } ?: cableTable.first()
        val r1r2 = (spec.r1PlusR2OhmPerKm * routeLengthMeters / 1000.0) * 1.2 // 1.2 temperature correction
        val zs = externalZeOhm + r1r2
        // Simplified Zs max at 230V (0.95 Cmin factor)
        val tripCurrent = when (curve) {
            McbCurve.TYPE_B -> mcbRatingAmps * 5.0
            McbCurve.TYPE_C -> mcbRatingAmps * 10.0
            McbCurve.TYPE_D -> mcbRatingAmps * 20.0
        }
        val zsMaxMcb = if (tripCurrent > 0) (supplyVoltage * 0.95) / tripCurrent else 0.0
        val iDeltaA = rcdSensitivityMa / 1000.0
        val zsMaxRcd = if (iDeltaA > 0) 50.0 / iDeltaA else 0.0 // 50V touch voltage limit

        val passesMcb = zs > 0 && zs <= zsMaxMcb
        val passesRcd = zs > 0 && zs <= zsMaxRcd

        if (!passesMcb) {
            warnings += "Zs (${"%.2f".format(zs)} Ω) exceeds MCB instant-trip limit (${"%.2f".format(zsMaxMcb)} Ω). Verify RCD protection and bonding."
        }
        if (externalZeOhm > 1.0) {
            warnings += "High Ze (${"%.2f".format(externalZeOhm)} Ω) — TT earthing system likely requires 30mA/100mA RCD protection & improved earth electrode pit."
        }
        warnings += "Measure actual earth resistance and loop impedance with calibrated test instruments before energizing."
        warnings += STANDARD_SL_WARNING

        return EarthingResult(
            recommendedCpcMm2 = recommendedCpc,
            calculatedZsOhm = zs,
            maxZsForMcbOhm = zsMaxMcb,
            maxZsForRcdOhm = zsMaxRcd,
            passesMcbLoop = passesMcb,
            passesRcdTouchVoltage = passesRcd,
            warnings = warnings,
        )
    }
}
