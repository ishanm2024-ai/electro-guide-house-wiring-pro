package com.example

import com.example.data.local.CircuitEntity
import com.example.data.local.CircuitType
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ElectricalSymbolType
import com.example.data.local.ProjectEntity
import com.example.data.local.WireRouteEntity
import com.example.domain.ConductorMaterial
import com.example.domain.ElectricalCalculatorEngine
import com.example.domain.InstallMethod
import com.example.domain.InsulationType
import com.example.domain.McbCurve
import com.example.domain.RoutePoint
import com.example.domain.WiringEstimator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElectricalCalculatorEngineTest {

    @Test
    fun `single phase current calculation matches P divided by V times PF`() {
        val current = ElectricalCalculatorEngine.calculateCurrent(
            watts = 2300.0,
            voltage = 230.0,
            powerFactor = 1.0,
            isThreePhase = false,
        )
        assertEquals(10.0, current, 0.01)
    }

    @Test
    fun `three phase current calculation matches P divided by sqrt3 V PF`() {
        val current = ElectricalCalculatorEngine.calculateCurrent(
            watts = 10000.0,
            voltage = 400.0,
            powerFactor = 0.85,
            isThreePhase = true,
        )
        assertEquals(16.98, current, 0.05)
    }

    @Test
    fun `voltage drop flags non-compliant lighting run exceeding 3 percent`() {
        val res = ElectricalCalculatorEngine.calculateVoltageDrop(
            currentA = 10.0,
            runLengthMeters = 35.0,
            cableSizeMm2 = 1.5,
            voltage = 230.0,
            isThreePhase = false,
            material = ConductorMaterial.COPPER,
            isLightingCircuit = true,
        )
        // 29 mV/A/m * 10A * 35m / 1000 = 10.15V = 4.41% > 3%
        assertEquals(10.15, res.dropVolts, 0.05)
        assertFalse(res.isCompliant)
        assertTrue(res.warnings.any { it.contains("Sri Lankan Standards") })
    }

    @Test
    fun `cable selection applies ambient and grouping derating and emits SL warning`() {
        val res = ElectricalCalculatorEngine.selectCableSize(
            loadWatts = 3000.0,
            voltage = 230.0,
            powerFactor = 0.9,
            runLengthMeters = 20.0,
            isThreePhase = false,
            material = ConductorMaterial.COPPER,
            insulation = InsulationType.PVC_70,
            installMethod = InstallMethod.CONDUIT_WALL,
            ambientTempC = 40.0,
            groupedCircuits = 3,
            isLightingCircuit = false,
        )
        assertNotNull(res.recommendedSizeMm2)
        assertTrue(res.ambientFactorCa < 1.0)
        assertTrue(res.groupingFactorCg < 1.0)
        assertTrue(res.requiresVerification)
        assertTrue(res.warnings.any { it.contains("Sri Lankan Standards") })
    }

    @Test
    fun `mcb coordination fails if In exceeds cable Iz`() {
        val res = ElectricalCalculatorEngine.selectMcb(
            designCurrentIb = 18.0,
            cableDeratedAmpacityIz = 15.0,
            isInductiveLoad = false,
            prospectiveFaultKa = 6.0,
        )
        assertEquals(20, res.recommendedInAmps)
        assertFalse(res.passesCoordination)
    }

    @Test
    fun `rccb selection mandates 30mA for sockets and wet areas`() {
        val res = ElectricalCalculatorEngine.selectRccb(
            mainBreakerAmps = 40,
            includesSocketsOrWetArea = true,
            isThreePhase = false,
            needsSingleCircuitIsolation = false,
        )
        assertEquals(30, res.sensitivityMa)
        assertEquals(40, res.recommendedRatingAmps)
    }

    @Test
    fun `earthing check computes Zs and CPC sizing`() {
        val res = ElectricalCalculatorEngine.calculateEarthing(
            lineConductorMm2 = 2.5,
            externalZeOhm = 0.5,
            routeLengthMeters = 20.0,
            mcbRatingAmps = 20,
            curve = McbCurve.TYPE_B,
            rcdSensitivityMa = 30,
        )
        assertEquals(2.5, res.recommendedCpcMm2, 0.01)
        assertTrue(res.calculatedZsOhm > 0.5)
        assertTrue(res.passesRcdTouchVoltage)
    }

    @Test
    fun `wiring estimator adds vertical drops switch drops and wastage beyond straight line`() {
        val project = ProjectEntity(id = "p1", name = "Test", wallHeightFt = 10.0)
        val circuit = CircuitEntity(
            id = "c1", projectId = "p1", name = "L1", circuitType = CircuitType.LIGHTING.name,
            dropAllowanceFt = 6.0, switchDropFt = 5.0, wastagePct = 10.0,
        )
        val pts = listOf(
            ElectricalPointEntity(id = "pt1", projectId = "p1", symbolType = ElectricalSymbolType.ONE_WAY_SWITCH.name, xFt = 10.0, yFt = 10.0, heightFt = 4.0, circuitId = "c1"),
        )
        val routes = listOf(
            WireRouteEntity(id = "r1", projectId = "p1", circuitId = "c1", pointsJson = WiringEstimator.encodeWaypoints(listOf(RoutePoint(0.0, 0.0), RoutePoint(10.0, 10.0)))),
        )
        val est = WiringEstimator.estimateCircuits(project, listOf(circuit), pts, routes).first()
        val straightLineMeters = kotlin.math.hypot(10.0, 10.0) * 0.3048
        assertTrue("Routed estimate with drops & wastage must exceed straight-line distance", est.totalEstimatedMeters > straightLineMeters)
        assertTrue(est.verticalDropMeters > 0.0)
        assertTrue(est.switchDropMeters > 0.0)
        assertTrue(est.wastageMeters > 0.0)
    }

    @Test
    fun `cost estimator total includes base profit margin and manual adjustment`() {
        val total = WiringEstimator.calculateEstimateTotal(
            materialCost = 100000.0,
            labourCost = 40000.0,
            transportCost = 5000.0,
            additionalExpenses = 5000.0,
            profitMarginPct = 20.0,
            manualAdjustment = -2000.0,
        )
        // Base = 150,000; 20% profit = 30,000; -2,000 adj = 178,000
        assertEquals(178000.0, total, 0.01)
    }
}
