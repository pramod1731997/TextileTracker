package com.example.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.theme.LoomFlowTheme

private data class BusinessDestination(val route: String, val label: String, val icon: ImageVector)
private val primaryTabs = listOf(
    BusinessDestination("home","Home",Icons.Default.Home),
    BusinessDestination("beams","Beams",Icons.Default.Layers),
    BusinessDestination("looms","Looms",Icons.Default.Factory),
    BusinessDestination("production","TAKAs",Icons.AutoMirrored.Filled.ReceiptLong),
    BusinessDestination("more","More",Icons.Default.MoreHoriz)
)
private val railTabs = primaryTabs.take(4)+listOf(
    BusinessDestination("activity","Activity",Icons.Default.History),
    BusinessDestination("reports","Reports",Icons.Default.BarChart),
    BusinessDestination("factory_setup","Setup",Icons.Default.Settings)
)

@Composable
fun BusinessMainScreen(viewModel: TextileViewModel = viewModel()) {
    val context = LocalContext.current
    val controller = rememberNavController()
    val backStack by controller.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "home"
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val firstTime by viewModel.isFirstTimeUser.collectAsStateWithLifecycle()
    val colors = LoomFlowTheme.colors

    LaunchedEffect(viewModel,context) {
        viewModel.operationErrors.collect { error ->
            android.widget.Toast.makeText(context,error,android.widget.Toast.LENGTH_LONG).show()
        }
    }

    val go: (String) -> Unit = remember(controller) {
        { destination ->
            controller.navigate(destination) {
                popUpTo(controller.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    val open: (String) -> Unit = remember(controller) {
        { destination -> controller.navigate(destination) }
    }
    val isRoot = route in listOf("home","beams","looms","production","more",
        "activity","reports","factory_setup")
    val activeRoot = when(route){
        "activity","reports","factory_setup" -> "more"
        else -> route
    }

    CompositionLocalProvider(LocalBottomBarClearance provides 16.dp) {
        Scaffold(
            containerColor = colors.background,
            bottomBar = {
                if (!wide && isRoot) {
                    NavigationBar(
                        modifier = Modifier.testTag("business_bottom_nav"),
                        containerColor = colors.surface,
                        tonalElevation = 0.dp
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = activeRoot == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { go(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, fontSize = 11.sp) },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag(
                                    if (selected) "nav_item_selected_" + tab.route
                                    else "nav_item_" + tab.route
                                ),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.primary,
                                    selectedTextColor = colors.primary,
                                    indicatorColor = colors.primaryContainer,
                                    unselectedIconColor = colors.onSurfaceVariant,
                                    unselectedTextColor = colors.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { rootPadding ->
            Row(modifier=Modifier.fillMaxSize().padding(rootPadding)) {
                if (wide) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight()
                            .testTag("business_navigation_rail"),
                        containerColor = colors.surface,
                        header = {
                            Column(
                                modifier=Modifier.padding(vertical=14.dp),
                                horizontalAlignment=Alignment.CenterHorizontally
                            ){
                                Text("TT",fontWeight=FontWeight.Bold,
                                    color=colors.primary,fontSize=20.sp)
                            }
                        }
                    ){
                        railTabs.forEach { tab ->
                            NavigationRailItem(
                                selected=route==tab.route,
                                onClick={go(tab.route)},
                                icon={Icon(tab.icon,contentDescription=tab.label)},
                                label={Text(tab.label,fontSize=11.sp)},
                                colors=NavigationRailItemDefaults.colors(
                                    selectedIconColor=colors.primary,
                                    selectedTextColor=colors.primary,
                                    indicatorColor=colors.primaryContainer
                                )
                            )
                        }
                    }
                }
                NavHost(
                    navController=controller,
                    startDestination="home",
                    modifier=Modifier.weight(1f).fillMaxHeight(),
                    enterTransition={
                        fadeIn(tween(190))+
                            slideInHorizontally(initialOffsetX={it/12},animationSpec=tween(190))
                    },
                    exitTransition={fadeOut(tween(110))},
                    popEnterTransition={fadeIn(tween(160))},
                    popExitTransition={fadeOut(tween(110))}
                ) {
                    composable("home") {
                        BusinessHomePage(viewModel,
                            onBeams={go("beams")},
                            onLooms={go("looms")},
                            onProduction={open("quick_entry")},
                            onActivity={go("activity")},
                            onSetup={go("factory_setup")})
                    }
                    composable("beams") {
                        BusinessBeamsPage(viewModel,onManage={open("edit_beams")})
                    }
                    composable("looms") {
                        BusinessLoomsPage(viewModel,onManage={open("edit_looms")})
                    }
                    composable("production") {
                        BusinessProductionPage(viewModel,
                            onQuickEntry={open("quick_entry")},
                            onFullRegister={open("edit_register")})
                    }
                    composable("more") {
                        BusinessMorePage(
                            onReports={go("reports")},
                            onActivity={go("activity")},
                            onSetup={go("factory_setup")}
                        )
                    }
                    composable("activity") {
                        BusinessActivityPage(viewModel,onFullTrace={open("edit_trace")})
                    }
                    composable("reports") {
                        BusinessReportsPage(viewModel,onFullReports={open("edit_reports")})
                    }
                    composable("factory_setup") {
                        BusinessFactorySetupPage(viewModel,
                            openSection={section->open("settings_editor/"+section)},
                            openPrefixes={open("prefixes")})
                    }
                    composable("quick_entry") {
                        BusinessQuickEntryPage(viewModel,
                            onBack={controller.popBackStack()},
                            onFullRegister={open("edit_register")},
                            onManageLooms={open("edit_looms")})
                    }
                    composable("prefixes") {
                        BusinessPrefixesPage(viewModel,onBack={controller.popBackStack()})
                    }
                    composable("edit_beams") {
                        BusinessAdvancedEditor("Beam operations",onBack={controller.popBackStack()}){
                            BeamManagementScreen(viewModel)
                        }
                    }
                    composable("edit_looms") {
                        BusinessAdvancedEditor("Powerloom operations",onBack={controller.popBackStack()}){
                            PowerloomScreen(viewModel)
                        }
                    }
                    composable("edit_register") {
                        BusinessAdvancedEditor("Full TAKA register",onBack={controller.popBackStack()}){
                            TakaRegisterScreen(viewModel)
                        }
                    }
                    composable("edit_trace") {
                        BusinessAdvancedEditor("Detailed activity",onBack={controller.popBackStack()}){
                            FactoryTraceScreen(viewModel)
                        }
                    }
                    composable("edit_reports") {
                        BusinessAdvancedEditor("All reports & exports",onBack={controller.popBackStack()}){
                            ReportsScreen(viewModel)
                        }
                    }
                    composable("settings_editor/{section}") { entry ->
                        val section = entry.arguments?.getString("section") ?: "MACHINES"
                        BusinessAdvancedEditor("Factory Setup",onBack={controller.popBackStack()}){
                            SettingsScreen(viewModel,initialTab=section)
                        }
                    }
                }
            }
        }
        if (firstTime) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Welcome to Textile Tracker",
                    style=MaterialTheme.typography.titleLarge) },
                text = { Text("Set up your machines, units and beam types before recording production. All data stays on this device.") },
                confirmButton = {
                    Button(onClick={
                        viewModel.completeOnboarding()
                        go("factory_setup")
                    }) { Text("Factory Setup") }
                },
                dismissButton = {
                    TextButton(onClick={viewModel.completeOnboarding()}) { Text("Explore") }
                }
            )
        }
    }
}

@Composable
private fun BusinessAdvancedEditor(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(modifier=Modifier.fillMaxSize().background(LoomFlowTheme.colors.background)) {
        Row(modifier=Modifier.fillMaxWidth()
            .background(LoomFlowTheme.colors.surface)
            .padding(horizontal=8.dp,vertical=2.dp),
            verticalAlignment=Alignment.CenterVertically) {
            TextButton(onClick=onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack,contentDescription=null)
                Spacer(Modifier.width(4.dp))
                Text("Back")
            }
            Spacer(Modifier.width(6.dp))
            Text(title,style=MaterialTheme.typography.titleSmall,
                color=LoomFlowTheme.colors.onSurface,
                fontWeight=FontWeight.Medium)
        }
        HorizontalDivider(color=LoomFlowTheme.colors.outlineVariant)
        Box(modifier=Modifier.weight(1f)){content()}
    }
}
