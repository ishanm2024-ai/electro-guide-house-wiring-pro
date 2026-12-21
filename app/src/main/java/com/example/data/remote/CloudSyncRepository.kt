package com.example.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.local.AnnouncementEntity
import com.example.data.local.MaterialEntity
import com.example.data.local.PhaseType
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectStatus
import com.example.data.repository.ProjectPlanSnapshot
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

@Keep
@IgnoreExtraProperties
data class CloudProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val clientName: String = "",
    val location: String = "",
    val status: String = ProjectStatus.DRAFT.name,
    val phaseType: String = PhaseType.SINGLE_PHASE.name,
    val supplyVoltage: Double = 230.0,
    val wallHeightFt: Double = 10.0,
    val floorCount: Long = 1L,
    val verticalDropAllowanceFt: Double = 8.0,
    val switchDropAllowanceFt: Double = 5.0,
    val wastagePercent: Double = 10.0,
    val notes: String = "",
    val planPayload: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudMaterial(
    @DocumentId val id: String = "",
    val name: String = "",
    val nameSi: String = "",
    val category: String = "",
    val unit: String = "",
    val unitPrice: Double = 0.0,
    val specNotes: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudAnnouncement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val severity: String = "INFO",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

/**
 * Optional Firestore Spark-plan cloud sync repository.
 * Every operation requires an authenticated Google user and uses the provisioned named database ID.
 */
class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Please sign in with Google before syncing to Cloud Firestore." }
        return uid
    }

    fun isSignedIn(): Boolean = !auth.currentUser?.uid.isNullOrBlank()

    fun currentUserEmail(): String? = auth.currentUser?.email

    fun currentUserId(): String? = auth.currentUser?.uid

    suspend fun pushProject(snapshot: ProjectPlanSnapshot): Result<Unit> {
        val project = snapshot.project ?: return Result.failure(IllegalArgumentException("Project missing"))
        var path = "users/unauthenticated/projects/${project.id}"
        return try {
            val uid = requireUserId()
            val safeDocId = project.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            val docRef = db.collection("users").document(uid).collection("projects").document(safeDocId)
            path = docRef.path

            val planJson = encodePlanSnapshot(snapshot)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "name" to project.name.take(120),
                    "clientName" to project.clientName.take(120),
                    "location" to project.location.take(200),
                    "status" to project.status,
                    "phaseType" to project.phaseType,
                    "supplyVoltage" to project.supplyVoltage,
                    "wallHeightFt" to project.wallHeightFt,
                    "floorCount" to project.floorCount.toLong(),
                    "verticalDropAllowanceFt" to project.verticalDropAllowanceFt,
                    "switchDropAllowanceFt" to project.switchDropAllowanceFt,
                    "wastagePercent" to project.wastagePercent,
                    "notes" to project.notes.take(1000),
                    "planPayload" to planJson.take(50000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "name" to project.name.take(120),
                    "clientName" to project.clientName.take(120),
                    "location" to project.location.take(200),
                    "status" to project.status,
                    "phaseType" to project.phaseType,
                    "supplyVoltage" to project.supplyVoltage,
                    "wallHeightFt" to project.wallHeightFt,
                    "floorCount" to project.floorCount.toLong(),
                    "verticalDropAllowanceFt" to project.verticalDropAllowanceFt,
                    "switchDropAllowanceFt" to project.switchDropAllowanceFt,
                    "wastagePercent" to project.wastagePercent,
                    "notes" to project.notes.take(1000),
                    "planPayload" to planJson.take(50000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun pullProjects(): Result<List<CloudProject>> {
        var path = "users/unauthenticated/projects"
        return try {
            val uid = requireUserId()
            path = "users/$uid/projects"
            val snap = db.collection("users").document(uid).collection("projects").get().await()
            val list = snap.toObjects(CloudProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudProject(projectId: String): Result<Unit> {
        var path = "users/unauthenticated/projects/$projectId"
        return try {
            val uid = requireUserId()
            val safeDocId = projectId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            path = "users/$uid/projects/$safeDocId"
            db.collection("users").document(uid).collection("projects").document(safeDocId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Admin-verified shared catalog & announcements (enforced server-side by firestore.rules)
    suspend fun fetchCatalogMaterials(): Result<List<MaterialEntity>> {
        val path = "catalog_materials"
        return try {
            requireUserId()
            val snap = db.collection(path).get().await()
            val items = snap.toObjects(CloudMaterial::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .map {
                    MaterialEntity(
                        id = it.id,
                        name = it.name,
                        nameSi = it.nameSi,
                        category = it.category,
                        unit = it.unit,
                        unitPrice = it.unitPrice,
                        specNotes = it.specNotes,
                        isCustom = false,
                        updatedAt = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpsertCatalogMaterial(material: MaterialEntity): Result<Unit> {
        val safeId = material.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val path = "catalog_materials/$safeId"
        return try {
            requireUserId()
            val payload = mapOf(
                "name" to material.name.take(120),
                "nameSi" to material.nameSi.take(120),
                "category" to material.category.take(80),
                "unit" to material.unit.take(40),
                "unitPrice" to material.unitPrice.coerceAtLeast(0.0),
                "specNotes" to material.specNotes.take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("catalog_materials").document(safeId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAnnouncements(): Result<List<AnnouncementEntity>> {
        val path = "announcements"
        return try {
            requireUserId()
            val snap = db.collection(path).get().await()
            val items = snap.toObjects(CloudAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .map {
                    AnnouncementEntity(
                        id = it.id,
                        title = it.title,
                        message = it.message,
                        severity = it.severity,
                        createdAt = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun adminPublishAnnouncement(title: String, message: String, severity: String): Result<Unit> {
        var path = "announcements"
        return try {
            requireUserId()
            val docRef = db.collection("announcements").document()
            path = docRef.path
            val payload = mapOf(
                "title" to title.take(120),
                "message" to message.take(600),
                "severity" to severity.take(20),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun encodePlanSnapshot(snap: ProjectPlanSnapshot): String {
        val root = JSONObject()
        val roomsArr = JSONArray()
        snap.rooms.forEach { r ->
            roomsArr.put(JSONObject().apply {
                put("id", r.id); put("name", r.name)
                put("xFt", r.xFt); put("yFt", r.yFt)
                put("widthFt", r.widthFt); put("lengthFt", r.lengthFt)
                put("wallHeightFt", r.wallHeightFt); put("rotationDeg", r.rotationDeg)
                put("floorMaterial", r.floorMaterial); put("wallMaterial", r.wallMaterial)
            })
        }
        val ptsArr = JSONArray()
        snap.points.forEach { p ->
            ptsArr.put(JSONObject().apply {
                put("id", p.id); put("roomId", p.roomId); put("symbolType", p.symbolType)
                put("xFt", p.xFt); put("yFt", p.yFt); put("heightFt", p.heightFt)
                put("circuitId", p.circuitId); put("description", p.description)
                put("quantity", p.quantity); put("wattRating", p.wattRating)
            })
        }
        val circArr = JSONArray()
        snap.circuits.forEach { c ->
            circArr.put(JSONObject().apply {
                put("id", c.id); put("name", c.name); put("circuitType", c.circuitType)
                put("dbName", c.dbName); put("mcbAmps", c.mcbAmps); put("rccbMa", c.rccbMa)
                put("cableSizeMm2", c.cableSizeMm2); put("colorHex", c.colorHex)
                put("dropAllowanceFt", c.dropAllowanceFt); put("switchDropFt", c.switchDropFt)
                put("wastagePct", c.wastagePct)
            })
        }
        root.put("rooms", roomsArr)
        root.put("points", ptsArr)
        root.put("circuits", circArr)
        return root.toString()
    }

    fun toProjectEntity(cp: CloudProject): ProjectEntity = ProjectEntity(
        id = cp.id,
        userId = cp.userId,
        name = cp.name,
        clientName = cp.clientName,
        location = cp.location,
        status = cp.status,
        phaseType = cp.phaseType,
        supplyVoltage = cp.supplyVoltage,
        wallHeightFt = cp.wallHeightFt,
        floorCount = cp.floorCount.toInt(),
        verticalDropAllowanceFt = cp.verticalDropAllowanceFt,
        switchDropAllowanceFt = cp.switchDropAllowanceFt,
        wastagePercent = cp.wastagePercent,
        notes = cp.notes,
        createdAt = cp.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAt = cp.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
        syncedAt = System.currentTimeMillis(),
        isDirty = false,
    )
}
