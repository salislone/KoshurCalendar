package com.sa.kcalendar

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.sa.kcalendar.ui.calendar.CalendarScreen
import com.sa.kcalendar.ui.calendar.CalendarViewModel
import com.sa.kcalendar.ui.festivals.FestivalScreen
import com.sa.kcalendar.ui.festivals.FestivalViewModel
import com.sa.kcalendar.ui.donate.DonateScreen
import com.sa.kcalendar.ui.sync.SyncScreen
import com.sa.kcalendar.ui.report.ReportScreen
import com.sa.kcalendar.ui.theme.KoshurCalendarTheme

class MainActivity : ComponentActivity() {
    
    private val app by lazy { application as KoshurCalendarApp }

    private val festivalViewModel: FestivalViewModel by viewModels {
        FestivalViewModel.Factory(app.repository)
    }

    private val calendarViewModel: CalendarViewModel by viewModels {
        CalendarViewModel.Factory(application, app.repository, app.remoteConfigRepository)
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Permission granted
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Removed enableEdgeToEdge() for better compatibility with older devices
        
        checkNotificationPermission()

        setContent {
            KoshurCalendarTheme {
                AppNavigation(
                    festivalViewModel = festivalViewModel,
                    calendarViewModel = calendarViewModel
                )
            }
        }
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
fun AppNavigation(
    festivalViewModel: FestivalViewModel,
    calendarViewModel: CalendarViewModel
) {
    val navController = rememberNavController()
    val calendarUiState by calendarViewModel.uiState.collectAsState()
    
    NavHost(navController = navController, startDestination = "calendar") {
        composable("calendar") {
            CalendarScreen(
                viewModel = calendarViewModel,
                onNavigateToHome = { /* Already at home */ },
                onNavigateToFestivals = { navController.navigate("festivals") },
                onNavigateToDonate = { navController.navigate("donate") },
                onSyncNow = { navController.navigate("sync") },
                onNavigateToReport = { navController.navigate("report") },
                isKashmiriEnabled = calendarUiState.isKashmiriEnabled,
                onToggleKashmiri = { calendarViewModel.toggleKashmiri(it) }
            )
        }
        composable("sync") {
            SyncScreen(
                viewModel = calendarViewModel,
                onBack = { navController.popBackStack() },
                onNavigateToHome = { navController.navigate("calendar") },
                onNavigateToFestivals = { navController.navigate("festivals") },
                onNavigateToDonate = { navController.navigate("donate") },
                onNavigateToReport = { navController.navigate("report") },
                isKashmiriEnabled = calendarUiState.isKashmiriEnabled,
                onToggleKashmiri = { calendarViewModel.toggleKashmiri(it) }
            )
        }
        composable("festivals") {
            FestivalScreen(
                viewModel = festivalViewModel,
                onBackClick = { navController.popBackStack() },
                onNavigateToHome = { navController.navigate("calendar") },
                onNavigateToCalendar = { navController.navigate("calendar") },
                onNavigateToDonate = { navController.navigate("donate") },
                onSyncNow = { navController.navigate("sync") },
                onNavigateToReport = { navController.navigate("report") },
                isKashmiriEnabled = calendarUiState.isKashmiriEnabled,
                onToggleKashmiri = { calendarViewModel.toggleKashmiri(it) },
                remoteConfig = calendarUiState.remoteConfig
            )
        }
        composable("donate") {
            DonateScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToHome = { navController.navigate("calendar") },
                onNavigateToFestivals = { navController.navigate("festivals") },
                onNavigateToCalendar = { navController.navigate("calendar") },
                onSyncNow = { navController.navigate("sync") },
                onNavigateToReport = { navController.navigate("report") },
                isKashmiriEnabled = calendarUiState.isKashmiriEnabled,
                onToggleKashmiri = { calendarViewModel.toggleKashmiri(it) },
                remoteConfig = calendarUiState.remoteConfig
            )
        }
        composable("report") {
            ReportScreen(
                onBack = { navController.popBackStack() },
                onNavigateToHome = { navController.navigate("calendar") },
                onNavigateToFestivals = { navController.navigate("festivals") },
                onNavigateToDonate = { navController.navigate("donate") },
                onSyncNow = { navController.navigate("sync") },
                isKashmiriEnabled = calendarUiState.isKashmiriEnabled,
                onToggleKashmiri = { enabled -> calendarViewModel.toggleKashmiri(enabled) },
                remoteConfig = calendarUiState.remoteConfig
            )
        }
    }
}
