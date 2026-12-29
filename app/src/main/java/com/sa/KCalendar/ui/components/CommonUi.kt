package com.sa.kcalendar.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sa.kcalendar.data.model.RemoteConfig
import com.sa.kcalendar.util.NetworkUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDrawer(
    drawerState: DrawerState,
    scope: CoroutineScope,
    currentRoute: String,
    isKashmiriEnabled: Boolean,
    onToggleKashmiri: (Boolean) -> Unit,
    onNavigate: (String) -> Unit,
    remoteConfig: RemoteConfig?,
    onShowAbout: () -> Unit
) {
    val context = LocalContext.current
    
    ModalDrawerSheet(
        modifier = Modifier.width(280.dp),
        drawerContainerColor = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                    )
                ),
            contentAlignment = Alignment.BottomStart
        ) {
            Text(
                "Koshur Calendar",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        DrawerItem(
            label = "Calendar View",
            icon = Icons.Default.DateRange,
            selected = currentRoute == "calendar",
            onClick = {
                scope.launch { drawerState.close() }
                onNavigate("calendar")
            }
        )
        
        DrawerItem(
            label = "Festivals List",
            icon = Icons.Default.List,
            selected = currentRoute == "festivals",
            onClick = {
                scope.launch { drawerState.close() }
                onNavigate("festivals")
            }
        )
        
        DrawerItem(
            label = "Update & Sync",
            icon = Icons.Default.Refresh,
            selected = currentRoute == "sync",
            onClick = {
                scope.launch { drawerState.close() }
                onNavigate("sync")
            }
        )

        DrawerItem(
            label = "Support Us",
            icon = Icons.Default.Favorite,
            selected = currentRoute == "donate",
            onClick = {
                scope.launch { drawerState.close() }
                onNavigate("donate")
            }
        )

        DrawerItem(
            label = "Feedback",
            icon = Icons.Default.Email,
            selected = currentRoute == "report",
            onClick = {
                scope.launch { drawerState.close() }
                onNavigate("report")
            }
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 20.dp))

        NavigationDrawerItem(
            label = { 
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Kashmiri Dates", modifier = Modifier.weight(1f))
                    Switch(
                        checked = isKashmiriEnabled,
                        onCheckedChange = { onToggleKashmiri(it) },
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            },
            selected = false,
            onClick = { onToggleKashmiri(!isKashmiriEnabled) },
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        DrawerItem(
            label = "About App",
            icon = Icons.Default.Info,
            selected = false,
            onClick = {
                scope.launch { drawerState.close() }
                onShowAbout()
            }
        )
        
        Spacer(modifier = Modifier.weight(1f))

        // Developed by SANA Softs
        val portfolioUrl = remoteConfig?.portfolioUrl ?: "https://sanasofts.salone.workers.dev"
        PortfolioFooter(portfolioUrl)
    }
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
        title = { Text("About Koshur Calendar", fontWeight = FontWeight.Bold) },
        text = { Text("Professional triple-calendar system for the Kashmiri community. Features authoritative Hijri sightings and Saptarishi eras.\n\nDeveloped by SANA Softs.") },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun DrawerItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    NavigationDrawerItem(
        label = { Text(label, fontWeight = FontWeight.Medium) },
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = null) },
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

@Composable
fun PortfolioFooter(url: String = "") {
    val context = LocalContext.current
    val targetUrl = if (url.isNotEmpty()) url else "https://sanasofts.salone.workers.dev"
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clickable {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(context, "Cannot open link", Toast.LENGTH_SHORT).show()
                }
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Developed by ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.outline
        )
        Text(
            text = "SANA Softs",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
fun Switch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, scale: Float = 1f) {
    androidx.compose.material3.Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
    )
}
