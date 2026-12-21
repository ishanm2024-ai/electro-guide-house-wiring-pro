package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

enum class ProjectStatus(val labelEn: String, val labelSi: String) {
    DRAFT("Draft", "කෙටුම්පත"),
    QUOTED("Quoted", "මිල ගණන් දී ඇත"),
    ACTIVE("In Progress", "ක්‍රියාත්මකයි"),
    COMPLETED("Completed", "සම්පූර්ණයි"),
}

enum class PhaseType(val labelEn: String, val labelSi: String) {
    SINGLE_PHASE("Single Phase (230V)", "තනි කලා (230V)"),
    THREE_PHASE("Three Phase (400V)", "තෙකලා (400V)"),
}

enum class ElectricalSymbolType(
    val shortCode: String,
    val labelEn: String,
    val labelSi: String,
    val defaultHeightFt: Double,
    val defaultWatts: Double,
    val defaultCircuit: CircuitType,
) {
    LIGHT_POINT("LP", "Light Point", "විදුලි පහන් ලක්ෂ්‍යය", 9.0, 20.0, CircuitType.LIGHTING),
    LED_LIGHT("LED", "LED Light", "LED පහන", 9.0, 12.0, CircuitType.LIGHTING),
    CEILING_FAN("CF", "Ceiling Fan", "සිවිලිම් පංකාව", 9.0, 75.0, CircuitType.FAN),
    EXHAUST_FAN("EF", "Exhaust Fan", "පිටාර පංකාව", 7.5, 45.0, CircuitType.FAN),
    ONE_WAY_SWITCH("1W", "One-way Switch", "එක්-මං ස්විචය", 4.0, 0.0, CircuitType.LIGHTING),
    TWO_WAY_SWITCH("2W", "Two-way Switch", "දෙමං ස්විචය", 4.0, 0.0, CircuitType.LIGHTING),
    SOCKET_13A("13A", "13A Socket", "13A සොකට්", 1.5, 300.0, CircuitType.SOCKET),
    SOCKET_15A("15A", "15A Socket", "15A සොකට්", 1.5, 1500.0, CircuitType.DEDICATED),
    AC_POINT("AC", "AC Point", "A/C ලක්ෂ්‍යය", 7.5, 1800.0, CircuitType.AC),
    WATER_HEATER("WH", "Water Heater", "ජල තාපකය", 6.5, 3000.0, CircuitType.WATER_HEATER),
    DOOR_BELL("DBell", "Door Bell", "දොර සීනුව", 7.0, 15.0, CircuitType.LIGHTING),
    DISTRIBUTION_BOARD("DB", "Distribution Board", "බෙදාහැරීමේ පුවරුව (DB)", 5.5, 0.0, CircuitType.DEDICATED),
    MAIN_SWITCH("MS", "Main Switch", "ප්‍රධාන ස්විචය", 5.5, 0.0, CircuitType.DEDICATED),
    EARTH_POINT("E", "Earth Point", "භූගත ලක්ෂ්‍යය", 0.5, 0.0, CircuitType.DEDICATED),
    CCTV_POINT("CCTV", "CCTV Point", "CCTV ලක්ෂ්‍යය", 8.5, 18.0, CircuitType.DEDICATED),
    DATA_POINT("LAN", "Data Point", "දත්ත ලක්ෂ්‍යය", 1.5, 10.0, CircuitType.DEDICATED),
}

enum class CircuitType(
    val labelEn: String,
    val labelSi: String,
    val colorHex: Long,
    val defaultCableMm2: Double,
    val defaultMcbAmps: Int,
) {
    LIGHTING("Lighting Circuit", "ආලෝක පරිපථය", 0xFFFFC107, 1.5, 6),
    SOCKET("Socket Circuit", "සොකට් පරිපථය", 0xFF2979FF, 2.5, 20),
    FAN("Fan Circuit", "පංකා පරිපථය", 0xFF00E5FF, 1.5, 6),
    AC("AC Circuit", "A/C පරිපථය", 0xFFFF5252, 4.0, 20),
    WATER_HEATER("Water Heater", "ජල තාපක පරිපථය", 0xFFFF6E40, 4.0, 20),
    DEDICATED("Dedicated Appliance", "විශේෂ උපකරණ", 0xFFAB47BC, 6.0, 32),
}

enum class OpeningType(val labelEn: String, val labelSi: String) {
    DOOR("Door", "දොර"),
    WINDOW("Window", "ජනේලය"),
}

enum class WallSide(val labelEn: String) {
    TOP("North"),
    BOTTOM("South"),
    LEFT("West"),
    RIGHT("East"),
}

enum class CustomerStatus(val labelEn: String, val labelSi: String) {
    LEAD("Lead", "මූලික"),
    QUOTED("Quoted", "මිල ගණන් දී ඇත"),
    IN_PROGRESS("In Progress", "ක්‍රියාත්මකයි"),
    COMPLETED("Completed", "සම්පූර්ණයි"),
}

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val name: String,
    val clientName: String = "",
    val location: String = "",
    val status: String = ProjectStatus.DRAFT.name,
    val phaseType: String = PhaseType.SINGLE_PHASE.name,
    val supplyVoltage: Double = 230.0,
    val wallHeightFt: Double = 10.0,
    val floorCount: Int = 1,
    val verticalDropAllowanceFt: Double = 8.0,
    val switchDropAllowanceFt: Double = 5.0,
    val wastagePercent: Double = 10.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncedAt: Long = 0L,
    val isDirty: Boolean = true,
)

@Entity(
    tableName = "rooms",
    foreignKeys = [ForeignKey(
        entity = ProjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["projectId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("projectId")],
)
data class RoomEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val name: String,
    val xFt: Double,
    val yFt: Double,
    val widthFt: Double,
    val lengthFt: Double,
    val wallHeightFt: Double = 10.0,
    val rotationDeg: Int = 0,
    val floorMaterial: String = "TILE",
    val wallMaterial: String = "PLASTER_WHITE",
)

@Entity(
    tableName = "openings",
    foreignKeys = [ForeignKey(
        entity = ProjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["projectId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("projectId"), Index("roomId")],
)
data class OpeningEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val roomId: String,
    val type: String = OpeningType.DOOR.name,
    val wallSide: String = WallSide.BOTTOM.name,
    val offsetFt: Double = 2.0,
    val widthFt: Double = 3.0,
    val heightFt: Double = 7.0,
    val sillHeightFt: Double = 0.0,
)

@Entity(
    tableName = "wall_segments",
    foreignKeys = [ForeignKey(
        entity = ProjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["projectId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("projectId")],
)
data class WallSegmentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val startXFt: Double,
    val startYFt: Double,
    val endXFt: Double,
    val endYFt: Double,
    val thicknessIn: Double = 6.0,
    val heightFt: Double = 10.0,
)

@Entity(
    tableName = "circuits",
    foreignKeys = [ForeignKey(
        entity = ProjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["projectId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("projectId")],
)
data class CircuitEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val name: String,
    val circuitType: String = CircuitType.LIGHTING.name,
    val dbName: String = "Main DB",
    val mcbAmps: Int = 6,
    val rccbMa: Int = 30,
    val cableSizeMm2: Double = 1.5,
    val colorHex: Long = CircuitType.LIGHTING.colorHex,
    val dropAllowanceFt: Double = 6.0,
    val switchDropFt: Double = 5.0,
    val wastagePct: Double = 10.0,
)

@Entity(
    tableName = "electrical_points",
    foreignKeys = [ForeignKey(
        entity = ProjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["projectId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("projectId"), Index("circuitId")],
)
data class ElectricalPointEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val roomId: String = "",
    val symbolType: String,
    val xFt: Double,
    val yFt: Double,
    val heightFt: Double = 4.0,
    val circuitId: String = "",
    val description: String = "",
    val quantity: Int = 1,
    val wattRating: Double = 0.0,
)

@Entity(
    tableName = "wire_routes",
    foreignKeys = [ForeignKey(
        entity = ProjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["projectId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("projectId"), Index("circuitId")],
)
data class WireRouteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val circuitId: String,
    val pointsJson: String, // JSON array of {"x": Double, "y": Double}
    val verticalDropCount: Int = 2,
    val switchConnectionCount: Int = 0,
    val description: String = "",
)

@Entity(tableName = "materials")
data class MaterialEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val nameSi: String = "",
    val category: String,
    val unit: String,
    val unitPrice: Double = 0.0, // Never hardcoded market price — user/admin sets price
    val specNotes: String = "",
    val isCustom: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String = "",
    val address: String = "",
    val projectId: String = "",
    val projectDetails: String = "",
    val status: String = CustomerStatus.LEAD.name,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "quotations")
data class QuotationEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String = "",
    val customerId: String = "",
    val docType: String = "QUOTATION", // QUOTATION or INVOICE
    val refNumber: String,
    val title: String,
    val itemsJson: String = "[]",
    val materialCost: Double = 0.0,
    val labourCost: Double = 0.0,
    val transportCost: Double = 0.0,
    val additionalExpenses: Double = 0.0,
    val profitMarginPct: Double = 15.0,
    val manualAdjustment: Double = 0.0,
    val totalAmount: Double = 0.0,
    val amountPaid: Double = 0.0,
    val notes: String = "",
    val status: String = "DRAFT",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "learning_topics")
data class LearningTopicEntity(
    @PrimaryKey val id: String,
    val titleEn: String,
    val titleSi: String,
    val summaryEn: String,
    val summarySi: String,
    val bodyEn: String,
    val bodySi: String,
    val category: String,
    val diagramType: String,
    val sortOrder: Int = 0,
)

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val message: String,
    val severity: String = "INFO",
    val createdAt: Long = System.currentTimeMillis(),
)
