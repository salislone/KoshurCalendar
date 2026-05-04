package com.sa.kcalendar.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sa.kcalendar.data.model.RemoteConfig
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
            icon = Icons.Default.CalendarMonth,
            selected = currentRoute == "calendar",
            onClick = {
                scope.launch { drawerState.close() }
                onNavigate("calendar")
            }
        )
        
        DrawerItem(
            label = "Festivals List",
            icon = Icons.Default.Event,
            selected = currentRoute == "festivals",
            onClick = {
                scope.launch { drawerState.close() }
                onNavigate("festivals")
            }
        )
        
        DrawerItem(
            label = "Update & Sync",
            icon = Icons.Default.CloudSync,
            selected = currentRoute == "sync",
            onClick = {
                scope.launch { drawerState.close() }
                onNavigate("sync")
            }
        )

        DrawerItem(
            label = "Support Us",
            icon = Icons.Default.VolunteerActivism,
            selected = currentRoute == "donate",
            onClick = {
                scope.launch { drawerState.close() }
                onNavigate("donate")
            }
        )

        DrawerItem(
            label = "Feedback",
            icon = Icons.Default.Feedback,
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

        // Developed by SA softs - with clickable SA softs only
        val portfolioUrl = remoteConfig?.portfolioUrl ?: "https://github.com/salone1"
        PortfolioFooter(portfolioUrl)
    }
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } },
        title = { Text("About Koshur Calendar", fontWeight = FontWeight.Bold) },
        text = { Text("Professional triple-calendar system for the Kashmiri community. Features authoritative Hijri sightings and Saptarishi eras.\n\nDeveloped by SA softs.") },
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
fun PortfolioFooter(url: String) {
    val context = LocalContext.current
    val annotatedString = buildAnnotatedString {
        append("Developed by ")
        pushStringAnnotation(tag = "URL", annotation = url)
        withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black)) {
            append("SA softs")
        }
        pop()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        ClickableText(
            text = annotatedString,
            style = MaterialTheme.typography.labelMedium.copy(textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.outline),
            onClick = { offset ->
                annotatedString.getStringAnnotations(tag = "URL", start = offset, end = offset)
                    .firstOrNull()?.let { annotation ->
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(annotation.item))
                        context.startActivity(intent)
                    }
            }
        )
    }
}
