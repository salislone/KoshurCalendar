package com.sa.kcalendar.ui.calendar

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sa.kcalendar.R
import com.sa.kcalendar.data.model.FestivalType
import com.sa.kcalendar.data.repository.SyncResult
import com.sa.kcalendar.util.CalendarConverter
import com.sa.kcalendar.ui.components.AboutDialog
import com.sa.kcalendar.ui.components.AppDrawer
import com.sa.kcalendar.ui.components.PortfolioFooter
import com.sa.kcalendar.util.HijriEngine
import java.time.LocalDate
import java.time.format.TextStyle as DateTextStyle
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
    var offsetX by remember { mutableStateOf(0f) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showAboutDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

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
                            letterSpacing = 2.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.goToToday() }) {
                            Icon(Icons.Default.Today, contentDescription = "Today")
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
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                if (offsetX > 100) viewModel.previousMonth()
                                else if (offsetX < -100) viewModel.nextMonth()
                                offsetX = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                offsetX += dragAmount.x
                            }
                        )
                    }
            ) {
                MonthSeasonalHeader(
                    month = uiState.currentMonth.monthValue,
                    year = uiState.currentMonth.year,
                    isKashmiriEnabled = isKashmiriEnabled,
                    days = uiState.days
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Days Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        .padding(vertical = 6.dp)
                ) {
                    listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { day ->
                        Text(
                            text = day.uppercase(),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = if (day == "Sun") Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(uiState.days) { day ->
                        CalendarDayItem(
                            day = day,
                            isKashmiriEnabled = isKashmiriEnabled,
                            onClick = { if (day.isCurrentMonth) viewModel.onDateSelected(day.date) }
                        )
                    }
                }

                PortfolioFooter(url = uiState.remoteConfig?.portfolioUrl ?: "https://github.com/salone1")
            }

            // Holiday Detail Dialog
            if (uiState.selectedDate != null && uiState.selectedDateFestivals.isNotEmpty()) {
                AlertDialog(
                    onDismissRequest = { viewModel.onDateSelected(null) },
                    confirmButton = { TextButton(onClick = { viewModel.onDateSelected(null) }) { Text("Close") } },
                    title = {
                        val hDate = HijriEngine.getIslamicForGregorian(uiState.selectedDate!!)
                        val kDate = CalendarConverter.toKashmiriDate(uiState.selectedDate!!)
                        Column {
                            Text("Holiday: ${uiState.selectedDate}", fontWeight = FontWeight.Bold)
                            Text(
                                text = "${hDate.day} ${HijriEngine.getMonthName(hDate.month)} | ${kDate.day} ${kDate.monthName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.selectedDateFestivals.distinctBy { it.name }.forEach { festival ->
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = festival.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = when (festival.festivalType) {
                                                FestivalType.ANNEXURE_A -> Color(0xFFB71C1C) // Deep Red
                                                FestivalType.ANNEXURE_B, FestivalType.ANNEXURE_C, FestivalType.ANNEXURE_D -> Color.Red // Bright Red
                                                else -> MaterialTheme.colorScheme.primary
                                            }
                                        )
                                        val scopeText = when (festival.festivalType) {
                                            FestivalType.ANNEXURE_A -> "UT Wide Public Holiday"
                                            FestivalType.ANNEXURE_B -> "Provincial Public Holiday"
                                            FestivalType.ANNEXURE_C -> "District Specific Holiday"
                                            FestivalType.ANNEXURE_D -> "Restricted Holiday"
                                            FestivalType.LOCAL -> "Local Holiday / Festival"
                                        }
                                        Text(
                                            text = scopeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            fontWeight = FontWeight.Bold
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
    
    // Only highlight TODAY if it's in the current month view
    val shouldHighlightToday = isToday && isCurrentMonth

    val primaryFestivalType = remember(day.festivals) {
        day.festivals.map { it.festivalType }.sortedBy { 
            when(it) {
                FestivalType.ANNEXURE_A -> 0
                FestivalType.ANNEXURE_B -> 1
                FestivalType.ANNEXURE_C -> 2
                FestivalType.ANNEXURE_D -> 3
                else -> 4
            }
        }.firstOrNull()
    }

    val gregorianTextColor = when {
        shouldHighlightToday -> Color.White
        primaryFestivalType == FestivalType.ANNEXURE_A -> Color(0xFFB71C1C) // Deep Red
        primaryFestivalType != null && primaryFestivalType != FestivalType.LOCAL -> Color.Red // Bright Red
        isSunday && isCurrentMonth -> Color.Red
        !isCurrentMonth -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
        else -> MaterialTheme.colorScheme.onSurface
    }

    val fadingAlpha = if (isCurrentMonth) 1f else 0.35f

    Card(
        modifier = Modifier
            .aspectRatio(0.72f)
            .clickable(enabled = isCurrentMonth) { onClick() },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (shouldHighlightToday) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.35f)
                    .background(
                        if (shouldHighlightToday) Color.Transparent 
                        else if (isCurrentMonth) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        else Color.Transparent
                    )
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Hijri
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.graphicsLayer(alpha = fadingAlpha)) {
                    Text(
                        text = day.hijriDay.toString(), 
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp), 
                        color = if (shouldHighlightToday) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF00695C)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = if (day.hijriDay == 1) day.hijriMonthName else "h", 
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (day.hijriDay == 1) 8.sp else 7.sp, 
                            fontWeight = if (day.hijriDay == 1) FontWeight.Bold else FontWeight.Normal
                        ), 
                        color = if (shouldHighlightToday) MaterialTheme.colorScheme.onPrimaryContainer.copy(0.6f) else Color(0xFF00695C).copy(0.6f)
                    )
                }
                
                // Kashmiri
                if (isKashmiriEnabled) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.graphicsLayer(alpha = fadingAlpha)) {
                        Text(day.kashmiriDay.toString(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp), color = if (shouldHighlightToday) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFFBF360C))
                        Text(
                            text = if (day.kashmiriDay == 1) day.kashmiriMonthName.take(3) else "k", 
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (day.kashmiriDay == 1) 8.sp else 7.sp, fontWeight = if (day.kashmiriDay == 1) FontWeight.Bold else FontWeight.Normal), 
                            color = if (shouldHighlightToday) MaterialTheme.colorScheme.onPrimaryContainer.copy(0.6f) else Color(0xFFBF360C).copy(0.6f)
                        )
                    }
                }
            }
            
            Box(modifier = Modifier.fillMaxWidth().weight(0.65f), contentAlignment = Alignment.Center) {
                Text(
                    text = day.date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Black),
                    color = if (shouldHighlightToday) MaterialTheme.colorScheme.onPrimaryContainer else gregorianTextColor
                )
                
                if (day.festivals.isNotEmpty()) {
                    val indicatorColor = when {
                        shouldHighlightToday -> MaterialTheme.colorScheme.onPrimaryContainer
                        primaryFestivalType == FestivalType.ANNEXURE_A -> Color(0xFFB71C1C) // Deep Red
                        primaryFestivalType != null && primaryFestivalType != FestivalType.LOCAL -> Color.Red // Bright Red
                        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .size(if (primaryFestivalType != null && primaryFestivalType != FestivalType.LOCAL) 4.dp else 3.5.dp)
                            .clip(CircleShape)
                            .background(indicatorColor)
                    )
                }
            }
        }
    }
}

@Composable
fun MonthSeasonalHeader(month: Int, year: Int, isKashmiriEnabled: Boolean, days: List<CalendarDay>) {
    val date = LocalDate.of(year, month, 1)
    val context = LocalContext.current
    
    // Calculate Hijri and Kashmiri month ranges for the current display
    val hijriMonths = days.filter { it.isCurrentMonth }.map { HijriEngine.getIslamicForGregorian(it.date).month }.distinct()
    val kashmiriMonths = days.filter { it.isCurrentMonth }.map { CalendarConverter.toKashmiriDate(it.date).monthName }.distinct()
    
    val hijriYear = HijriEngine.getIslamicForGregorian(date).year
    val kashmiriYear = CalendarConverter.toKashmiriDate(date).year

    val hijriText = if (hijriMonths.size > 1) {
        "${HijriEngine.getMonthName(hijriMonths[0])}-${HijriEngine.getMonthName(hijriMonths[1])} $hijriYear"
    } else {
        "${HijriEngine.getMonthName(hijriMonths.firstOrNull() ?: 1)} $hijriYear"
    }

    val kashmiriText = if (kashmiriMonths.size > 1) {
        "${kashmiriMonths[0]}-${kashmiriMonths[1]} $kashmiriYear"
    } else {
        "${kashmiriMonths.firstOrNull() ?: ""} $kashmiriYear"
    }
    
    val imageResName = "month_$month"
    val imageResId = context.resources.getIdentifier(imageResName, "drawable", context.packageName)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(125.dp)
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .shadow(4.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
    ) {
        if (imageResId != 0) {
            Image(painter = painterResource(id = imageResId), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(modifier = Modifier.fillMaxSize().background(brush = Brush.verticalGradient(colors = getSeasonalColors(month))))
        }

        Box(modifier = Modifier.fillMaxSize().background(brush = Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)), startY = 200f)))

        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Bottom) {
            Text(
                text = "${date.month.getDisplayName(DateTextStyle.FULL, Locale.getDefault())} $year",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier.shadow(2.dp)
            )
            
            // Robust Vertical Stack for Month Names
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                // Kashmiri Section
                if (isKashmiriEnabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = kashmiriText,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = Color.Black.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "KASHMIRI ERA",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                
                // Hijri Section
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (isKashmiriEnabled) 2.dp else 0.dp)
                ) {
                    Text(
                        text = hijriText,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = Color.Black.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "HIJRI ISLAMIC",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun getSeasonalColors(month: Int): List<Color> {
    return when (month) {
        12, 1, 2 -> listOf(Color(0xFFB3E5FC), Color(0xFF0277BD))
        3, 4, 5 -> listOf(Color(0xFFC8E6C9), Color(0xFF2E7D32))
        6, 7, 8 -> listOf(Color(0xFFFFF176), Color(0xFFFBC02D))
        9, 10, 11 -> listOf(Color(0xFFFFCC80), Color(0xFFE64A19))
        else -> listOf(Color.Gray, Color.DarkGray)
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
