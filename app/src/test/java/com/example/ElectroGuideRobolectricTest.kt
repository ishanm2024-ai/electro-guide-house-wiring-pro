package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.UnitSystem
import com.example.data.local.CircuitEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.ElectricalSymbolType
import com.example.data.local.ElectroDatabase
import com.example.data.local.ProjectEntity
import com.example.data.local.RoomEntity
import com.example.data.repository.ElectroRepository
import com.example.domain.PdfReportGenerator
import com.example.domain.PdfReportRequest
import com.example.domain.PdfReportType
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Keep pinned to API 36 for Robolectric 4.16.1 compatibility
class ElectroGuideRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: ElectroDatabase
    private lateinit var repository: ElectroRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, ElectroDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ElectroRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `project save and reload preserves rooms circuits and electrical points`() = runTest {
        repository.ensureSeeded()
        val project = ProjectEntity(id = "proj_test_1", name = "Kandy Villa", clientName = "Kamal", wallHeightFt = 10.5)
        repository.saveProject(project)

        val room = RoomEntity(id = "rm_1", projectId = project.id, name = "Master Bed", xFt = 2.0, yFt = 2.0, widthFt = 14.0, lengthFt = 12.0)
        val circuit = CircuitEntity(id = "c_1", projectId = project.id, name = "Lighting L1", mcbAmps = 6, cableSizeMm2 = 1.5)
        val point = ElectricalPointEntity(id = "pt_1", projectId = project.id, roomId = room.id, symbolType = ElectricalSymbolType.LED_LIGHT.name, xFt = 8.0, yFt = 8.0, heightFt = 9.0, circuitId = circuit.id)

        repository.savePlanSnapshot(
            projectId = project.id,
            rooms = listOf(room),
            openings = emptyList(),
            walls = emptyList(),
            circuits = listOf(circuit),
            points = listOf(point),
            routes = emptyList(),
        )

        val reloaded = repository.loadPlanSnapshot(project.id)
        assertNotNull(reloaded.project)
        assertEquals("Kandy Villa", reloaded.project?.name)
        assertEquals(1, reloaded.rooms.size)
        assertEquals(1, reloaded.circuits.size)
        assertEquals(1, reloaded.points.size)
        assertEquals("Master Bed", reloaded.rooms.first().name)
    }

    @Test
    fun `seeded catalog uses zero default prices and loads bilingual learning topics`() = runTest {
        repository.ensureSeeded()
        val materials = repository.observeMaterials().firstOrNull().orEmpty()
        val topics = repository.observeLearningTopics().firstOrNull().orEmpty()

        assertTrue("Expected at least 22 electrical materials", materials.size >= 22)
        assertTrue("Default market prices must remain 0.0 until user/admin enters them", materials.all { it.unitPrice == 0.0 })
        assertTrue("Expected 10 bilingual learning topics", topics.size >= 10)
        assertTrue("All learning topics must include Sinhala titles", topics.all { it.titleSi.isNotBlank() })
    }

    @Test
    fun `bilingual PDF report types and bundled fonts resolve cleanly`() {
        assertEquals(7, PdfReportType.entries.size)
        PdfReportType.entries.forEach { report ->
            assertTrue(report.titleEn.isNotBlank())
            assertTrue(report.titleSi.isNotBlank())
        }
        val enFont = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.inter)
        val siFont = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.noto_sans_sinhala)
        assertNotNull("Inter font should resolve", enFont)
        assertNotNull("Noto Sans Sinhala font should resolve", siFont)
    }
}
