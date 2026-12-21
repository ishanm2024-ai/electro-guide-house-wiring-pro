package com.example.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.LocalAppStrings
import com.example.data.local.MaterialEntity
import com.example.data.remote.onGoogleSignInClicked
import com.example.data.remote.signOutUser
import com.example.ui.components.ElectroTopBar
import com.example.ui.components.SafetyWarningBanner
import com.example.ui.theme.SafetyGreen
import com.google.firebase.auth.FirebaseUser
import java.util.UUID

@Composable
fun AccountScreen(
    currentUser: FirebaseUser?,
    isSyncing: Boolean,
    onPushCloud: () -> Unit,
    onPullCloud: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { ElectroTopBar(strings.accountAndSync, subtitle = "Firebase Spark Free Plan", onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = "User profile",
                            tint = if (currentUser != null) SafetyGreen else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp),
                        )
                        if (currentUser == null) {
                            Text("Offline Mode Active", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "All projects save locally in Room Database without requiring login. Sign in with Google to optionally back up projects to Cloud Firestore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = {
                                    isSigningIn = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isSigningIn = false
                                            onMessage("Signed in with Google.")
                                        },
                                        onAuthError = { msg ->
                                            isSigningIn = false
                                            onMessage(msg)
                                        },
                                        scope = scope,
                                        onAuthCancelled = { isSigningIn = false },
                                    )
                                },
                                enabled = !isSigningIn,
                                modifier = Modifier.fillMaxWidth().testTag("google_sign_in_btn"),
                            ) {
                                if (isSigningIn) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                else Text(strings.signInGoogle)
                            }
                            Text(
                                "Note: Google Sign-In is the provisioned authentication provider in this build. Email/Password login can be added in the Firebase Console.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Text(currentUser.displayName ?: "Authenticated Electrician", style = MaterialTheme.typography.titleLarge)
                            Text(currentUser.email ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            Text("UID: ${currentUser.uid.take(12)}…", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(
                                onClick = {
                                    signOutUser(credentialManager, scope) {
                                        onMessage("Signed out. Local offline projects remain safe.")
                                    }
                                },
                                modifier = Modifier.testTag("sign_out_btn"),
                            ) {
                                Icon(Icons.Default.Logout, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.signOut)
                            }
                        }
                    }
                }
            }

            if (currentUser != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Cloud Firestore Backup (Optional)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Button(onClick = onPushCloud, enabled = !isSyncing, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.CloudUpload, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.syncNow)
                            }
                            OutlinedButton(onClick = onPullCloud, enabled = !isSyncing, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.CloudDownload, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.pullFromCloud)
                            }
                            OutlinedButton(onClick = onRefreshCatalog, enabled = !isSyncing, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Refresh, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Refresh Reference Catalog & Notices")
                            }
                            if (isSyncing) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Syncing with Firestore…", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPanelScreen(
    currentUser: FirebaseUser?,
    isSyncing: Boolean,
    onOpenAccount: () -> Unit,
    onPublishMaterial: (MaterialEntity) -> Unit,
    onPublishAnnouncement: (String, String, String) -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var matName by remember { mutableStateOf("") }
    var matCat by remember { mutableStateOf("Cables & Wires") }
    var matUnit by remember { mutableStateOf("Coil (100m)") }
    var matPrice by remember { mutableStateOf("0") }
    var annTitle by remember { mutableStateOf("") }
    var annMsg by remember { mutableStateOf("") }
    var annSeverity by remember { mutableStateOf("INFO") }

    Scaffold(
        topBar = { ElectroTopBar(strings.adminPanel, subtitle = "Server-Verified Firestore Access", onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SafetyWarningBanner(
                    title = "Zero-Trust Admin Protection",
                    body = strings.adminRestricted,
                )
            }

            if (currentUser == null) {
                item {
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                            Text("Sign in required to access admin endpoints.", style = MaterialTheme.typography.titleMedium)
                            Button(onClick = onOpenAccount) { Text(strings.signInGoogle) }
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Signed in: ${currentUser.email ?: currentUser.uid}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text("Update Reference Material Catalog", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(value = matName, onValueChange = { matName = it }, label = { Text("Material Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = matCat, onValueChange = { matCat = it }, label = { Text("Category") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = matUnit, onValueChange = { matUnit = it }, label = { Text("Unit") }, modifier = Modifier.weight(1f))
                            }
                            OutlinedTextField(value = matPrice, onValueChange = { matPrice = it }, label = { Text("Reference Price (LKR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    if (matName.isNotBlank()) {
                                        onPublishMaterial(
                                            MaterialEntity(
                                                id = "ref_${UUID.randomUUID().toString().take(8)}",
                                                name = matName.trim(),
                                                category = matCat.trim(),
                                                unit = matUnit.trim(),
                                                unitPrice = (matPrice.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                            )
                                        )
                                        matName = ""
                                    }
                                },
                                enabled = !isSyncing,
                            ) { Text("Publish to Cloud Catalog") }
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Publish App Announcement", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = annMsg, onValueChange = { annMsg = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("INFO", "WARNING", "UPDATE").forEach { sev ->
                                    FilterChip(selected = annSeverity == sev, onClick = { annSeverity = sev }, label = { Text(sev) })
                                }
                            }
                            Button(
                                onClick = {
                                    if (annTitle.isNotBlank() && annMsg.isNotBlank()) {
                                        onPublishAnnouncement(annTitle.trim(), annMsg.trim(), annSeverity)
                                        annTitle = ""; annMsg = ""
                                    }
                                },
                                enabled = !isSyncing,
                            ) { Text("Publish Announcement") }
                        }
                    }
                }
            }
        }
    }
}
