package com.example.data.repository

import com.example.data.local.AnnouncementEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.ContentDao
import com.example.data.local.CustomerDao
import com.example.data.local.CustomerEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ElectroDatabase
import com.example.data.local.LearningTopicEntity
import com.example.data.local.MaterialDao
import com.example.data.local.MaterialEntity
import com.example.data.local.OpeningEntity
import com.example.data.local.PlanDao
import com.example.data.local.ProjectDao
import com.example.data.local.ProjectEntity
import com.example.data.local.QuotationDao
import com.example.data.local.QuotationEntity
import com.example.data.local.RoomEntity
import com.example.data.local.SeedData
import com.example.data.local.WallSegmentEntity
import com.example.data.local.WireRouteEntity
import kotlinx.coroutines.flow.Flow

data class ProjectPlanSnapshot(
    val project: ProjectEntity? = null,
    val rooms: List<RoomEntity> = emptyList(),
    val openings: List<OpeningEntity> = emptyList(),
    val walls: List<WallSegmentEntity> = emptyList(),
    val circuits: List<CircuitEntity> = emptyList(),
    val points: List<ElectricalPointEntity> = emptyList(),
    val routes: List<WireRouteEntity> = emptyList(),
)

class ElectroRepository(database: ElectroDatabase) {
    private val projectDao: ProjectDao = database.projectDao()
    private val planDao: PlanDao = database.planDao()
    private val materialDao: MaterialDao = database.materialDao()
    private val customerDao: CustomerDao = database.customerDao()
    private val quotationDao: QuotationDao = database.quotationDao()
    private val contentDao: ContentDao = database.contentDao()

    suspend fun ensureSeeded() {
        if (materialDao.countMaterials() == 0) {
            materialDao.upsertMaterials(SeedData.defaultMaterials())
        }
        if (contentDao.countTopics() == 0) {
            contentDao.upsertTopics(SeedData.defaultLearningTopics())
        }
    }

    // Projects
    fun observeProjects(): Flow<List<ProjectEntity>> = projectDao.observeAllProjects()
    fun observeProject(projectId: String): Flow<ProjectEntity?> = projectDao.observeProject(projectId)
    suspend fun getProjectOnce(projectId: String): ProjectEntity? = projectDao.getProjectById(projectId)
    suspend fun getAllProjectsOnce(): List<ProjectEntity> = projectDao.getAllProjectsOnce()

    suspend fun saveProject(project: ProjectEntity) {
        projectDao.upsertProject(project.copy(updatedAt = System.currentTimeMillis(), isDirty = true))
    }

    suspend fun markProjectSynced(projectId: String, userId: String) {
        val current = projectDao.getProjectById(projectId) ?: return
        projectDao.upsertProject(
            current.copy(userId = userId, syncedAt = System.currentTimeMillis(), isDirty = false)
        )
    }

    suspend fun deleteProject(projectId: String) = projectDao.deleteProjectById(projectId)

    // Plan components
    fun observeRooms(projectId: String): Flow<List<RoomEntity>> = planDao.observeRooms(projectId)
    fun observeOpenings(projectId: String): Flow<List<OpeningEntity>> = planDao.observeOpenings(projectId)
    fun observeWalls(projectId: String): Flow<List<WallSegmentEntity>> = planDao.observeWalls(projectId)
    fun observeCircuits(projectId: String): Flow<List<CircuitEntity>> = planDao.observeCircuits(projectId)
    fun observePoints(projectId: String): Flow<List<ElectricalPointEntity>> = planDao.observePoints(projectId)
    fun observeWireRoutes(projectId: String): Flow<List<WireRouteEntity>> = planDao.observeWireRoutes(projectId)

    suspend fun loadPlanSnapshot(projectId: String): ProjectPlanSnapshot {
        return ProjectPlanSnapshot(
            project = projectDao.getProjectById(projectId),
            rooms = planDao.getRoomsOnce(projectId),
            openings = planDao.getOpeningsOnce(projectId),
            walls = planDao.getWallsOnce(projectId),
            circuits = planDao.getCircuitsOnce(projectId),
            points = planDao.getPointsOnce(projectId),
            routes = planDao.getWireRoutesOnce(projectId),
        )
    }

    suspend fun savePlanSnapshot(
        projectId: String,
        rooms: List<RoomEntity>,
        openings: List<OpeningEntity>,
        walls: List<WallSegmentEntity>,
        circuits: List<CircuitEntity>,
        points: List<ElectricalPointEntity>,
        routes: List<WireRouteEntity>,
    ) {
        planDao.clearOpeningsForProject(projectId)
        planDao.clearWallsForProject(projectId)
        planDao.clearWireRoutesForProject(projectId)
        planDao.clearPointsForProject(projectId)
        planDao.clearCircuitsForProject(projectId)
        planDao.clearRoomsForProject(projectId)

        if (rooms.isNotEmpty()) planDao.upsertRooms(rooms)
        if (openings.isNotEmpty()) planDao.upsertOpenings(openings)
        if (walls.isNotEmpty()) planDao.upsertWalls(walls)
        if (circuits.isNotEmpty()) planDao.upsertCircuits(circuits)
        if (points.isNotEmpty()) planDao.upsertPoints(points)
        if (routes.isNotEmpty()) planDao.upsertWireRoutes(routes)

        val proj = projectDao.getProjectById(projectId)
        if (proj != null) {
            projectDao.upsertProject(proj.copy(updatedAt = System.currentTimeMillis(), isDirty = true))
        }
    }

    suspend fun upsertCircuit(circuit: CircuitEntity) = planDao.upsertCircuit(circuit)
    suspend fun deleteCircuit(circuitId: String) = planDao.deleteCircuit(circuitId)

    // Materials
    fun observeMaterials(): Flow<List<MaterialEntity>> = materialDao.observeAllMaterials()
    suspend fun saveMaterial(material: MaterialEntity) = materialDao.upsertMaterial(material.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteMaterial(material: MaterialEntity) = materialDao.deleteMaterial(material)
    suspend fun upsertMaterials(materials: List<MaterialEntity>) = materialDao.upsertMaterials(materials)

    // Customers
    fun observeCustomers(): Flow<List<CustomerEntity>> = customerDao.observeAllCustomers()
    suspend fun saveCustomer(customer: CustomerEntity) = customerDao.upsertCustomer(customer)
    suspend fun deleteCustomer(customer: CustomerEntity) = customerDao.deleteCustomer(customer)

    // Quotations & Invoices
    fun observeQuotations(): Flow<List<QuotationEntity>> = quotationDao.observeAllQuotations()
    fun observeQuotationsForCustomer(customerId: String): Flow<List<QuotationEntity>> = quotationDao.observeQuotationsForCustomer(customerId)
    suspend fun saveQuotation(quotation: QuotationEntity) = quotationDao.upsertQuotation(quotation)
    suspend fun updateQuotation(quotation: QuotationEntity) = quotationDao.updateQuotation(quotation)
    suspend fun deleteQuotation(quotation: QuotationEntity) = quotationDao.deleteQuotation(quotation)

    // Learning Center & Announcements
    fun observeLearningTopics(): Flow<List<LearningTopicEntity>> = contentDao.observeTopics()
    suspend fun upsertTopics(topics: List<LearningTopicEntity>) = contentDao.upsertTopics(topics)
    fun observeAnnouncements(): Flow<List<AnnouncementEntity>> = contentDao.observeAnnouncements()
    suspend fun saveAnnouncement(announcement: AnnouncementEntity) = contentDao.upsertAnnouncement(announcement)
    suspend fun deleteAnnouncement(id: String) = contentDao.deleteAnnouncement(id)
}
