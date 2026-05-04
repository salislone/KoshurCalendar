package com.sa.kcalendar.ui.sync

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sa.kcalendar.data.repository.SyncResult
import com.sa.kcalendar.ui.calendar.CalendarViewModel
import com.sa.kcalendar.ui.components.AboutDialog
import com.sa.kcalendar.ui.components.AppDrawer
import com.sa.kcalendar.ui.components.PortfolioFooter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncScreen(
    viewModel: CalendarViewModel,
    onBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToFestivals: () -> Unit,
    onNavigateToDonate: () -> Unit,
    onNavigateToReport: () -> Unit,
    isKashmiriEnabled: Boolean,
    onToggleKashmiri: (Boolean) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showAboutDialog by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawer(
                drawerState = drawerState,
                scope = scope,
                currentRoute = "sync",
                isKashmiriEnabled = isKashmiriEnabled,
                onToggleKashmiri = onToggleKashmiri,
                onNavigate = { route ->
                    when(route) {
                        "calendar" -> onNavigateToHome()
                        "festivals" -> onNavigateToFestivals()
                        "donate" -> onNavigateToDonate()
                        "sync" -> { /* Current */ }
                        "report" -> onNavigateToReport()
                    }
                },
                remoteConfig = uiState.remoteConfig,
                onShowAbout = { showAboutDialog = true }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Update & Sync", fontWeight = FontWeight.ExtraBold) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    },
                    actions = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = null,
                    modifier = Modifier.size(80.dp),
                    tint = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Authoritative Date Sync",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Hijri and Kashmiri dates rely on lunar sightings and solar transitions. Syncing ensures your calendar remains accurate with real-time sightings.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SyncStep(index = "1", text = "Connect to the internet")
                        SyncStep(index = "2", text = "Tap 'Sync Now' to fetch latest sightings")
                        SyncStep(index = "3", text = "Wait for validation and update")
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Last Update Info
                uiState.remoteConfig?.lastUpdated?.let { lastTime ->
                    Text(
                        text = "Last Successful Update: $lastTime",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Sync Status
                AnimatedVisibility(visible = uiState.syncStatus !is SyncResult.Idle) {
                    SyncResultBox(
                        status = uiState.syncStatus,
                        onMailAdmin = {
                            val error = uiState.syncStatus as? SyncResult.Error
                            val reason = error?.message ?: "Unknown Sync Error"
                            val deviceModel = android.os.Build.MODEL
                            val androidVersion = android.os.Build.VERSION.RELEASE
                            val timestamp = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
                            
                            val subject = "Sync Failure Report: ${timestamp}"
                            val body = """
                                Hi Admin,
                                
                                I encountered a sync failure in Koshur Calendar app.
                                
                                --- Error Details ---
                                Time: $timestamp
                                Error: $reason
                                
                                --- Device Info ---
                                Device: $deviceModel
                                Android: $androidVersion
                                --------------------
                                
                                Please look into this.
                            """.trimIndent()
                            
                            mailAdmin(context, subject, body)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { viewModel.syncNow() },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    enabled = uiState.syncStatus !is SyncResult.Syncing
                ) {
                    if (uiState.syncStatus is SyncResult.Syncing) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Syncing...")
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sync Now", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))
                PortfolioFooter(url = uiState.remoteConfig?.portfolioUrl ?: "https://github.com/salone1")
            }
        }
    }

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
}

@Composable
fun SyncStep(index: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Box(
            modifier = Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(index, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun SyncResultBox(status: SyncResult, onMailAdmin: () -> Unit) {
    val (color, title, message) = when (status) {
        is SyncResult.Success -> Triple(Color(0xFF2E7D32), "Success!", status.info)
        is SyncResult.Error -> Triple(Color(0xFFC62828), "Failed", status.message)
        else -> Triple(MaterialTheme.colorScheme.primary, "Syncing", "Processing...")
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = color)
            
            // Only show message if it's not Success, or keep it short. 
            // The requirement says "dont show the sync name or link to user if sync/update fails or anything just reason"
            Text(message, style = MaterialTheme.typography.bodySmall, color = color.copy(alpha = 0.8f))
            
            if (status is SyncResult.Error) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onMailAdmin,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = color)
                ) {
                    Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Report Error to Admin")
                }
            }
        }
    }
}

fun mailAdmin(context: Context, subject: String, body: String) {
    val uriString = "mailto:lonesalis4@gmail.com" +
            "?subject=${Uri.encode(subject.ifEmpty { "Feedback: Koshur Calendar" })}" +
            "&body=${Uri.encode(body)}"
    
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse(uriString)
    }
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        try {
            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:lonesalis4@gmail.com")))
        } catch (e2: Exception) {}
    }
}
