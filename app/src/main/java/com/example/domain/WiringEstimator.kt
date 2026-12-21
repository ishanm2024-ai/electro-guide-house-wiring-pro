package com.example.domain

import com.example.core.MeasurementUtils
import com.example.data.local.CircuitEntity
import com.example.data.local.CircuitType
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ElectricalSymbolType
import com.example.data.local.MaterialEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.WireRouteEntity
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.ceil

data class RoutePoint(val x: Double, val y: Double)

data class CircuitCableEstimate(
    val circuit: CircuitEntity,
    val horizontalMeters: Double,
    val verticalDropMeters: Double,
    val switchDropMeters: Double,
    val subtotalMeters: Double,
    val wastageMeters: Double,
    val totalEstimatedMeters: Double,
    val routeCount: Int,
    val connectedPointCount: Int,
)

data class TakeoffLineItem(
    val materialId: String?,
    val name: String,
    val category: String,
    val unit: String,
    val quantity: Double,
    val unitPrice: Double,
) {
    val lineTotal: Double get() = quantity * unitPrice
}

/**
 * Estimates realistic installation cable lengths — NEVER assumes straight-line Euclidean distance.
 * Uses orthogonal/routed waypoints + configurable vertical drops + switch drops + wastage %.
 */
object WiringEstimator {

    private val waypointRegex = Regex("""\{\s*"x"\s*:\s*(-?\d+(?:\.\d+)?)\s*,\s*"y"\s*:\s*(-?\d+(?:\.\d+)?)\s*\}""")

    fun parseWaypoints(pointsJson: String): List<RoutePoint> {
        return try {
            waypointRegex.findAll(pointsJson).mapNotNull { match ->
                val x = match.groupValues[1].toDoubleOrNull()
                val y = match.groupValues[2].toDoubleOrNull()
                if (x != null && y != null) RoutePoint(x, y) else null
            }.toList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeWaypoints(points: List<RoutePoint>): String {
        return points.joinToString(prefix = "[", postfix = "]", separator = ",") { pt ->
            """{"x":${pt.x},"y":${pt.y}}"""
        }
    }

    /** Computes routed Manhattan (conduit-style right-angle) distance in feet. */
    fun routedDistanceFt(waypoints: List<RoutePoint>, orthogonal: Boolean = true): Double {
        if (waypoints.size < 2) return 0.0
        var total = 0.0
        for (i in 0 until waypoints.size - 1) {
            val a = waypoints[i]
            val b = waypoints[i + 1]
            total += if (orthogonal) {
                abs(b.x - a.x) + abs(b.y - a.y)
            } else {
                kotlin.math.hypot(b.x - a.x, b.y - a.y)
            }
        }
        return total
    }

    fun estimateCircuits(
        project: ProjectEntity,
        circuits: List<CircuitEntity>,
        points: List<ElectricalPointEntity>,
        routes: List<WireRouteEntity>,
    ): List<CircuitCableEstimate> {
        val wallH = project.wallHeightFt.coerceAtLeast(8.0)
        return circuits.map { circuit ->
            val cRoutes = routes.filter { it.circuitId == circuit.id }
            val cPoints = points.filter { it.circuitId == circuit.id }

            // Horizontal routed run from drawn wire routes, or orthogonal chain from DB to points if routes not drawn yet
            val horizFt = if (cRoutes.isNotEmpty()) {
                cRoutes.sumOf { routedDistanceFt(parseWaypoints(it.pointsJson), orthogonal = true) }
            } else if (cPoints.isNotEmpty()) {
                val dbPoint = points.firstOrNull { it.symbolType == ElectricalSymbolType.DISTRIBUTION_BOARD.name }
                val origin = dbPoint?.let { RoutePoint(it.xFt, it.yFt) } ?: RoutePoint(0.0, 0.0)
                val chain = listOf(origin) + cPoints.map { RoutePoint(it.xFt, it.yFt) }
                routedDistanceFt(chain, orthogonal = true)
            } else {
                0.0
            }

            // Vertical drops: ceiling height minus mounting height for each point, plus configurable drop allowance per route
            val pointDropsFt = cPoints.sumOf { pt ->
                val drop = (wallH - pt.heightFt).coerceAtLeast(1.5)
                drop * pt.quantity.coerceAtLeast(1)
            }
            val routeDropsFt = cRoutes.sumOf { it.verticalDropCount * circuit.dropAllowanceFt }
            val verticalFt = if (pointDropsFt > 0.0) pointDropsFt else routeDropsFt

            // Switch drops / loops
            val switchPoints = cPoints.count {
                it.symbolType == ElectricalSymbolType.ONE_WAY_SWITCH.name ||
                    it.symbolType == ElectricalSymbolType.TWO_WAY_SWITCH.name
            }
            val routeSwitches = cRoutes.sumOf { it.switchConnectionCount }
            val switchDropFt = (switchPoints + routeSwitches) * circuit.switchDropFt

            val subtotalFt = horizFt + verticalFt + switchDropFt
            val wastageFt = subtotalFt * (circuit.wastagePct.coerceIn(0.0, 50.0) / 100.0)
            val totalFt = subtotalFt + wastageFt

            CircuitCableEstimate(
                circuit = circuit,
                horizontalMeters = MeasurementUtils.feetToMeters(horizFt),
                verticalDropMeters = MeasurementUtils.feetToMeters(verticalFt),
                switchDropMeters = MeasurementUtils.feetToMeters(switchDropFt),
                subtotalMeters = MeasurementUtils.feetToMeters(subtotalFt),
                wastageMeters = MeasurementUtils.feetToMeters(wastageFt),
                totalEstimatedMeters = MeasurementUtils.feetToMeters(totalFt),
                routeCount = cRoutes.size,
                connectedPointCount = cPoints.sumOf { it.quantity.coerceAtLeast(1) },
            )
        }
    }

    /** Computes realistic Bill of Quantities takeoff from a saved project + catalog prices. */
    fun buildTakeoffFromProject(
        project: ProjectEntity,
        circuits: List<CircuitEntity>,
        points: List<ElectricalPointEntity>,
        routes: List<WireRouteEntity>,
        catalog: List<MaterialEntity>,
    ): List<TakeoffLineItem> {
        fun priceFor(id: String): Double = catalog.firstOrNull { it.id == id }?.unitPrice ?: 0.0
        val estimates = estimateCircuits(project, circuits, points, routes)

        val wireMetersBySize = mutableMapOf<Double, Double>()
        var totalConduitMeters = 0.0
        estimates.forEach { est ->
            val size = est.circuit.cableSizeMm2
            // Live + Neutral = 2× core length (for conduit run itself = 1×)
            wireMetersBySize[size] = (wireMetersBySize[size] ?: 0.0) + (est.totalEstimatedMeters * 2.0)
            totalConduitMeters += est.totalEstimatedMeters * 0.72
        }

        val items = mutableListOf<TakeoffLineItem>()

        wireMetersBySize.toSortedMap().forEach { (size, meters) ->
            val coils = ceil(meters / 100.0).coerceAtLeast(1.0)
            val matId = when {
                size <= 1.0 -> "mat_w_10"
                size <= 1.5 -> "mat_w_15"
                size <= 2.5 -> "mat_w_25"
                size <= 4.0 -> "mat_w_40"
                else -> "mat_w_60"
            }
            items += TakeoffLineItem(matId, "${size}mm² PVC Wire (${"%.1f".format(meters)} m)", "Cables & Wires", "Coil (100m)", coils, priceFor(matId))
        }

        val totalEarthMeters = estimates.sumOf { it.totalEstimatedMeters }
        if (totalEarthMeters > 0) {
            val earthCoils = ceil(totalEarthMeters / 100.0).coerceAtLeast(1.0)
            items += TakeoffLineItem("mat_w_earth", "Earth Wire Green/Yellow (${"%.1f".format(totalEarthMeters)} m)", "Cables & Wires", "Coil (100m)", earthCoils, priceFor("mat_w_earth"))
        }

        if (totalConduitMeters > 0) {
            val lengths = ceil(totalConduitMeters / 3.0)
            items += TakeoffLineItem("mat_conduit", "PVC Conduit (20mm/25mm)", "Conduits", "Length (3m)", lengths, priceFor("mat_conduit"))
            items += TakeoffLineItem("mat_bend", "Conduit Bends & Couplers", "Conduits", "Pcs", ceil(lengths * 1.4), priceFor("mat_bend"))
        }

        val switchCount = points.filter {
            it.symbolType == ElectricalSymbolType.ONE_WAY_SWITCH.name ||
                it.symbolType == ElectricalSymbolType.TWO_WAY_SWITCH.name
        }.sumOf { it.quantity }
        val socketCount = points.filter {
            it.symbolType == ElectricalSymbolType.SOCKET_13A.name ||
                it.symbolType == ElectricalSymbolType.SOCKET_15A.name
        }.sumOf { it.quantity }
        val fanCount = points.filter {
            it.symbolType == ElectricalSymbolType.CEILING_FAN.name
        }.sumOf { it.quantity }
        val dbCount = points.count { it.symbolType == ElectricalSymbolType.DISTRIBUTION_BOARD.name }
        val earthCount = points.count { it.symbolType == ElectricalSymbolType.EARTH_POINT.name }
        val boxCount = switchCount + socketCount

        if (boxCount > 0) {
            items += TakeoffLineItem("mat_sbox", "Switch / Socket Boxes (Sunk)", "Boxes & Fittings", "Pcs", boxCount.toDouble(), priceFor("mat_sbox"))
        }
        val jboxCount = ceil(points.size * 0.4).toDouble()
        if (jboxCount > 0) {
            items += TakeoffLineItem("mat_jbox", "Junction Boxes", "Boxes & Fittings", "Pcs", jboxCount, priceFor("mat_jbox"))
        }
        if (switchCount > 0) items += TakeoffLineItem("mat_switch", "Switches (1W / 2W)", "Accessories", "Pcs", switchCount.toDouble(), priceFor("mat_switch"))
        if (socketCount > 0) items += TakeoffLineItem("mat_socket", "13A / 15A Socket Outlets", "Accessories", "Pcs", socketCount.toDouble(), priceFor("mat_socket"))
        if (fanCount > 0) items += TakeoffLineItem("mat_fanreg", "Fan Regulators", "Accessories", "Pcs", fanCount.toDouble(), priceFor("mat_fanreg"))
        if (circuits.isNotEmpty()) items += TakeoffLineItem("mat_mcb", "MCB Breakers", "Protection", "Pcs", circuits.size.toDouble(), priceFor("mat_mcb"))
        if (dbCount > 0 || circuits.isNotEmpty()) {
            val dbQty = dbCount.coerceAtLeast(1).toDouble()
            items += TakeoffLineItem("mat_db", "Distribution Board (DB)", "Protection", "Pcs", dbQty, priceFor("mat_db"))
            items += TakeoffLineItem("mat_mainsw", "Main Switch / Isolator", "Protection", "Pcs", dbQty, priceFor("mat_mainsw"))
            items += TakeoffLineItem("mat_rccb", "RCCB (30mA)", "Protection", "Pcs", dbQty, priceFor("mat_rccb"))
        }
        if (earthCount > 0) {
            items += TakeoffLineItem("mat_erod", "Copper Earth Rod", "Earthing", "Pcs", earthCount.toDouble(), priceFor("mat_erod"))
            items += TakeoffLineItem("mat_eacc", "Earthing Accessories", "Earthing", "Set", earthCount.toDouble(), priceFor("mat_eacc"))
        }
        return items
    }

    fun calculateEstimateTotal(
        materialCost: Double,
        labourCost: Double,
        transportCost: Double,
        additionalExpenses: Double,
        profitMarginPct: Double,
        manualAdjustment: Double,
    ): Double {
        val base = materialCost + labourCost + transportCost + additionalExpenses
        val profit = base * (profitMarginPct / 100.0)
        return (base + profit + manualAdjustment).coerceAtLeast(0.0)
    }

    fun encodeTakeoffItems(items: List<TakeoffLineItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("materialId", item.materialId ?: "")
                put("name", item.name)
                put("category", item.category)
                put("unit", item.unit)
                put("quantity", item.quantity)
                put("unitPrice", item.unitPrice)
            })
        }
        return arr.toString()
    }

    fun decodeTakeoffItems(json: String): List<TakeoffLineItem> {
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        TakeoffLineItem(
                            materialId = o.optString("materialId").ifBlank { null },
                            name = o.optString("name"),
                            category = o.optString("category"),
                            unit = o.optString("unit"),
                            quantity = o.optDouble("quantity", 0.0),
                            unitPrice = o.optDouble("unitPrice", 0.0),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun circuitColorFor(type: CircuitType): Long = type.colorHex
}
