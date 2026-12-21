package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.AppLanguage
import com.example.core.EnglishStrings
import com.example.core.LocalAppStrings
import com.example.core.LocalUnitSystem
import com.example.core.SinhalaStrings
import com.example.core.ThemeMode
import com.example.domain.PdfReportGenerator
import com.example.domain.PdfReportRequest
import com.example.domain.WiringEstimator
import com.example.ui.ElectroViewModel
import com.example.ui.account.AccountScreen
import com.example.ui.account.AdminPanelScreen
import com.example.ui.calculators.CalculatorsScreen
import com.example.ui.customers.CustomersScreen
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.designer2d.Designer2DScreen
import com.example.ui.designer2d.DesignerLayer
import com.example.ui.estimator.CostEstimatorScreen
import com.example.ui.learning.LearningCenterScreen
import com.example.ui.materials.MaterialsScreen
import com.example.ui.navigation.Routes
import com.example.ui.projects.NewProjectDialog
import com.example.ui.projects.ProjectsScreen
import com.example.ui.reports.PdfReportsScreen
import com.example.ui.reports.sharePdfFile
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.ElectroGuideTheme
import com.example.ui.viewer3d.Viewer3DScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: ElectroViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) as ElectroGuideApp
                        ElectroViewModel(app.repository, app.settingsStore, app.cloudSyncRepository)
                    }
                }
            )
            ElectroGuideRoot(vm)
        }
    }
}

@Composable
private fun ElectroGuideRoot(vm: ElectroViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val isDark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val strings = if (settings.language == AppLanguage.SI) SinhalaStrings else EnglishStrings

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalUnitSystem provides settings.unitSystem,
    ) {
        ElectroGuideTheme(
            darkTheme = isDark,
            useSinhala = settings.language == AppLanguage.SI,
        ) {
            ElectroGuideAppShell(vm)
        }
    }
}

@Composable
private fun ElectroGuideAppShell(vm: ElectroViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.DASHBOARD

    val settings by vm.settings.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val activeProjectId by vm.activeProjectId.collectAsStateWithLifecycle()
    val planState by vm.planState.collectAsStateWithLifecycle()
    val canUndo by vm.canUndo.collectAsStateWithLifecycle()
    val canRedo by vm.canRedo.collectAsStateWithLifecycle()
    val materials by vm.materials.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val quotations by vm.quotations.collectAsStateWithLifecycle()
    val learningTopics by vm.learningTopics.collectAsStateWithLifecycle()
    val announcements by vm.announcements.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val isSyncing by vm.isSyncing.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()

    val activeProject = remember(projects, activeProjectId) {
        projects.firstOrNull { it.id == activeProjectId } ?: projects.firstOrNull()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val strings = LocalAppStrings.current
    var showNewProjectDialog by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearStatusMessage()
    }

    val topLevelRoutes = setOf(Routes.DASHBOARD, Routes.PROJECTS, Routes.DESIGNER_2D, Routes.CALCULATORS, Routes.LEARNING)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (currentRoute in topLevelRoutes) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == Routes.DASHBOARD,
                        onClick = { navController.navigate(Routes.DASHBOARD) { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Home, contentDescription = strings.navHome) },
                        label = { Text(strings.navHome) },
                        modifier = Modifier.testTag("nav_home"),
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.PROJECTS,
                        onClick = { navController.navigate(Routes.PROJECTS) { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.FolderOpen, contentDescription = strings.navProjects) },
                        label = { Text(strings.navProjects) },
                        modifier = Modifier.testTag("nav_projects"),
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.DESIGNER_2D,
                        onClick = { navController.navigate(Routes.DESIGNER_2D) { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Architecture, contentDescription = strings.navDesign) },
                        label = { Text(strings.navDesign) },
                        modifier = Modifier.testTag("nav_design"),
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.CALCULATORS,
                        onClick = { navController.navigate(Routes.CALCULATORS) { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Calculate, contentDescription = strings.navTools) },
                        label = { Text(strings.navTools) },
                        modifier = Modifier.testTag("nav_tools"),
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.LEARNING,
                        onClick = { navController.navigate(Routes.LEARNING) { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.MenuBook, contentDescription = strings.navLearn) },
                        label = { Text(strings.navLearn) },
                        modifier = Modifier.testTag("nav_learn"),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavHost(navController = navController, startDestination = Routes.DASHBOARD) {
                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        activeProject = activeProject,
                        projectCount = projects.size,
                        customerCount = customers.size,
                        materialCount = materials.size,
                        isSignedIn = currentUser != null,
                        language = settings.language,
                        announcements = announcements,
                        onToggleLanguage = {
                            val next = if (settings.language == AppLanguage.EN) AppLanguage.SI else AppLanguage.EN
                            vm.setLanguage(next)
                        },
                        onNewProjectClick = { showNewProjectDialog = true },
                        onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                    )
                }
                composable(Routes.PROJECTS) {
                    ProjectsScreen(
                        projects = projects,
                        activeProjectId = activeProject?.id,
                        defaultDropFt = settings.defaultDropAllowanceFt,
                        defaultSwitchDropFt = settings.defaultSwitchDropFt,
                        defaultWastagePct = settings.defaultWastagePct,
                        onBack = { navController.popBackStack() },
                        onSelectProject = { vm.selectProject(it) },
                        onOpen2D = { id -> vm.selectProject(id); navController.navigate(Routes.DESIGNER_2D) },
                        onOpen3D = { id -> vm.selectProject(id); navController.navigate(Routes.VIEWER_3D) },
                        onOpenPdf = { id -> vm.selectProject(id); navController.navigate(Routes.PDF_REPORTS) },
                        onCreateProject = { n, c, l, p, v, h, d, s, w ->
                            vm.createProject(n, c, l, p, v, h, d, s, w)
                        },
                        onDeleteProject = { vm.deleteProject(it) },
                    )
                }
                composable(Routes.DESIGNER_2D) {
                    Designer2DScreen(
                        project = activeProject,
                        planState = planState,
                        initialLayer = DesignerLayer.ARCHITECTURE,
                        gridSnapEnabled = settings.gridSnapEnabled,
                        canUndo = canUndo,
                        canRedo = canRedo,
                        onToggleGridSnap = { vm.setGridSnap(it) },
                        onMutatePlan = { vm.mutatePlan(it) },
                        onUndo = { vm.undoPlan() },
                        onRedo = { vm.redoPlan() },
                        onSavePlan = { vm.saveCurrentPlan() },
                        onOpen3D = { navController.navigate(Routes.VIEWER_3D) },
                        onCreateProjectClick = { showNewProjectDialog = true },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.ELECTRICAL_LAYOUT) {
                    Designer2DScreen(
                        project = activeProject,
                        planState = planState,
                        initialLayer = DesignerLayer.ELECTRICAL,
                        gridSnapEnabled = settings.gridSnapEnabled,
                        canUndo = canUndo,
                        canRedo = canRedo,
                        onToggleGridSnap = { vm.setGridSnap(it) },
                        onMutatePlan = { vm.mutatePlan(it) },
                        onUndo = { vm.undoPlan() },
                        onRedo = { vm.redoPlan() },
                        onSavePlan = { vm.saveCurrentPlan() },
                        onOpen3D = { navController.navigate(Routes.VIEWER_3D) },
                        onCreateProjectClick = { showNewProjectDialog = true },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.VIEWER_3D) {
                    Viewer3DScreen(
                        project = activeProject,
                        planState = planState,
                        onCreateProjectClick = { showNewProjectDialog = true },
                        onOpen2D = { navController.navigate(Routes.DESIGNER_2D) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.CALCULATORS) {
                    CalculatorsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.MATERIALS) {
                    MaterialsScreen(
                        materials = materials,
                        activeProject = activeProject,
                        planState = planState,
                        language = settings.language,
                        onSaveMaterial = { vm.saveMaterial(it) },
                        onDeleteMaterial = { vm.deleteMaterial(it) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.ESTIMATOR) {
                    CostEstimatorScreen(
                        activeProject = activeProject,
                        planState = planState,
                        materials = materials,
                        customers = customers,
                        quotations = quotations,
                        onSaveQuotation = { vm.saveQuotation(it) },
                        onExportPdf = { q, type ->
                            scope.launch {
                                val takeoff = WiringEstimator.decodeTakeoffItems(q.itemsJson)
                                val req = PdfReportRequest(
                                    reportType = type,
                                    language = settings.language,
                                    unitSystem = settings.unitSystem,
                                    companyName = settings.companyName,
                                    electricianName = settings.electricianName,
                                    electricianPhone = settings.electricianPhone,
                                    project = activeProject,
                                    materials = takeoff,
                                    customer = customers.firstOrNull { it.id == q.customerId },
                                    quotation = q,
                                )
                                val file = withContext(Dispatchers.IO) { PdfReportGenerator.generate(context, req) }
                                vm.showMessage("PDF ready: ${file.name}")
                                sharePdfFile(context, file)
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.CUSTOMERS) {
                    CustomersScreen(
                        customers = customers,
                        quotations = quotations,
                        onSaveCustomer = { vm.saveCustomer(it) },
                        onDeleteCustomer = { vm.deleteCustomer(it) },
                        onRecordPayment = { q, amt -> vm.recordPayment(q, amt) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.PDF_REPORTS) {
                    PdfReportsScreen(
                        activeProject = activeProject,
                        planState = planState,
                        materials = materials,
                        customers = customers,
                        quotations = quotations,
                        settings = settings,
                        onMessage = { vm.showMessage(it) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.LEARNING) {
                    LearningCenterScreen(
                        topics = learningTopics,
                        language = settings.language,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        onLanguageChange = { vm.setLanguage(it) },
                        onThemeChange = { vm.setThemeMode(it) },
                        onUnitChange = { vm.setUnitSystem(it) },
                        onSaveAllowances = { d, s, w -> vm.updateAllowances(d, s, w) },
                        onSaveBranding = { c, e, p -> vm.updateBranding(c, e, p) },
                        onOpenAccount = { navController.navigate(Routes.ACCOUNT) },
                        onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.ACCOUNT) {
                    AccountScreen(
                        currentUser = currentUser,
                        isSyncing = isSyncing,
                        onPushCloud = { vm.pushAllProjectsToCloud() },
                        onPullCloud = { vm.pullProjectsFromCloud() },
                        onRefreshCatalog = { vm.refreshCatalogFromCloud() },
                        onMessage = { vm.showMessage(it) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.ADMIN) {
                    AdminPanelScreen(
                        currentUser = currentUser,
                        isSyncing = isSyncing,
                        onOpenAccount = { navController.navigate(Routes.ACCOUNT) },
                        onPublishMaterial = { vm.adminPublishCatalogMaterial(it) },
                        onPublishAnnouncement = { t, m, s -> vm.adminPublishAnnouncement(t, m, s) },
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            defaultDropFt = settings.defaultDropAllowanceFt,
            defaultSwitchDropFt = settings.defaultSwitchDropFt,
            defaultWastagePct = settings.defaultWastagePct,
            onDismiss = { showNewProjectDialog = false },
            onCreate = { name, client, loc, phase, volt, wallH, dropFt, swDropFt, waste ->
                vm.createProject(name, client, loc, phase, volt, wallH, dropFt, swDropFt, waste) {
                    navController.navigate(Routes.DESIGNER_2D) { launchSingleTop = true }
                }
                showNewProjectDialog = false
            },
        )
    }
}
