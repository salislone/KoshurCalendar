package com.sa.kcalendar.ui.calendar

import android.graphics.BitmapFactory
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sa.kcalendar.R
import com.sa.kcalendar.data.model.FestivalType
import com.sa.kcalendar.util.CalendarConverter
import com.sa.kcalendar.ui.components.AboutDialog
import com.sa.kcalendar.ui.components.AppDrawer
import com.sa.kcalendar.ui.components.PortfolioFooter
import com.sa.kcalendar.util.HijriEngine
import com.sa.kcalendar.util.NetworkUtils
import java.time.LocalDate
import java.util.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onNavigateToHome: () -> Unit,
    onNavigateToFestivals: () -> Unit,
    onNavigateToDonate: () -> Unit,
    onNavigateToReport: () -> Unit,
    onSyncNow: () -> Unit,
    isKashmiriEnabled: Boolean,
    onToggleKashmiri: (Boolean) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showAboutDialog by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawer(
                drawerState = drawerState,
                scope = scope,
                currentRoute = "calendar",
                isKashmiriEnabled = isKashmiriEnabled,
                onToggleKashmiri = onToggleKashmiri,
                onNavigate = { route ->
                    when(route) {
                        "calendar" -> onNavigateToHome()
                        "festivals" -> onNavigateToFestivals()
                        "donate" -> onNavigateToDonate()
                        "sync" -> onSyncNow()
                        "report" -> onNavigateToReport()
                    }
                },
                remoteConfig = uiState.remoteConfig,
                onShowAbout = { showAboutDialog = true }
            )
        },
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            "KOSHUR CALENDAR",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.goToToday() }) {
                            Icon(Icons.Default.DateRange, contentDescription = "Today")
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                // High-Speed Swipe Gesture Handling
                var dragAmountX by remember { mutableStateOf(0f) }
                
                Box(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragCancel = { dragAmountX = 0f },
                                    onDragEnd = {
                                        if (dragAmountX > 50) viewModel.previousMonth()
                                        else if (dragAmountX < -50) viewModel.nextMonth()
                                        dragAmountX = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragAmountX += dragAmount.x
                                    }
                                )
                            }
                    ) {
                        // Header Height adjusted to 135dp
                        MonthSeasonalHeader(
                            monthValue = uiState.currentMonth.monthValue,
                            year = uiState.currentMonth.year,
                            isKashmiriEnabled = isKashmiriEnabled,
                            hijriLabel = uiState.hijriLabel,
                            kashmiriLabel = uiState.kashmiriLabel
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Days Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .padding(vertical = 6.dp)
                        ) {
                            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { day ->
                                Text(
                                    text = day.uppercase(),
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Black,
                                    color = if (day == "Sun") Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Date Grid Area - Scrollable to ensure last row is visible
                        Box(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
                            AnimatedContent(
                                targetState = uiState.days,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(200))
                                },
                                label = "gridTransition"
                            ) { days ->
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(7),
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    userScrollEnabled = true // Crucial for smaller screens
                                ) {
                                    items(days, key = { it.date.toString() }) { day ->
                                        CalendarDayItem(
                                            day = day,
                                            isKashmiriEnabled = isKashmiriEnabled,
                                            onClick = { if (day.isCurrentMonth) viewModel.onDateSelected(day.date) }
                                        )
                                    }
                                }
                            }
                            
                            if (uiState.isLoading) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = Color.Transparent
                                )
                            }
                        }
                    }
                }

                // Compact Footer with working click
                PortfolioFooterSmall(url = uiState.remoteConfig?.portfolioUrl ?: "https://sanasofts.salone.workers.dev")
            }

            // Holiday Detail Dialog
            if (uiState.selectedDate != null && uiState.selectedDateFestivals.isNotEmpty()) {
                AlertDialog(
                    onDismissRequest = { viewModel.onDateSelected(null) },
                    confirmButton = { TextButton(onClick = { viewModel.onDateSelected(null) }) { Text("Close") } },
                    title = {
                        val hDate = try { HijriEngine.getIslamicForGregorian(uiState.selectedDate!!) } catch(e: Exception) { null }
                        val kDate = try { CalendarConverter.toKashmiriDate(uiState.selectedDate!!) } catch(e: Exception) { null }
                        Column {
                            Text("Date: ${uiState.selectedDate}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            if (hDate != null && kDate != null) {
                                Text(
                                    text = "${hDate.day} ${HijriEngine.getMonthName(hDate.month)} | ${kDate.day} ${kDate.monthName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.selectedDateFestivals.distinctBy { it.name }.forEach { festival ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = festival.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (festival.festivalType == FestivalType.ANNEXURE_A) Color.Red else Color(0xFFB71C1C)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(text = festival.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(20.dp)
                )
            }
        }
    }

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
}

@Composable
fun CalendarDayItem(
    day: CalendarDay,
    isKashmiriEnabled: Boolean,
    onClick: () -> Unit
) {
    val isSunday = day.date.dayOfWeek.value == 7
    val isToday = day.isToday
    val isCurrentMonth = day.isCurrentMonth
    val shouldHighlightToday = isToday && isCurrentMonth

    val primaryType = day.festivals.minByOrNull { 
        when(it.festivalType) {
            FestivalType.ANNEXURE_A -> 0
            FestivalType.ANNEXURE_B -> 1
            FestivalType.ANNEXURE_C -> 2
            FestivalType.ANNEXURE_D -> 3
            else -> 4
        }
    }?.festivalType

    val gregorianColor = when {
        shouldHighlightToday -> Color.White
        primaryType == FestivalType.ANNEXURE_A -> if (isCurrentMonth) Color.Red else Color.Red.copy(0.25f)
        (primaryType != null && primaryType != FestivalType.LOCAL) || day.isBankHoliday -> if (isCurrentMonth) Color(0xFFB71C1C) else Color(0xFFB71C1C).copy(0.25f)
        isSunday -> if (isCurrentMonth) Color.Red else Color.Red.copy(0.25f)
        !isCurrentMonth -> MaterialTheme.colorScheme.onSurface.copy(0.15f)
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp) // Compact Height
            .clickable(enabled = isCurrentMonth) { onClick() },
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (shouldHighlightToday) MaterialTheme.colorScheme.primary 
                             else if (isCurrentMonth) MaterialTheme.colorScheme.surface 
                             else Color.Transparent
        ),
        elevation = CardDefaults.cardElevation(if (shouldHighlightToday) 2.dp else 0.dp),
        border = if (isCurrentMonth && !shouldHighlightToday) 
                 androidx.compose.foundation.BorderStroke(0.4.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)) 
                 else null
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.38f)
                    .background(if (shouldHighlightToday) Color.Transparent else if (isCurrentMonth) MaterialTheme.colorScheme.surfaceVariant.copy(0.3f) else Color.Transparent)
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Hijri Label - DIMMED IF NOT CURRENT MONTH
                val hColor = if (shouldHighlightToday) Color.White.copy(0.9f) 
                             else if (isCurrentMonth) Color(0xFF00796B) 
                             else Color(0xFF00796B).copy(0.25f)
                
                Text(
                    text = "${day.hijriDay}${if(day.hijriDay == 1) day.hijriMonthName.take(3) else "h"}", 
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp, fontWeight = FontWeight.Bold), 
                    color = hColor
                )
                // Kashmiri Label - DIMMED IF NOT CURRENT MONTH
                if (isKashmiriEnabled) {
                    val kColor = if (shouldHighlightToday) Color.White.copy(0.9f) 
                                 else if (isCurrentMonth) Color(0xFFD84315) 
                                 else Color(0xFFD84315).copy(0.25f)
                    Text(
                        text = "${day.kashmiriDay}${if(day.kashmiriDay == 1) day.kashmiriMonthName.take(3) else "k"}", 
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp, fontWeight = FontWeight.Bold), 
                        color = kColor
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().weight(0.62f), contentAlignment = Alignment.Center) {
                Text(
                    text = day.date.dayOfMonth.toString(), 
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold), 
                    color = if (shouldHighlightToday) Color.White else gregorianColor
                )
                if (day.festivals.isNotEmpty() || day.isBankHoliday) {
                    Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).size(2.dp).clip(CircleShape).background(if (shouldHighlightToday) Color.White else Color.Red))
                }
            }
        }
    }
}

@Composable
fun MonthSeasonalHeader(monthValue: Int, year: Int, isKashmiriEnabled: Boolean, hijriLabel: String, kashmiriLabel: String) {
    val monthName = when(monthValue) {
        1 -> "January"; 2 -> "February"; 3 -> "March"; 4 -> "April"; 5 -> "May"; 6 -> "June"
        7 -> "July"; 8 -> "August"; 9 -> "September"; 10 -> "October"; 11 -> "November"; 12 -> "December"
        else -> ""
    }

    val resId = remember(monthValue) {
        when(monthValue) {
            1 -> R.drawable.month_1; 2 -> R.drawable.month_2; 3 -> R.drawable.month_3
            4 -> R.drawable.month_4; 5 -> R.drawable.month_5; 6 -> R.drawable.month_6
            7 -> R.drawable.month_7; 8 -> R.drawable.month_8; 9 -> R.drawable.month_9
            10 -> R.drawable.month_10; 11 -> R.drawable.month_11; 12 -> R.drawable.month_12
            else -> 0
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(135.dp) // Moderate Height
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .shadow(4.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
    ) {
        val seasonalColors = remember(monthValue) { getSeasonalColors(monthValue) }
        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(seasonalColors)))

        if (resId != 0) {
            val context = LocalContext.current
            val imageBitmap = remember(resId) {
                try {
                    val options = BitmapFactory.Options().apply { inPreferredConfig = android.graphics.Bitmap.Config.RGB_565 }
                    BitmapFactory.decodeResource(context.resources, resId, options)?.asImageBitmap()
                } catch (e: Throwable) {
                    null
                }
            }
            
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.85f
                )
            }
        }
        
        Box(modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(0.45f)),
                startY = 100f
            )
        ))

        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.Bottom) {
            Text(
                text = "$monthName $year",
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp, shadow = Shadow(Color.Black, blurRadius = 10f)),
                fontWeight = FontWeight.Black,
                color = Color.White
            )
            
            Row(modifier = Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (isKashmiriEnabled) {
                    CompactGlassLabel(tag = "K", text = kashmiriLabel)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                CompactGlassLabel(tag = "H", text = hijriLabel)
            }
        }
    }
}

@Composable
fun CompactGlassLabel(tag: String, text: String) {
    Surface(
        color = Color.Black.copy(alpha = 0.45f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically, 
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(text = tag, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.ExtraBold), color = MaterialTheme.colorScheme.primaryContainer)
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = Color.White)
        }
    }
}

@Composable
fun PortfolioFooterSmall(url: String) {
    val context = LocalContext.current
    val authoritativeUrl = "https://sanasofts.salone.workers.dev"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable {
                if (NetworkUtils.isNetworkAvailable(context)) {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(authoritativeUrl))
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Link Error", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "Offline: Link disabled.", Toast.LENGTH_SHORT).show()
                }
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Developed by ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        Text("SANA Softs", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = MaterialTheme.colorScheme.primary)
    }
}

private fun getSeasonalColors(month: Int): List<Color> {
    return when (month) {
        12, 1, 2 -> listOf(Color(0xFFBBDEFB), Color(0xFF1976D2)) // Winter Blue
        3, 4, 5 -> listOf(Color(0xFFC8E6C9), Color(0xFF388E3C))  // Spring Green
        6, 7, 8 -> listOf(Color(0xFFFFF9C4), Color(0xFFFBC02D))  // Summer Yellow
        else -> listOf(Color(0xFFFFE0B2), Color(0xFFF57C00))      // Autumn Orange
    }
}
