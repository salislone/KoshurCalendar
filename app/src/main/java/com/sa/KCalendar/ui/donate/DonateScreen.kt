package com.sa.kcalendar.ui.donate

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sa.kcalendar.R
import com.sa.kcalendar.data.model.RemoteConfig
import com.sa.kcalendar.ui.components.AboutDialog
import com.sa.kcalendar.ui.components.AppDrawer
import com.sa.kcalendar.ui.components.PortfolioFooter
import com.sa.kcalendar.util.NetworkUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonateScreen(
    onBackClick: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToFestivals: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToReport: () -> Unit,
    onSyncNow: () -> Unit,
    isKashmiriEnabled: Boolean,
    onToggleKashmiri: (Boolean) -> Unit,
    remoteConfig: RemoteConfig?
) {
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showAboutDialog by remember { mutableStateOf(false) }
    val upiUrl = "upi://pay?pa=salisaminlone@upi&pn=Salis%20Amin%20Lone&cu=INR&mode=02&purpose=00&orgid=189999&sign=3B/VJ+b8JlgVCML80MI3shmqTz2hmBNuBzYGD85wpO2ctPxP7JTPBBAUQDFus8wMOwMezaJ/UZoi3yFZze1rtUOcDMv9+h4K+MMLnI1Ivp4eat9vpWMUcBrO/pLsJMXIfO7Sy1ijz/r4tvKwxIoOA7JjwYqrIY5F+dbIIggyEak="

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawer(
                drawerState = drawerState,
                scope = scope,
                currentRoute = "donate",
                isKashmiriEnabled = isKashmiriEnabled,
                onToggleKashmiri = onToggleKashmiri,
                onNavigate = { route ->
                    when(route) {
                        "calendar" -> onNavigateToCalendar()
                        "festivals" -> onNavigateToFestivals()
                        "donate" -> { /* Current */ }
                        "sync" -> onSyncNow()
                        "report" -> onNavigateToReport()
                    }
                },
                remoteConfig = remoteConfig,
                onShowAbout = { showAboutDialog = true }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Support Us", fontWeight = FontWeight.ExtraBold) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "Your support keeps our heritage alive.",
                    style = MaterialTheme.typography.headlineMedium.copy(lineHeight = 36.sp),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                
                Text(
                    text = "Koshur Calendar is a free community project. If you find it helpful, please consider supporting our development to keep the app ad-free and updated.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ElevatedCard(
                    modifier = Modifier
                        .size(280.dp)
                        .shadow(12.dp, RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.qr_code),
                            contentDescription = "Donation QR Code",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Scan the QR code to donate",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Supports all UPI Apps",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                Button(
                    onClick = { 
                        if (NetworkUtils.isNetworkAvailable(context)) {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUrl))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "No UPI app found", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(context, "Please connect to the internet to donate.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(8.dp, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Donate via UPI App", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                PortfolioFooter(url = remoteConfig?.portfolioUrl ?: "https://github.com/salone1")
            }
        }
    }

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
}
