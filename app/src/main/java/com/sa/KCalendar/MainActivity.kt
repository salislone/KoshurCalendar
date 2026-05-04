package com.sa.kcalendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.*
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KoshurCalendarTheme {
                AppNavigation(
                    festivalViewModel = festivalViewModel,
                    calendarViewModel = calendarViewModel
                )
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
