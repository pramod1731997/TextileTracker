package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.collect
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LoomFlowTheme
import com.example.ui.theme.MonoFontFamily

val LocalBottomBarClearance = compositionLocalOf<Dp> { 112.dp }

sealed class Screen(
    val route: String,
    val title: String,
    val shortTitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val filledIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val outlinedIcon: androidx.compose.ui.graphics.vector.ImageVector
) {
    object Dashboard : Screen("dashboard", "Dashboard", "Studio", Icons.Default.Dashboard, Icons.Filled.Home, Icons.Outlined.Home)
    object Beams : Screen("beams", "Beams", "Beams", Icons.Default.Album, Icons.Filled.Layers, Icons.Outlined.Layers)
    object Looms : Screen("looms", "Looms", "Looms", Icons.Default.Factory, Icons.Filled.Factory, Icons.Outlined.Factory)
    object Register : Screen("taka_register", "Register", "Register", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong)
    object Trace : Screen("factory_trace", "Factory Trace", "Trace", Icons.Filled.History, Icons.Filled.History, Icons.Outlined.History)
    object Reports : Screen("reports", "Reports", "Ledger", Icons.Default.BarChart, Icons.Filled.BarChart, Icons.Outlined.BarChart)
    object Settings : Screen("settings", "Settings", "Mill Setup", Icons.Default.Settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun MainScreen(viewModel: TextileViewModel = viewModel()) {
    val context = LocalContext.current
    LaunchedEffect(viewModel, context) {
        viewModel.operationErrors.collect { message ->
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
        }
    }
    val navController = rememberNavController()
    val isFirstTime by viewModel.isFirstTimeUser.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Dashboard.route

    val navigationItems = remember {
        listOf(
            Screen.Dashboard,
            Screen.Beams,
            Screen.Looms,
            Screen.Register,
            Screen.Trace,
            Screen.Reports,
            Screen.Settings
        )
    }
    // Six compact destinations fit small phones; reports/settings remain one tap away.
    val compactNavigationItems = remember(navigationItems) { navigationItems.take(5) }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    val colors = LoomFlowTheme.colors
    val isDark = colors.isDark
    val bgColor = colors.background
    val primaryColor = colors.primary
    val secondaryColor = colors.secondary
    val outlineColor = colors.outline

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .drawWithCache {
                // Cached Woven Atelier Backdrop: build grid Path & ambient radial Brushes once per resize/theme change
                val gridStep = 36.dp.toPx()
                val lineColor = outlineColor.copy(alpha = if (isDark) 0.08f else 0.14f)
                val gridPath = Path().apply {
                    var x = 0f
                    while (x <= size.width) {
                        moveTo(x, 0f)
                        lineTo(x, size.height)
                        x += gridStep
                    }
                    var y = 0f
                    while (y <= size.height) {
                        moveTo(0f, y)
                        lineTo(size.width, y)
                        y += gridStep
                    }
                }
                val topRightCenter = Offset(size.width * 0.92f, size.height * 0.05f)
                val topRightRadius = size.width * 0.85f
                val topRightBrush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (isDark) 0.14f else 0.06f),
                        Color.Transparent
                    ),
                    center = topRightCenter,
                    radius = topRightRadius.coerceAtLeast(1f)
                )
                val bottomLeftCenter = Offset(size.width * 0.08f, size.height * 0.90f)
                val bottomLeftRadius = size.width * 0.75f
                val bottomLeftBrush = Brush.radialGradient(
                    colors = listOf(
                        secondaryColor.copy(alpha = if (isDark) 0.10f else 0.05f),
                        Color.Transparent
                    ),
                    center = bottomLeftCenter,
                    radius = bottomLeftRadius.coerceAtLeast(1f)
                )
                onDrawBehind {
                    drawPath(
                        path = gridPath,
                        color = lineColor,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.75f)
                    )
                    drawCircle(
                        brush = topRightBrush,
                        radius = topRightRadius,
                        center = topRightCenter
                    )
                    drawCircle(
                        brush = bottomLeftBrush,
                        radius = bottomLeftRadius,
                        center = bottomLeftCenter
                    )
                }
            }
    ) {
        val isWideScreen = maxWidth >= 600.dp
        val bottomClearance = if (isWideScreen) 20.dp else 114.dp

        val navigateToTab: (String) -> Unit = remember(navController) {
            { route ->
                if (navController.currentDestination?.route != route) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }

        CompositionLocalProvider(LocalBottomBarClearance provides bottomClearance) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (isWideScreen) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .testTag("bottom_nav_bar"),
                        containerColor = LoomFlowTheme.colors.surface.copy(alpha = 0.96f),
                        header = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_mill_emblem),
                                    contentDescription = "LoomFlow Emblem",
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "LOOMFLOW",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp,
                                    color = LoomFlowTheme.colors.secondary
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.width(44.dp),
                                color = LoomFlowTheme.colors.outlineVariant
                            )
                        }
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        navigationItems.forEach { screen ->
                            val isSelected = currentRoute == screen.route
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = { navigateToTab(screen.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) screen.filledIcon else screen.outlinedIcon,
                                        contentDescription = screen.title,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = screen.shortTitle,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = LoomFlowTheme.colors.onPrimaryContainer,
                                    selectedTextColor = LoomFlowTheme.colors.primary,
                                    indicatorColor = LoomFlowTheme.colors.primaryContainer,
                                    unselectedIconColor = LoomFlowTheme.colors.onSurfaceVariant,
                                    unselectedTextColor = LoomFlowTheme.colors.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(
                                    if (isSelected) "nav_item_selected_${screen.route}" else "nav_item_${screen.route}"
                                )
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Screen.Dashboard.route,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    enterTransition = { fadeIn(animationSpec = tween(180)) },
                    exitTransition = { fadeOut(animationSpec = tween(140)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(180)) },
                    popExitTransition = { fadeOut(animationSpec = tween(140)) }
                ) {
                    composable(Screen.Dashboard.route) {
                        DashboardScreen(
                            viewModel = viewModel,
                            onCreateBeamClick = { navigateToTab(Screen.Beams.route) },
                            onManageLoomsClick = { navigateToTab(Screen.Looms.route) }
                        )
                    }

                    composable(Screen.Beams.route) {
                        BeamManagementScreen(viewModel = viewModel)
                    }

                    composable(Screen.Looms.route) {
                        PowerloomScreen(viewModel = viewModel)
                    }

                    composable(Screen.Register.route) {
                        TakaRegisterScreen(viewModel = viewModel)
                    }

                    composable(Screen.Trace.route) {
                        FactoryTraceScreen(viewModel = viewModel)
                    }

                    composable(Screen.Reports.route) {
                        ReportsScreen(viewModel = viewModel)
                    }

                    composable(Screen.Settings.route) {
                        SettingsScreen(viewModel = viewModel)
                    }
                }
            }
        }

        // Studio Dock Floating Capsule Navigation Bar (Compact / Phone screens)
        if (!isWideScreen) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .testTag("bottom_nav_bar"),
                shape = RoundedCornerShape(30.dp),
                color = LoomFlowTheme.colors.surface.copy(alpha = 0.97f),
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = LoomFlowTheme.colors.outline
                )
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    compactNavigationItems.forEach { screen ->
                        val isSelected = currentRoute == screen.route
                        val pillBg by animateColorAsState(
                            targetValue = if (isSelected) LoomFlowTheme.colors.primary else Color.Transparent,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "navPillBg"
                        )
                        val contentTint by animateColorAsState(
                            targetValue = if (isSelected) LoomFlowTheme.colors.onPrimary else LoomFlowTheme.colors.onSurfaceVariant,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "navContentTint"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(22.dp))
                                .background(pillBg)
                                .clickable { navigateToTab(screen.route) }
                                .padding(vertical = 7.dp, horizontal = 2.dp)
                                .testTag(
                                    if (isSelected) "nav_item_selected_${screen.route}" else "nav_item_${screen.route}"
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) screen.filledIcon else screen.outlinedIcon,
                                contentDescription = screen.title,
                                tint = contentTint,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = screen.shortTitle,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = contentTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val moreSelected = currentRoute == Screen.Reports.route ||
                        currentRoute == Screen.Settings.route
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    if (moreSelected) LoomFlowTheme.colors.primary else Color.Transparent
                                )
                                .clickable { moreMenuExpanded = true }
                                .padding(vertical = 7.dp, horizontal = 2.dp)
                                .testTag(if (moreSelected) "nav_item_selected_more" else "nav_item_more"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreHoriz,
                                contentDescription = "More sections",
                                tint = if (moreSelected) LoomFlowTheme.colors.onPrimary
                                    else LoomFlowTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "More",
                                fontSize = 11.5.sp,
                                fontWeight = if (moreSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (moreSelected) LoomFlowTheme.colors.onPrimary
                                    else LoomFlowTheme.colors.onSurfaceVariant
                            )
                        }
                        DropdownMenu(
                            expanded = moreMenuExpanded,
                            onDismissRequest = { moreMenuExpanded = false }
                        ) {
                            listOf(Screen.Reports, Screen.Settings).forEach { screen ->
                                DropdownMenuItem(
                                    text = { Text(screen.title) },
                                    leadingIcon = {
                                        Icon(screen.outlinedIcon, contentDescription = null)
                                    },
                                    onClick = {
                                        moreMenuExpanded = false
                                        navigateToTab(screen.route)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive First-Time User Tutorial Overlay
        if (isFirstTime) {
            val context = LocalContext.current
            var currentStep by remember { mutableStateOf(0) }
            val steps = remember {
                listOf(
                    TutorialStep(
                        title = "Welcome to LoomFlow!",
                        description = "Your comprehensive powerloom factory management suite. Let's take a 6-step guided walkthrough to configure your factory assets, mount warp beams, record fabric rolls (TAKAs), and instantly view operator payroll ledger summaries!",
                        icon = Icons.Default.Factory,
                        badge = "WELCOME",
                        route = "dashboard"
                    ),
                    TutorialStep(
                        title = "1. Configure Factory Assets",
                        description = "Before weaving, set up your physical assets in Settings: configure Warehouse Locations, define Beam Types (specifying pieces, yarn ends, rate per cut), and add custom fabric Prefixes. Let's pre-populate the database with demo configurations!",
                        icon = Icons.Default.Settings,
                        badge = "ASSETS",
                        route = "settings",
                        actionText = "Auto-Fill Demo Assets",
                        onAction = {
                            viewModel.loadTutorialDemoData()
                            android.widget.Toast.makeText(context, "Demo Assets (Loom Units, Beams, Warp Machines) initialized!", android.widget.Toast.LENGTH_LONG).show()
                        }
                    ),
                    TutorialStep(
                        title = "2. Warping & Beam Management",
                        description = "In the Beams tab, view and manage your Warp Beams. Our newly initialized 'DEMO-B1' beam is currently stored in the Main Warp Warehouse, ready to be sent to the weaving hall or mounted directly onto an active loom!",
                        icon = Icons.Filled.Layers,
                        badge = "BEAMS",
                        route = "beams"
                    ),
                    TutorialStep(
                        title = "3. Active Loom Monitoring",
                        description = "The Looms tab tracks your physical machines. To start weaving fabric, let's programmatically assign (mount) our prepared demo beam onto Powerloom #1 of Unit 1. Click below to mount the beam now!",
                        icon = Icons.Default.Factory,
                        badge = "LOOMS",
                        route = "looms",
                        actionText = "Mount Beam on Loom 1",
                        onAction = {
                            viewModel.mountDemoBeamForTutorial()
                            android.widget.Toast.makeText(context, "Beam DEMO-B1 mounted on Powerloom #1!", android.widget.Toast.LENGTH_LONG).show()
                        }
                    ),
                    TutorialStep(
                        title = "4. Register Fabric TAKA Rolls",
                        description = "As loom operators finish weaving a cut, they register it. Let's record the first finished fabric TAKA roll sequentially for Loom Unit 1-1. This automatically assigns the correct serial sequence 'DEMO-COT-1'!",
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        badge = "TAKA REGISTER",
                        route = "taka_register",
                        actionText = "Register Cut 1 (TAKA)",
                        onAction = {
                            viewModel.registerDemoTakaForTutorial()
                            android.widget.Toast.makeText(context, "TAKA Roll #1 successfully registered under DEMO-COT-1!", android.widget.Toast.LENGTH_LONG).show()
                        }
                    ),
                    TutorialStep(
                        title = "5. Real-Time Payroll Ledger",
                        description = "With the fabric roll registered, the system automatically calculates operator salaries. Ramesh Kumar is instantly credited with the customized piece-rate. Filter by unit, view monthly production weight, or export reports as clean Excel and PDFs!",
                        icon = Icons.Default.BarChart,
                        badge = "PAYROLL & REPORTS",
                        route = "reports"
                    ),
                    TutorialStep(
                        title = "6. Live Factory Dashboard",
                        description = "Back on the Dashboard, view real-time production stats. See your live active loom percentage, remaining cuts on mounted beams, and daily piece-rate summaries updated instantly. You are now fully trained!",
                        icon = Icons.Default.Dashboard,
                        badge = "DASHBOARD",
                        route = "dashboard"
                    )
                )
            }

            LaunchedEffect(currentStep) {
                val targetRoute = steps[currentStep].route
                navController.navigate(targetRoute) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            val scrimInteractionSource = remember { MutableInteractionSource() }
            val stepProgress by animateFloatAsState(
                targetValue = (currentStep + 1f) / steps.size.toFloat(),
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "tutorialProgress"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable(
                        interactionSource = scrimInteractionSource,
                        indication = null
                    ) { /* Block accidental taps to background UI or bottom nav during guided tour */ }
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(
                        start = if (isWideScreen) 96.dp else 16.dp,
                        end = 16.dp,
                        bottom = if (isWideScreen) 24.dp else 110.dp
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                val step = steps[currentStep]

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp)
                        .testTag("onboarding_card"),
                    shape = RoundedCornerShape(24.dp),
                    color = LoomFlowTheme.colors.surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 16.dp,
                    border = BorderStroke(1.dp, LoomFlowTheme.colors.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Editorial Header Row: Emblem + Step Badge + Skip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_mill_emblem),
                                    contentDescription = "LoomFlow Emblem",
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = LoomFlowTheme.colors.primaryContainer,
                                    contentColor = LoomFlowTheme.colors.onPrimaryContainer
                                ) {
                                    Text(
                                        text = "${currentStep + 1}/${steps.size} • ${step.badge}",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            TextButton(
                                onClick = { viewModel.completeOnboarding() },
                                modifier = Modifier.testTag("skip_tutorial_btn")
                            ) {
                                Text(
                                    "Skip tour",
                                    color = LoomFlowTheme.colors.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Thin atelier progress bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(LoomFlowTheme.colors.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(stepProgress)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                LoomFlowTheme.colors.primary,
                                                LoomFlowTheme.colors.secondary
                                            )
                                        )
                                    )
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        color = LoomFlowTheme.colors.primary,
                                        shape = RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = null,
                                    tint = LoomFlowTheme.colors.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = step.title,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = LoomFlowTheme.colors.onSurface
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = step.description,
                                    fontSize = 13.5.sp,
                                    color = LoomFlowTheme.colors.onSurfaceVariant,
                                    lineHeight = 19.sp
                                )
                            }
                        }

                        if (step.actionText != null && step.onAction != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = step.onAction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LoomFlowTheme.colors.secondary,
                                    contentColor = LoomFlowTheme.colors.onSecondary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("tutorial_action_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = step.actionText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                steps.forEachIndexed { index, _ ->
                                    val isSelected = index == currentStep
                                    Box(
                                        modifier = Modifier
                                            .size(if (isSelected) 16.dp else 6.dp, 6.dp)
                                            .background(
                                                color = if (isSelected) LoomFlowTheme.colors.primary else LoomFlowTheme.colors.outline,
                                                shape = RoundedCornerShape(3.dp)
                                            )
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (currentStep > 0) {
                                    FilledTonalIconButton(
                                        onClick = { currentStep-- },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back Step",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (currentStep < steps.lastIndex) {
                                            currentStep++
                                        } else {
                                            viewModel.completeOnboarding()
                                        }
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("next_tutorial_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 18.dp)
                                ) {
                                    Text(
                                        text = if (currentStep == steps.lastIndex) "Get Started" else "Next",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = if (currentStep == steps.lastIndex) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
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

data class TutorialStep(
    val title: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val badge: String,
    val route: String,
    val actionText: String? = null,
    val onAction: (() -> Unit)? = null
)
