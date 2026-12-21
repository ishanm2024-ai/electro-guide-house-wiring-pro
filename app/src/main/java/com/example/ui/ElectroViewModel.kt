package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.ThemeMode
import com.example.core.UnitSystem
import com.example.data.local.AnnouncementEntity
import com.example.data.local.CircuitEntity
import com.example.data.local.CircuitType
import com.example.data.local.CustomerEntity
import com.example.data.local.ElectricalPointEntity
import com.example.data.local.LearningTopicEntity
import com.example.data.local.MaterialEntity
import com.example.data.local.OpeningEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.QuotationEntity
import com.example.data.local.RoomEntity
import com.example.data.local.SettingsStore
import com.example.data.local.UserSettings
import com.example.data.local.WallSegmentEntity
import com.example.data.local.WireRouteEntity
import com.example.data.remote.CloudSyncRepository
import com.example.data.repository.ElectroRepository
import com.example.data.repository.ProjectPlanSnapshot
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class PlanEditorState(
    val projectId: String = "",
    val rooms: List<RoomEntity> = emptyList(),
    val openings: List<OpeningEntity> = emptyList(),
    val walls: List<WallSegmentEntity> = emptyList(),
    val circuits: List<CircuitEntity> = emptyList(),
    val points: List<ElectricalPointEntity> = emptyList(),
    val routes: List<WireRouteEntity> = emptyList(),
    val hasUnsavedChanges: Boolean = false,
)

class ElectroViewModel(
    private val repository: ElectroRepository,
    private val settingsStore: SettingsStore,
    private val cloudSync: CloudSyncRepository,
) : ViewModel() {

    private val auth: FirebaseAuth = Firebase.auth
    private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        _currentUser.value = firebaseAuth.currentUser
    }

    val settings: StateFlow<UserSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val projects: StateFlow<List<ProjectEntity>> = repository.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val materials: StateFlow<List<MaterialEntity>> = repository.observeMaterials()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.observeCustomers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quotations: StateFlow<List<QuotationEntity>> = repository.observeQuotations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val learningTopics: StateFlow<List<LearningTopicEntity>> = repository.observeLearningTopics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val announcements: StateFlow<List<AnnouncementEntity>> = repository.observeAnnouncements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeProjectId = MutableStateFlow<String?>(null)
    val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

    private val _planState = MutableStateFlow(PlanEditorState())
    val planState: StateFlow<PlanEditorState> = _planState.asStateFlow()

    private val undoStack = ArrayDeque<PlanEditorState>()
    private val redoStack = ArrayDeque<PlanEditorState>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    init {
        auth.addAuthStateListener(authListener)
        viewModelScope.launch {
            repository.ensureSeeded()
            // Auto-select latest project if any exists
            val existing = repository.getAllProjectsOnce()
            if (existing.isNotEmpty() && _activeProjectId.value == null) {
                selectProject(existing.first().id)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authListener)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun selectProject(projectId: String) {
        _activeProjectId.value = projectId
        undoStack.clear()
        redoStack.clear()
        updateUndoRedoFlags()
        viewModelScope.launch {
            val snap = repository.loadPlanSnapshot(projectId)
            val circuits = snap.circuits.ifEmpty {
                // Ensure every project starts with clean lighting & socket circuit definitions
                val defaults = defaultCircuitsForProject(projectId)
                defaults.forEach { repository.upsertCircuit(it) }
                defaults
            }
            _planState.value = PlanEditorState(
                projectId = projectId,
                rooms = snap.rooms,
                openings = snap.openings,
                walls = snap.walls,
                circuits = circuits,
                points = snap.points,
                routes = snap.routes,
                hasUnsavedChanges = false,
            )
        }
    }

    private fun defaultCircuitsForProject(projectId: String): List<CircuitEntity> = listOf(
        CircuitEntity(UUID.randomUUID().toString(), projectId, "L1 - Lighting", CircuitType.LIGHTING.name, "Main DB", 6, 30, 1.5, CircuitType.LIGHTING.colorHex),
        CircuitEntity(UUID.randomUUID().toString(), projectId, "S1 - 13A Sockets", CircuitType.SOCKET.name, "Main DB", 20, 30, 2.5, CircuitType.SOCKET.colorHex),
        CircuitEntity(UUID.randomUUID().toString(), projectId, "F1 - Ceiling Fans", CircuitType.FAN.name, "Main DB", 6, 30, 1.5, CircuitType.FAN.colorHex),
        CircuitEntity(UUID.randomUUID().toString(), projectId, "AC1 - Air Conditioner", CircuitType.AC.name, "Main DB", 20, 30, 4.0, CircuitType.AC.colorHex),
        CircuitEntity(UUID.randomUUID().toString(), projectId, "WH1 - Water Heater", CircuitType.WATER_HEATER.name, "Main DB", 20, 30, 4.0, CircuitType.WATER_HEATER.colorHex),
    )

    fun createProject(
        name: String,
        clientName: String,
        location: String,
        phaseType: String,
        supplyVoltage: Double,
        wallHeightFt: Double,
        verticalDropFt: Double,
        switchDropFt: Double,
        wastagePct: Double,
        onCreated: (String) -> Unit = {},
    ) {
        if (name.isBlank()) {
            _statusMessage.value = "Project name is required."
            return
        }
        viewModelScope.launch {
            val uid = auth.currentUser?.uid ?: ""
            val project = ProjectEntity(
                id = UUID.randomUUID().toString(),
                userId = uid,
                name = name.trim(),
                clientName = clientName.trim(),
                location = location.trim(),
                phaseType = phaseType,
                supplyVoltage = supplyVoltage,
                wallHeightFt = wallHeightFt.coerceIn(7.0, 20.0),
                verticalDropAllowanceFt = verticalDropFt.coerceIn(0.0, 25.0),
                switchDropAllowanceFt = switchDropFt.coerceIn(0.0, 20.0),
                wastagePercent = wastagePct.coerceIn(0.0, 50.0),
            )
            repository.saveProject(project)
            val defaults = defaultCircuitsForProject(project.id)
            defaults.forEach { repository.upsertCircuit(it) }
            selectProject(project.id)
            _statusMessage.value = "Project \"${project.name}\" created."
            onCreated(project.id)
        }
    }

    fun updateProjectMetadata(project: ProjectEntity) {
        viewModelScope.launch {
            repository.saveProject(project)
            _statusMessage.value = "Project details updated."
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            if (_activeProjectId.value == projectId) {
                val remaining = repository.getAllProjectsOnce()
                if (remaining.isNotEmpty()) {
                    selectProject(remaining.first().id)
                } else {
                    _activeProjectId.value = null
                    _planState.value = PlanEditorState()
                }
            }
            _statusMessage.value = "Project deleted."
        }
    }

    // Plan Editor immutable state mutations with Undo / Redo
    fun mutatePlan(transform: (PlanEditorState) -> PlanEditorState) {
        val current = _planState.value
        if (current.projectId.isBlank()) return
        undoStack.addLast(current)
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
        _planState.value = transform(current).copy(hasUnsavedChanges = true)
        updateUndoRedoFlags()
    }

    fun undoPlan() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_planState.value)
        _planState.value = prev.copy(hasUnsavedChanges = true)
        updateUndoRedoFlags()
    }

    fun redoPlan() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_planState.value)
        _planState.value = next.copy(hasUnsavedChanges = true)
        updateUndoRedoFlags()
    }

    private fun updateUndoRedoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun saveCurrentPlan() {
        val state = _planState.value
        if (state.projectId.isBlank()) {
            _statusMessage.value = "Create or select a project first."
            return
        }
        viewModelScope.launch {
            repository.savePlanSnapshot(
                projectId = state.projectId,
                rooms = state.rooms,
                openings = state.openings,
                walls = state.walls,
                circuits = state.circuits,
                points = state.points,
                routes = state.routes,
            )
            _planState.value = state.copy(hasUnsavedChanges = false)
            _statusMessage.value = "Floor plan & wiring saved locally."
        }
    }

    // Materials
    fun saveMaterial(material: MaterialEntity) {
        viewModelScope.launch {
            repository.saveMaterial(material)
            _statusMessage.value = "Material saved."
        }
    }

    fun deleteMaterial(material: MaterialEntity) {
        viewModelScope.launch {
            repository.deleteMaterial(material)
            _statusMessage.value = "Material deleted."
        }
    }

    // Customers
    fun saveCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.saveCustomer(customer)
            _statusMessage.value = "Customer saved."
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            _statusMessage.value = "Customer deleted."
        }
    }

    // Quotations & Invoices
    fun saveQuotation(quotation: QuotationEntity) {
        viewModelScope.launch {
            repository.saveQuotation(quotation)
            _statusMessage.value = "${quotation.docType.lowercase().replaceFirstChar { it.uppercase() }} saved."
        }
    }

    fun recordPayment(quotation: QuotationEntity, paymentAmount: Double) {
        if (paymentAmount <= 0.0) return
        viewModelScope.launch {
            val newPaid = (quotation.amountPaid + paymentAmount).coerceAtMost(quotation.totalAmount)
            val newStatus = if (newPaid >= quotation.totalAmount - 0.01) "PAID" else "PARTIAL"
            repository.updateQuotation(quotation.copy(amountPaid = newPaid, status = newStatus))
            _statusMessage.value = "Payment recorded."
        }
    }

    fun deleteQuotation(quotation: QuotationEntity) {
        viewModelScope.launch {
            repository.deleteQuotation(quotation)
            _statusMessage.value = "Record deleted."
        }
    }

    // Settings
    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { settingsStore.setLanguage(lang) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setUnitSystem(system: UnitSystem) {
        viewModelScope.launch { settingsStore.setUnitSystem(system) }
    }

    fun setGridSnap(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setGridSnap(enabled) }
    }

    fun updateAllowances(dropFt: Double, switchDropFt: Double, wastagePct: Double) {
        viewModelScope.launch {
            settingsStore.updateAllowances(dropFt, switchDropFt, wastagePct)
            _statusMessage.value = "Default routing allowances updated."
        }
    }

    fun updateBranding(companyName: String, electricianName: String, phone: String) {
        viewModelScope.launch {
            settingsStore.updateBranding(companyName, electricianName, phone)
            _statusMessage.value = "PDF branding saved."
        }
    }

    // Cloud Sync (strictly requires signed-in Google account)
    fun pushAllProjectsToCloud() {
        if (!cloudSync.isSignedIn()) {
            _statusMessage.value = "Sign in with Google first to sync to Cloud Firestore."
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val uid = cloudSync.currentUserId().orEmpty()
                val all = repository.getAllProjectsOnce()
                var successCount = 0
                var lastErr: String? = null
                for (proj in all) {
                    val snap = repository.loadPlanSnapshot(proj.id)
                    val res = cloudSync.pushProject(snap)
                    if (res.isSuccess) {
                        repository.markProjectSynced(proj.id, uid)
                        successCount++
                    } else {
                        lastErr = res.exceptionOrNull()?.localizedMessage
                    }
                }
                _statusMessage.value = if (lastErr == null) {
                    "Synced $successCount project(s) to Cloud Firestore."
                } else {
                    "Synced $successCount/${all.size}. Error: $lastErr"
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun pullProjectsFromCloud() {
        if (!cloudSync.isSignedIn()) {
            _statusMessage.value = "Sign in with Google first to restore from Cloud Firestore."
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val res = cloudSync.pullProjects()
                res.onSuccess { list ->
                    list.forEach { cp ->
                        repository.saveProject(cloudSync.toProjectEntity(cp))
                    }
                    _statusMessage.value = "Restored ${list.size} project(s) from cloud."
                }.onFailure { err ->
                    _statusMessage.value = "Cloud restore failed: ${err.localizedMessage}"
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun refreshCatalogFromCloud() {
        if (!cloudSync.isSignedIn()) {
            _statusMessage.value = "Sign in with Google first."
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                cloudSync.fetchCatalogMaterials().onSuccess { list ->
                    if (list.isNotEmpty()) repository.upsertMaterials(list)
                    _statusMessage.value = "Fetched ${list.size} catalog item(s) from cloud."
                }.onFailure { err ->
                    _statusMessage.value = "Catalog fetch failed: ${err.localizedMessage}"
                }
                cloudSync.fetchAnnouncements().onSuccess { anns ->
                    anns.forEach { repository.saveAnnouncement(it) }
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun adminPublishCatalogMaterial(material: MaterialEntity) {
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                cloudSync.adminUpsertCatalogMaterial(material)
                    .onSuccess {
                        repository.saveMaterial(material)
                        _statusMessage.value = "Admin catalog item updated in Cloud Firestore."
                    }
                    .onFailure { err ->
                        _statusMessage.value = "Denied by server rules: ${err.localizedMessage}"
                    }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun adminPublishAnnouncement(title: String, message: String, severity: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                cloudSync.adminPublishAnnouncement(title, message, severity)
                    .onSuccess {
                        repository.saveAnnouncement(
                            AnnouncementEntity(
                                title = title,
                                message = message,
                                severity = severity,
                            )
                        )
                        _statusMessage.value = "Announcement published."
                    }
                    .onFailure { err ->
                        _statusMessage.value = "Denied by server rules: ${err.localizedMessage}"
                    }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun buildCurrentPlanSnapshot(project: ProjectEntity?): ProjectPlanSnapshot {
        val st = _planState.value
        return if (project != null && st.projectId == project.id) {
            ProjectPlanSnapshot(project, st.rooms, st.openings, st.walls, st.circuits, st.points, st.routes)
        } else {
            ProjectPlanSnapshot(project = project)
        }
    }
}
