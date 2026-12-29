package com.sa.kcalendar.ui.festivals

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sa.kcalendar.data.model.Festival
import com.sa.kcalendar.data.model.FestivalType
import com.sa.kcalendar.data.model.RemoteConfig
import com.sa.kcalendar.ui.components.AboutDialog
import com.sa.kcalendar.ui.components.AppDrawer
import com.sa.kcalendar.ui.components.PortfolioFooter
import com.sa.kcalendar.util.HijriEngine
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FestivalScreen(
    viewModel: FestivalViewModel,
    onBackClick: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToDonate: () -> Unit,
    onNavigateToReport: () -> Unit,
    onSyncNow: () -> Unit,
    isKashmiriEnabled: Boolean,
    onToggleKashmiri: (Boolean) -> Unit,
    remoteConfig: RemoteConfig?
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
                currentRoute = "festivals",
                isKashmiriEnabled = isKashmiriEnabled,
                onToggleKashmiri = onToggleKashmiri,
                onNavigate = { route ->
                    when(route) {
                        "calendar" -> onNavigateToCalendar()
                        "festivals" -> { /* Current */ }
                        "donate" -> onNavigateToDonate()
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
                    title = { Text("Festival Guide", fontWeight = FontWeight.ExtraBold) },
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
                    .padding(horizontal = 16.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(16.dp)),
                    placeholder = { Text("Search festivals or holidays...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FestivalFilterChip(
                        selected = uiState.selectedType == null,
                        onClick = { viewModel.onTypeSelected(null) },
                        label = "All"
                    )
                    FestivalFilterChip(
                        selected = uiState.selectedType == FestivalType.ANNEXURE_A,
                        onClick = { viewModel.onTypeSelected(FestivalType.ANNEXURE_A) },
                        label = "UT Wide"
                    )
                    FestivalFilterChip(
                        selected = uiState.selectedType == FestivalType.ANNEXURE_B,
                        onClick = { viewModel.onTypeSelected(FestivalType.ANNEXURE_B) },
                        label = "Provincial"
                    )
                    FestivalFilterChip(
                        selected = uiState.selectedType == FestivalType.ANNEXURE_C,
                        onClick = { viewModel.onTypeSelected(FestivalType.ANNEXURE_C) },
                        label = "District"
                    )
                    FestivalFilterChip(
                        selected = uiState.selectedType == FestivalType.ANNEXURE_D,
                        onClick = { viewModel.onTypeSelected(FestivalType.ANNEXURE_D) },
                        label = "Restricted"
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else if (uiState.festivals.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No festivals found.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.outline)
                    }
                } else {
                    val uniqueFestivals = remember(uiState.festivals) {
                        uiState.festivals.distinctBy { it.name + it.gregorianDate }
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uniqueFestivals) { festival ->
                            FestivalItem(festival)
                        }
                    }
                }
                
                PortfolioFooter(url = remoteConfig?.portfolioUrl ?: "https://github.com/salone1")
            }
        }
    }

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
}

@Composable
fun FestivalFilterChip(selected: Boolean, onClick: () -> Unit, label: String) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = Color.White
        )
    )
}

@Composable
fun FestivalItem(festival: Festival) {
    val typeColor = when (festival.festivalType) {
        FestivalType.ANNEXURE_A -> Color.Red // Bright Red
        FestivalType.ANNEXURE_B, FestivalType.ANNEXURE_C, FestivalType.ANNEXURE_D -> Color(0xFFB71C1C) // Low Intensity Red
        FestivalType.LOCAL -> MaterialTheme.colorScheme.secondary
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = festival.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(typeColor.copy(alpha = 0.1f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    val typeLabel = when(festival.festivalType) {
                        FestivalType.ANNEXURE_A -> "UT Wide"
                        FestivalType.ANNEXURE_B -> "Provincial"
                        FestivalType.ANNEXURE_C -> "District"
                        FestivalType.ANNEXURE_D -> "Restricted"
                        FestivalType.LOCAL -> "Local"
                    }
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = typeColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = festival.gregorianDate ?: "Movable",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            
            if (festival.hijriMonth != null && festival.hijriDay != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Hijri: ${festival.hijriDay} ${HijriEngine.getMonthName(festival.hijriMonth)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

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
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = festival.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            )
        }
    }
}
