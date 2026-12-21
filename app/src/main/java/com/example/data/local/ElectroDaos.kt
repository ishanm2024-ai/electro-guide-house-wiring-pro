package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    fun observeProject(projectId: String): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectById(projectId: String): ProjectEntity?

    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    suspend fun getAllProjectsOnce(): List<ProjectEntity>

    @Upsert
    suspend fun upsertProject(project: ProjectEntity)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: String)
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM rooms WHERE projectId = :projectId")
    fun observeRooms(projectId: String): Flow<List<RoomEntity>>

    @Query("SELECT * FROM rooms WHERE projectId = :projectId")
    suspend fun getRoomsOnce(projectId: String): List<RoomEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRooms(rooms: List<RoomEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoom(room: RoomEntity)

    @Query("DELETE FROM rooms WHERE projectId = :projectId")
    suspend fun clearRoomsForProject(projectId: String)

    @Query("DELETE FROM rooms WHERE id = :roomId")
    suspend fun deleteRoom(roomId: String)

    @Query("SELECT * FROM openings WHERE projectId = :projectId")
    fun observeOpenings(projectId: String): Flow<List<OpeningEntity>>

    @Query("SELECT * FROM openings WHERE projectId = :projectId")
    suspend fun getOpeningsOnce(projectId: String): List<OpeningEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOpenings(openings: List<OpeningEntity>)

    @Query("DELETE FROM openings WHERE projectId = :projectId")
    suspend fun clearOpeningsForProject(projectId: String)

    @Query("SELECT * FROM wall_segments WHERE projectId = :projectId")
    fun observeWalls(projectId: String): Flow<List<WallSegmentEntity>>

    @Query("SELECT * FROM wall_segments WHERE projectId = :projectId")
    suspend fun getWallsOnce(projectId: String): List<WallSegmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWalls(walls: List<WallSegmentEntity>)

    @Query("DELETE FROM wall_segments WHERE projectId = :projectId")
    suspend fun clearWallsForProject(projectId: String)

    @Query("SELECT * FROM circuits WHERE projectId = :projectId")
    fun observeCircuits(projectId: String): Flow<List<CircuitEntity>>

    @Query("SELECT * FROM circuits WHERE projectId = :projectId")
    suspend fun getCircuitsOnce(projectId: String): List<CircuitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCircuits(circuits: List<CircuitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCircuit(circuit: CircuitEntity)

    @Query("DELETE FROM circuits WHERE projectId = :projectId")
    suspend fun clearCircuitsForProject(projectId: String)

    @Query("DELETE FROM circuits WHERE id = :circuitId")
    suspend fun deleteCircuit(circuitId: String)

    @Query("SELECT * FROM electrical_points WHERE projectId = :projectId")
    fun observePoints(projectId: String): Flow<List<ElectricalPointEntity>>

    @Query("SELECT * FROM electrical_points WHERE projectId = :projectId")
    suspend fun getPointsOnce(projectId: String): List<ElectricalPointEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPoints(points: List<ElectricalPointEntity>)

    @Query("DELETE FROM electrical_points WHERE projectId = :projectId")
    suspend fun clearPointsForProject(projectId: String)

    @Query("SELECT * FROM wire_routes WHERE projectId = :projectId")
    fun observeWireRoutes(projectId: String): Flow<List<WireRouteEntity>>

    @Query("SELECT * FROM wire_routes WHERE projectId = :projectId")
    suspend fun getWireRoutesOnce(projectId: String): List<WireRouteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWireRoutes(routes: List<WireRouteEntity>)

    @Query("DELETE FROM wire_routes WHERE projectId = :projectId")
    suspend fun clearWireRoutesForProject(projectId: String)
}

@Dao
interface MaterialDao {
    @Query("SELECT * FROM materials ORDER BY category ASC, name ASC")
    fun observeAllMaterials(): Flow<List<MaterialEntity>>

    @Query("SELECT COUNT(*) FROM materials")
    suspend fun countMaterials(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMaterial(material: MaterialEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMaterials(materials: List<MaterialEntity>)

    @Delete
    suspend fun deleteMaterial(material: MaterialEntity)
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY createdAt DESC")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)
}

@Dao
interface QuotationDao {
    @Query("SELECT * FROM quotations ORDER BY createdAt DESC")
    fun observeAllQuotations(): Flow<List<QuotationEntity>>

    @Query("SELECT * FROM quotations WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun observeQuotationsForCustomer(customerId: String): Flow<List<QuotationEntity>>

    @Query("SELECT * FROM quotations WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeQuotationsForProject(projectId: String): Flow<List<QuotationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuotation(quotation: QuotationEntity)

    @Update
    suspend fun updateQuotation(quotation: QuotationEntity)

    @Delete
    suspend fun deleteQuotation(quotation: QuotationEntity)
}

@Dao
interface ContentDao {
    @Query("SELECT * FROM learning_topics ORDER BY sortOrder ASC")
    fun observeTopics(): Flow<List<LearningTopicEntity>>

    @Query("SELECT COUNT(*) FROM learning_topics")
    suspend fun countTopics(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopics(topics: List<LearningTopicEntity>)

    @Query("SELECT * FROM announcements ORDER BY createdAt DESC")
    fun observeAnnouncements(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnouncement(announcement: AnnouncementEntity)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteAnnouncement(id: String)
}
