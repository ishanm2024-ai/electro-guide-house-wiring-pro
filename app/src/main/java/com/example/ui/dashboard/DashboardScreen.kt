package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.LocalAppStrings
import com.example.data.local.AnnouncementEntity
import com.example.data.local.ProjectEntity
import com.example.ui.components.MetricPill
import com.example.ui.components.SafetyWarningBanner
import com.example.ui.components.SectionHeader
import com.example.ui.navigation.Routes
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SafetyGreen

private data class DashboardModule(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val route: String,
    val testTag: String,
)

@Composable
fun DashboardScreen(
    activeProject: ProjectEntity?,
    projectCount: Int,
    customerCount: Int,
    materialCount: Int,
    isSignedIn: Boolean,
    language: AppLanguage,
    announcements: List<AnnouncementEntity>,
    onToggleLanguage: () -> Unit,
    onNewProjectClick: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    val strings = LocalAppStrings.current

    val modules = listOf(
        DashboardModule(strings.newProject, "Create house spec", Icons.Default.AddBusiness, ElectricBlue, "new_project", "dash_new_project"),
        DashboardModule(strings.myProjects, "$projectCount saved", Icons.Default.FolderOpen, ElectricBlueBright, Routes.PROJECTS, "dash_my_projects"),
        DashboardModule(strings.designer2D, "Rooms, walls, doors", Icons.Default.Architecture, ElectricCyan, Routes.DESIGNER_2D, "dash_2d_designer"),
        DashboardModule(strings.designer3D, "Interactive orbit", Icons.Default.ViewInAr, Color(0xFF40C4FF), Routes.VIEWER_3D, "dash_3d_designer"),
        DashboardModule(strings.electricalLayout, "16 symbols & routes", Icons.Default.Bolt, Color(0xFFFFC107), Routes.ELECTRICAL_LAYOUT, "dash_electrical_layout"),
        DashboardModule(strings.wiringCalculator, "SLS / BS 7671", Icons.Default.Calculate, Color(0xFF00E676), Routes.CALCULATORS, "dash_calculators"),
        DashboardModule(strings.materialCalculator, "Editable BoQ", Icons.Default.Inventory2, Color(0xFF7C4DFF), Routes.MATERIALS, "dash_materials"),
        DashboardModule(strings.costEstimator, "Quotes & invoices", Icons.Default.ReceiptLong, Color(0xFFFF7043), Routes.ESTIMATOR, "dash_estimator"),
        DashboardModule(strings.customers, "$customerCount records", Icons.Default.Groups, Color(0xFF26C6DA), Routes.CUSTOMERS, "dash_customers"),
        DashboardModule(strings.pdfReports, "A4 EN / සිංහල", Icons.Default.PictureAsPdf, Color(0xFFEF5350), Routes.PDF_REPORTS, "dash_pdf_reports"),
        DashboardModule(strings.learningCenter, "10 guides + diagrams", Icons.Default.MenuBook, Color(0xFF66BB6A), Routes.LEARNING, "dash_learning"),
        DashboardModule(strings.settings, "Theme, units, lang", Icons.Default.Settings, Color(0xFF90A4AE), Routes.SETTINGS, "dash_settings"),
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Brand Hero Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Box(modifier = Modifier.height(188.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dashboard_hero_1797831478108),
                        contentDescription = "House wiring architectural blueprint",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianBlack.copy(alpha = 0.35f),
                                        ObsidianBlack.copy(alpha = 0.85f),
                                        ObsidianBlack.copy(alpha = 0.96f),
                                    )
                                )
                            )
                    )
                    // Top action pills (Language & Cloud status)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = { onNavigate(Routes.ACCOUNT) },
                            shape = RoundedCornerShape(50),
                            color = ObsidianBlack.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, if (isSignedIn) SafetyGreen.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier.testTag("dashboard_cloud_badge"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (isSignedIn) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                    contentDescription = "Sync status",
                                    tint = if (isSignedIn) SafetyGreen else ElectricBlueBright,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isSignedIn) strings.cloudSynced else strings.offlineReady,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ObsidianBlack.copy(alpha = 0.7f))
                                .testTag("dashboard_language_toggle"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = "Switch language",
                                tint = ElectricBlueBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    // Bottom Branding
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                    ) {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = strings.appSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                        )
                    }
                }
            }
        }

        // Quick Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricPill(strings.activeProjects, projectCount.toString(), ElectricBlue, Modifier.weight(1f))
                MetricPill(strings.totalCustomers, customerCount.toString(), ElectricCyan, Modifier.weight(1f))
                MetricPill(strings.catalogItems, materialCount.toString(), SafetyGreen, Modifier.weight(1f))
            }
        }

        // Active Project Quick Launch Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeProject != null) "ACTIVE PROJECT" else strings.noProjectSelected.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = activeProject?.name ?: strings.selectProjectPrompt,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (activeProject != null) {
                            Text(
                                text = "${activeProject.phaseType.replace("_", " ")} • ${activeProject.supplyVoltage.toInt()}V • ${activeProject.wallHeightFt}ft",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (activeProject != null) onNavigate(Routes.DESIGNER_2D)
                            else onNewProjectClick()
                        },
                        modifier = Modifier.testTag("dashboard_active_project_cta"),
                    ) {
                        Text(if (activeProject != null) "Open 2D" else strings.create)
                    }
                }
            }
        }

        // Announcements (if published by Admin)
        if (announcements.isNotEmpty()) {
            item {
                val ann = announcements.first()
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(ann.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(ann.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        // Module Grid Header
        item {
            SectionHeader(
                title = strings.workspaceModules,
                trailing = if (language == AppLanguage.SI) "සිංහල" else "EN",
            )
        }

        // 2-Column Module Cards
        val rows = modules.chunked(2)
        items(rows.size) { rowIndex ->
            val pair = rows[rowIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { mod ->
                    ModuleCard(
                        module = mod,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (mod.route == "new_project") onNewProjectClick()
                            else onNavigate(mod.route)
                        },
                    )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        // Admin & Account Quick Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = { onNavigate(Routes.ACCOUNT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dash_account_btn"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.CloudDone, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.accountAndSync, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(
                    onClick = { onNavigate(Routes.ADMIN) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dash_admin_btn"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.adminPanel, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Standards Verification Banner
        item {
            SafetyWarningBanner(
                title = strings.safetyBannerTitle,
                body = strings.safetyBannerBody,
            )
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ModuleCard(
    module: DashboardModule,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(module.testTag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(module.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = module.icon,
                    contentDescription = module.title,
                    tint = module.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = module.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = module.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
