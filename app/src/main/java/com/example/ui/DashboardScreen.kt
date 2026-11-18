package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Powerloom
import com.example.ui.theme.AtelierCard
import com.example.ui.theme.AtelierCopper
import com.example.ui.theme.AtelierCream
import com.example.ui.theme.AtelierDeepIndigo
import com.example.ui.theme.AtelierEmptyState
import com.example.ui.theme.AtelierTagPill
import com.example.ui.theme.AtelierTopBar
import com.example.ui.theme.ColorOSSuccess
import com.example.ui.theme.ColorOSWarning
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: TextileViewModel,
    onCreateBeamClick: () -> Unit,
    onManageLoomsClick: () -> Unit
) {
    val beams by viewModel.allBeams.collectAsStateWithLifecycle()
    val takas by viewModel.allTakas.collectAsStateWithLifecycle()
    val powerlooms by viewModel.allPowerlooms.collectAsStateWithLifecycle()
    val unitTakaCounts by viewModel.unitTakaCounts.collectAsStateWithLifecycle()
    val loomRemainingTakaCounts by viewModel.loomRemainingTakaCounts.collectAsStateWithLifecycle()

    var selectedLoomForHeatmap by remember { mutableStateOf<Powerloom?>(null) }
    var selectedUnitForHeatmap by remember { mutableStateOf<String?>(null) }
    var inputGalaFilter by remember { mutableStateOf("") }

    var selectedDashboardMonth by remember { mutableStateOf(Calendar.getInstance()) }
    val monthYearFormat = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }

    val isSelectedMonthCurrent = remember(selectedDashboardMonth) {
        val current = Calendar.getInstance()
        selectedDashboardMonth.get(Calendar.YEAR) == current.get(Calendar.YEAR) &&
            selectedDashboardMonth.get(Calendar.MONTH) == current.get(Calendar.MONTH)
    }

    val startMs = remember(selectedDashboardMonth) {
        (selectedDashboardMonth.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val endMs = remember(selectedDashboardMonth) {
        (selectedDashboardMonth.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, 1)
        }.timeInMillis
    }

    val beamsProducedForMonth = beams.count { it.createdTime in startMs until endMs }
    val runningBeamsCount = beams.count { it.status == "ON_LOOM" }
    val utilPercent = if (powerlooms.isNotEmpty()) (runningBeamsCount * 100 / powerlooms.size) else 0

    val completedTakas = takas.filter {
        it.status == "PRODUCED" &&
            it.updateTime != null &&
            it.updateTime in startMs until endMs
    }
    val totalMeters = completedTakas.sumOf { it.meter }
    val totalWeight = completedTakas.sumOf { it.weight }
    val avgWeightPerMeter = if (totalMeters > 0) totalWeight / totalMeters else 0.0

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            AtelierTopBar(
                eyebrow = "LoomFlow Studio",
                title = "Mill Operations"
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 920.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("dashboard_scroll_column"),
                contentPadding = PaddingValues(top = 4.dp, bottom = LocalBottomBarClearance.current),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Editorial Hero Mill Card with Custom Artwork
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_atelier),
                                contentDescription = "Woven Loom Hero Banner",
                                modifier = Modifier
                                    .matchParentSize(),
                                contentScale = ContentScale.Crop
                            )
                            // High-contrast Indigo Atelier Scrim for crisp white typography
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                AtelierDeepIndigo.copy(alpha = 0.94f),
                                                AtelierDeepIndigo.copy(alpha = 0.80f),
                                                AtelierDeepIndigo.copy(alpha = 0.65f)
                                            )
                                        )
                                    )
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = AtelierCopper.copy(alpha = 0.28f),
                                            border = BorderStroke(1.dp, AtelierCopper.copy(alpha = 0.70f))
                                        ) {
                                            Text(
                                                text = "LIVE FLOOR UTILIZATION",
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.sp,
                                                color = AtelierCream,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "$runningBeamsCount/${powerlooms.size}",
                                                fontFamily = DisplayFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 32.sp,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "looms weaving",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = AtelierCream.copy(alpha = 0.88f),
                                                modifier = Modifier.padding(bottom = 6.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                                    ) {
                                        Text(
                                            text = "$utilPercent%",
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { (utilPercent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape),
                                    color = AtelierCopper,
                                    trackColor = Color.White.copy(alpha = 0.22f)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Button(
                                        onClick = onCreateBeamClick,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AtelierCream,
                                            contentColor = AtelierDeepIndigo
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddCircleOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Warping & Beams",
                                            fontFamily = DisplayFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Button(
                                        onClick = onManageLoomsClick,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AtelierCopper,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PrecisionManufacturing,
                                            contentDescription = null,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Manage Looms",
                                            fontFamily = DisplayFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Month Switcher Strip
                item {
                    AtelierCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarToday,
                                            contentDescription = "Calendar",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = monthYearFormat.format(selectedDashboardMonth.time),
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isSelectedMonthCurrent) {
                                        Text(
                                            text = "CURRENT CYCLE",
                                            fontFamily = MonoFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        selectedDashboardMonth = (selectedDashboardMonth.clone() as Calendar).apply {
                                            add(Calendar.MONTH, -1)
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronLeft,
                                        contentDescription = "Previous Month",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        selectedDashboardMonth = (selectedDashboardMonth.clone() as Calendar).apply {
                                            add(Calendar.MONTH, 1)
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "Next Month",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Critical Warp Exhaustion Alert Strip
                item {
                    val criticalLooms = remember(powerlooms, loomRemainingTakaCounts) {
                        powerlooms.filter { loom ->
                            val isActive = loom.activeBeamId != null
                            val remaining = loomRemainingTakaCounts[loom.id] ?: 0
                            isActive && remaining <= 1
                        }.sortedBy { it.loomNumber }
                    }

                    if (criticalLooms.isNotEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("warp_exhaust_alerts"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Warning",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "WARP EXHAUSTION WATCH (${criticalLooms.size})",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.7.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    criticalLooms.forEach { loom ->
                                        val count = loomRemainingTakaCounts[loom.id] ?: 0
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "Loom ${loom.loomNumber}: $count left",
                                                fontFamily = MonoFontFamily,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Bento Telemetry Grid (2x2 clean architectural cards)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BentoMetricCard(
                                title = "BEAMS WARPED",
                                value = "$beamsProducedForMonth",
                                subtitle = "In selected month",
                                icon = Icons.Default.Waves,
                                accentColor = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.weight(1f)
                            )
                            BentoMetricCard(
                                title = "TAKAS WOVEN",
                                value = "${completedTakas.size}",
                                subtitle = "Completed fabric rolls",
                                icon = Icons.Default.Layers,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BentoMetricCard(
                                title = "TOTAL OUTPUT",
                                value = "${totalMeters.toInt()} m",
                                subtitle = "Monthly linear meters",
                                icon = Icons.Default.Straighten,
                                accentColor = ColorOSSuccess,
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f)
                            )
                            BentoMetricCard(
                                title = "FABRIC WEIGHT",
                                value = "${"%.1f".format(totalWeight)} kg",
                                subtitle = "${"%.3f".format(avgWeightPerMeter)} kg/m avg",
                                icon = Icons.Default.Scale,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 5. Smart Loom Dispatch Hub
                item {
                    var selectedTab by remember { mutableStateOf("WARP_ALERTS") }

                    val warpAlertLooms = powerlooms.filter { loom ->
                        loom.activeBeamId != null && (loomRemainingTakaCounts[loom.id] ?: 0) in 1..2
                    }
                    val idleLooms = powerlooms.filter { it.activeBeamId == null }
                    val healthyLooms = powerlooms.filter { loom ->
                        loom.activeBeamId != null && (loomRemainingTakaCounts[loom.id] ?: 0) >= 3
                    }

                    AtelierCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .background(
                                            when {
                                                warpAlertLooms.isNotEmpty() -> MaterialTheme.colorScheme.error
                                                idleLooms.isNotEmpty() -> ColorOSWarning
                                                else -> ColorOSSuccess
                                            },
                                            CircleShape
                                        )
                                )
                                Text(
                                    text = "SMART DISPATCH HUB",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 0.8.sp
                                )
                            }

                            AtelierTagPill(
                                text = "LIVE DIAGNOSTICS",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DispatchTabTile(
                                title = "Warp Alerts",
                                badge = "${warpAlertLooms.size} Low",
                                isSelected = selectedTab == "WARP_ALERTS",
                                selectedBg = MaterialTheme.colorScheme.errorContainer,
                                selectedFg = MaterialTheme.colorScheme.onErrorContainer,
                                badgeColor = if (warpAlertLooms.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = { selectedTab = "WARP_ALERTS" },
                                modifier = Modifier.weight(1f)
                            )
                            DispatchTabTile(
                                title = "Idle Looms",
                                badge = "${idleLooms.size} Idle",
                                isSelected = selectedTab == "IDLE_MACHINES",
                                selectedBg = MaterialTheme.colorScheme.tertiaryContainer,
                                selectedFg = MaterialTheme.colorScheme.onTertiaryContainer,
                                badgeColor = if (idleLooms.isNotEmpty()) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = { selectedTab = "IDLE_MACHINES" },
                                modifier = Modifier.weight(1f)
                            )
                            DispatchTabTile(
                                title = "Healthy",
                                badge = "${healthyLooms.size} Run",
                                isSelected = selectedTab == "ACTIVE_JOBS",
                                selectedBg = MaterialTheme.colorScheme.primaryContainer,
                                selectedFg = MaterialTheme.colorScheme.onPrimaryContainer,
                                badgeColor = ColorOSSuccess,
                                onClick = { selectedTab = "ACTIVE_JOBS" },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val (bannerTitle, bannerBody, bannerTint, bannerIcon) = when (selectedTab) {
                            "WARP_ALERTS" -> {
                                if (warpAlertLooms.isNotEmpty()) {
                                    Quad(
                                        "Warp Knotting Alert",
                                        "${warpAlertLooms.size} active looms have 2 or fewer cuts remaining. Stage replacement Gala beams to avoid downtime.",
                                        MaterialTheme.colorScheme.error,
                                        Icons.Default.Warning
                                    )
                                } else {
                                    Quad(
                                        "All Mounted Beams Safe",
                                        "Every active loom currently has safe remaining cut thresholds.",
                                        ColorOSSuccess,
                                        Icons.Default.CheckCircle
                                    )
                                }
                            }
                            "IDLE_MACHINES" -> {
                                if (idleLooms.isNotEmpty()) {
                                    Quad(
                                        "Standby Loom Capacity",
                                        "${idleLooms.size} powerlooms are waiting without an active beam. Tap below to mount warped beams.",
                                        MaterialTheme.colorScheme.tertiary,
                                        Icons.Default.Info
                                    )
                                } else {
                                    Quad(
                                        "Full Mill Capacity Active",
                                        "All registered powerlooms are currently mounted and weaving.",
                                        ColorOSSuccess,
                                        Icons.Default.CheckCircle
                                    )
                                }
                            }
                            else -> {
                                Quad(
                                    "Operational Health",
                                    "${healthyLooms.size} looms are weaving smoothly with 3+ remaining cuts on mounted beams.",
                                    ColorOSSuccess,
                                    Icons.Default.CheckCircle
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onManageLoomsClick() },
                            shape = RoundedCornerShape(16.dp),
                            color = bannerTint.copy(alpha = 0.09f),
                            border = BorderStroke(1.dp, bannerTint.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = bannerTint.copy(alpha = 0.16f),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = bannerIcon,
                                            contentDescription = null,
                                            tint = bannerTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bannerTitle,
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = bannerBody,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Open Looms",
                                    tint = bannerTint
                                )
                            }
                        }
                    }
                }

                // 6. Plant Unit Workload & Heatmap Matrix
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Plant Unit Floor Matrix",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "TAP FOR HEATMAP",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        if (unitTakaCounts.isEmpty()) {
                            AtelierEmptyState(
                                title = "No Plant Units Yet",
                                subtitle = "Configure your warping machines and powerloom units in Mill Setup to see live floor telemetry.",
                                icon = Icons.Default.PrecisionManufacturing
                            )
                        } else {
                            unitTakaCounts.forEach { (unitId, count) ->
                                val loomsInUnit = powerlooms.filter { it.unitId == unitId }
                                val totalLoomCount = loomsInUnit.size
                                val runningLoomCount = loomsInUnit.count { it.activeBeamId != null }

                                AtelierCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { selectedUnitForHeatmap = unitId }
                                        .testTag("unit_card_$unitId"),
                                    cornerRadius = 22.dp,
                                    contentPadding = PaddingValues(18.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = unitId,
                                                    fontFamily = DisplayFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 18.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.GridOn,
                                                    contentDescription = "Open Heatmap",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "$runningLoomCount / $totalLoomCount looms active",
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (count > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Timeline,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "$count TAKAs Left",
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp,
                                                    color = if (count > 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                    ) {
                                        loomsInUnit.forEach { loom ->
                                            val remainingTaka = loomRemainingTakaCounts[loom.id] ?: 0
                                            val isActive = loom.activeBeamId != null

                                            val tileBg = when {
                                                !isActive -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                                remainingTaka >= 5 -> MaterialTheme.colorScheme.primaryContainer
                                                remainingTaka >= 2 -> MaterialTheme.colorScheme.tertiaryContainer
                                                else -> MaterialTheme.colorScheme.errorContainer
                                            }
                                            val tileFg = when {
                                                !isActive -> MaterialTheme.colorScheme.onSurfaceVariant
                                                remainingTaka >= 5 -> MaterialTheme.colorScheme.onPrimaryContainer
                                                remainingTaka >= 2 -> MaterialTheme.colorScheme.onTertiaryContainer
                                                else -> MaterialTheme.colorScheme.onErrorContainer
                                            }
                                            val dotColor = when {
                                                !isActive -> MaterialTheme.colorScheme.onSurfaceVariant
                                                remainingTaka >= 5 -> MaterialTheme.colorScheme.primary
                                                remainingTaka >= 2 -> MaterialTheme.colorScheme.tertiary
                                                else -> MaterialTheme.colorScheme.error
                                            }

                                            Surface(
                                                modifier = Modifier
                                                    .width(102.dp)
                                                    .height(70.dp),
                                                shape = RoundedCornerShape(14.dp),
                                                color = tileBg,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isActive) dotColor.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant
                                                )
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(dotColor)
                                                        )
                                                        Text(
                                                            text = "#${loom.loomNumber}",
                                                            fontFamily = MonoFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.5.sp,
                                                            color = tileFg,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = if (isActive) "$remainingTaka Cuts" else "OFFLINE",
                                                        fontFamily = MonoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.5.sp,
                                                        color = tileFg,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Today's Ledger & Live Production Feed
                item {
                    val todayStartMs = remember {
                        Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                    }
                    val todayTakas = remember(takas, todayStartMs) {
                        takas.filter {
                            it.status == "PRODUCED" &&
                                it.updateTime != null &&
                                it.updateTime >= todayStartMs
                        }.sortedByDescending { it.updateTime ?: 0L }
                    }
                    val todayMetersSum = remember(todayTakas) { todayTakas.sumOf { it.meter } }
                    val todayTakaCount = remember(todayTakas) { todayTakas.size }
                    val todayWeightSum = remember(todayTakas) { todayTakas.sumOf { it.weight } }
                    val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

                    AtelierCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .background(ColorOSSuccess, CircleShape)
                                )
                                Text(
                                    text = "TODAY'S PRODUCTION FEED",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    letterSpacing = 0.8.sp
                                )
                            }

                            AtelierTagPill(
                                text = "LIVE LEDGER",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("TAKAs CUT", fontFamily = MonoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("$todayTakaCount", fontFamily = DisplayFontFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Box(modifier = Modifier.width(1.dp).height(30.dp).background(MaterialTheme.colorScheme.outline))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("METERS", fontFamily = MonoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("${"%.1f".format(todayMetersSum)} m", fontFamily = DisplayFontFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Box(modifier = Modifier.width(1.dp).height(30.dp).background(MaterialTheme.colorScheme.outline))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("WEIGHT", fontFamily = MonoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("${"%.1f".format(todayWeightSum)} kg", fontFamily = DisplayFontFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (todayTakas.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                    .padding(18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No fabric cuts recorded yet today. Newly registered TAKA rolls appear here in real time.",
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                todayTakas.take(5).forEach { taka ->
                                    val associatedBeam = beams.firstOrNull { it.id == taka.beamId }
                                    val beamNo = associatedBeam?.beamNumber ?: "Unknown"
                                    val formattedTime = taka.updateTime?.let { timeFormatter.format(Date(it)) } ?: "Today"

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Surface(
                                                modifier = Modifier.size(36.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "${taka.cutNumber}",
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = "Taka ${taka.takaNumber ?: taka.id.takeLast(4).uppercase()}",
                                                    fontFamily = DisplayFontFamily,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Beam $beamNo • Cut #${taka.cutNumber}",
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${taka.meter}m • ${taka.weight}kg",
                                                fontFamily = MonoFontFamily,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = formattedTime,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (todayTakas.size > 5) {
                                    Text(
                                        text = "+ ${todayTakas.size - 5} more entries today",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.secondary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Unit Gala Status Heatmap Dialog
            if (selectedUnitForHeatmap != null) {
                val unitId = selectedUnitForHeatmap!!
                val loomsInUnit = powerlooms.filter { it.unitId == unitId }
                    .sortedWith(compareBy { it.loomNumber.toIntOrNull() ?: Int.MAX_VALUE })
                val activeBeamsInUnit = beams.filter { b ->
                    loomsInUnit.any { l -> l.activeBeamId == b.id }
                }
                val uniqueGalas = activeBeamsInUnit.map { it.beamNumber }.distinct().sorted()

                AlertDialog(
                    onDismissRequest = {
                        selectedUnitForHeatmap = null
                        inputGalaFilter = ""
                        selectedLoomForHeatmap = null
                    },
                    shape = RoundedCornerShape(24.dp),
                    title = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GridOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Gala Status Heatmap",
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Unit: $unitId",
                                        fontFamily = MonoFontFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    selectedUnitForHeatmap = null
                                    inputGalaFilter = ""
                                    selectedLoomForHeatmap = null
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Heatmap",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    text = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Filter by specific Gala (Beam No.) or inspect loom state below:",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            var showGalaDropdown by remember { mutableStateOf(false) }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = inputGalaFilter,
                                    onValueChange = {
                                        inputGalaFilter = it
                                        selectedLoomForHeatmap = null
                                    },
                                    label = { Text("Filter Gala (Beam Number)") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    trailingIcon = {
                                        if (uniqueGalas.isNotEmpty()) {
                                            IconButton(onClick = { showGalaDropdown = !showGalaDropdown }) {
                                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Suggestions")
                                            }
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    singleLine = true
                                )

                                DropdownMenu(
                                    expanded = showGalaDropdown,
                                    onDismissRequest = { showGalaDropdown = false },
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All Galas", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                                        onClick = {
                                            inputGalaFilter = ""
                                            showGalaDropdown = false
                                            selectedLoomForHeatmap = null
                                        }
                                    )
                                    uniqueGalas.forEach { galaNum ->
                                        DropdownMenuItem(
                                            text = { Text(galaNum) },
                                            onClick = {
                                                inputGalaFilter = galaNum
                                                showGalaDropdown = false
                                                selectedLoomForHeatmap = null
                                            }
                                        )
                                    }
                                }
                            }

                            val filteredLooms = if (inputGalaFilter.isNotBlank()) {
                                loomsInUnit.filter { loom ->
                                    val activeBeam = beams.firstOrNull { it.id == loom.activeBeamId }
                                    activeBeam?.beamNumber?.contains(inputGalaFilter, ignoreCase = true) == true
                                }
                            } else {
                                loomsInUnit
                            }

                            if (filteredLooms.isEmpty()) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "No active looms running Gala '$inputGalaFilter' inside this plant unit.",
                                        modifier = Modifier.padding(12.dp),
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                val chunkedLoomsInPopup = filteredLooms.chunked(3)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    chunkedLoomsInPopup.forEach { rowLooms ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowLooms.forEach { loom ->
                                                val remainingTaka = loomRemainingTakaCounts[loom.id] ?: 0
                                                val isActive = loom.activeBeamId != null
                                                val activeBeam = beams.firstOrNull { it.id == loom.activeBeamId }

                                                val cellColor = when {
                                                    !isActive -> MaterialTheme.colorScheme.surfaceVariant
                                                    remainingTaka >= 5 -> MaterialTheme.colorScheme.primary
                                                    remainingTaka >= 2 -> ColorOSWarning
                                                    else -> MaterialTheme.colorScheme.error
                                                }
                                                val cellTextColor = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                val isLoomSelected = selectedLoomForHeatmap?.id == loom.id

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1.4f)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(cellColor)
                                                        .border(
                                                            width = if (isLoomSelected) 2.5.dp else 1.dp,
                                                            color = if (isLoomSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                                            shape = RoundedCornerShape(14.dp)
                                                        )
                                                        .clickable {
                                                            selectedLoomForHeatmap = if (isLoomSelected) null else loom
                                                        }
                                                        .padding(6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(
                                                            text = "L-${loom.loomNumber}",
                                                            fontFamily = MonoFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp,
                                                            color = cellTextColor
                                                        )
                                                        Text(
                                                            text = if (isActive) "$remainingTaka Cuts" else "OFFLINE",
                                                            fontFamily = MonoFontFamily,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = cellTextColor.copy(alpha = 0.92f)
                                                        )
                                                        if (isActive && activeBeam != null) {
                                                            Text(
                                                                text = activeBeam.beamNumber,
                                                                fontSize = 10.sp,
                                                                color = cellTextColor.copy(alpha = 0.86f),
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (rowLooms.size < 3) {
                                                repeat(3 - rowLooms.size) {
                                                    Box(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            selectedLoomForHeatmap?.let { loom ->
                                val remainingCuts = loomRemainingTakaCounts[loom.id] ?: 0
                                val isActive = loom.activeBeamId != null
                                val activeBeam = beams.firstOrNull { it.id == loom.activeBeamId }

                                Spacer(modifier = Modifier.height(6.dp))

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("popup_heatmap_detail_panel"),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "LOOM #${loom.loomNumber} REPORT",
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                letterSpacing = 1.sp
                                            )
                                            IconButton(
                                                onClick = { selectedLoomForHeatmap = null },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surface)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Close Details",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Spacer(modifier = Modifier.height(8.dp))

                                        if (isActive && activeBeam != null) {
                                            val totalSpecs = activeBeam.totalCuts.coerceAtLeast(1)
                                            val completedCuts = (totalSpecs - remainingCuts).coerceIn(0, totalSpecs)
                                            val percentComplete = (completedCuts.toFloat() / totalSpecs.toFloat() * 100).toInt()

                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                HeatmapDetailRow("Gala (Beam No)", activeBeam.beamNumber)
                                                HeatmapDetailRow("Fabric Quality", activeBeam.beamType)
                                                HeatmapDetailRow("Yarn Warp Ends", "${activeBeam.ends} threads")
                                                HeatmapDetailRow("Total Managed Cuts", "$totalSpecs Cuts")

                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Gala Cuts Progress",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = "$percentComplete%",
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                LinearProgressIndicator(
                                                    progress = { completedCuts.toFloat() / totalSpecs.toFloat() },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(8.dp)
                                                        .clip(RoundedCornerShape(8.dp)),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "This powerloom is idling. No active warp beam or Gala is installed.",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                selectedUnitForHeatmap = null
                                inputGalaFilter = ""
                                selectedLoomForHeatmap = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Done")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun BentoMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    AtelierCard(
        modifier = modifier.heightIn(min = 112.dp),
        containerColor = containerColor,
        borderColor = accentColor.copy(alpha = 0.25f),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = MonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DispatchTabTile(
    title: String,
    badge: String,
    isSelected: Boolean,
    selectedBg: Color,
    selectedFg: Color,
    badgeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) selectedBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) badgeColor.copy(alpha = 0.4f) else Color.Transparent
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontFamily = DisplayFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) selectedFg else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = badge,
                fontFamily = MonoFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = badgeColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HeatmapDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
