package com.example.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.theme.LocalBusinessEditorBack

@Composable
fun BusinessMainScreen(viewModel: TextileViewModel = viewModel()) {
    val context = LocalContext.current
    val controller = rememberNavController()
    val backStack by controller.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "home"
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val firstTime by viewModel.isFirstTimeUser.collectAsStateWithLifecycle()
    val colors = LoomFlowTheme.colors
    val animationsEnabled = rememberBusinessAnimationsEnabled()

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

    CompositionLocalProvider(LocalBottomBarClearance provides 0.dp) {
        Scaffold(
            containerColor = colors.background,
            bottomBar = {
                if (!wide && isRoot) {
                    BusinessBottomBar(activeRoot = activeRoot, onNavigate = go)
                }
            }
        ) { rootPadding ->
            Row(modifier=Modifier.fillMaxSize().padding(rootPadding).consumeWindowInsets(rootPadding)) {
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
                        businessRailTabs.forEach { tab ->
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
                        if (animationsEnabled) {
                            fadeIn(tween(180)) + slideInHorizontally(
                                initialOffsetX={ it / 16 }, animationSpec=tween(180)
                            )
                        } else EnterTransition.None
                    },
                    exitTransition={
                        if (animationsEnabled) fadeOut(tween(100)) else ExitTransition.None
                    },
                    popEnterTransition={
                        if (animationsEnabled) fadeIn(tween(150)) else EnterTransition.None
                    },
                    popExitTransition={
                        if (animationsEnabled) fadeOut(tween(100)) else ExitTransition.None
                    }
                ) {
                    composable("home") {
                        BusinessHomePage(viewModel,
                            onBeams={go("beams")},
                            onLooms={go("looms")},
                            onProduction={open("quick_entry")})
                    }
                    composable("beams") {
                        BusinessBeamsPage(viewModel,
                            onManage={open("edit_beams")},
                            onTakaRegister={open("edit_register")})
                    }
                    composable("looms") {
                        BusinessLoomsPage(viewModel,
                            onManage={open("edit_looms")},
                            onTakaRegister={open("edit_register")})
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
                            onSetup={go("factory_setup")},
                            onBackup={open("settings_editor/BACKUP")}
                        )
                    }
                    composable("activity") {
                        BusinessActivityPage(viewModel,onFullTrace={open("edit_trace")})
                    }
                    composable("reports") {
                        BusinessReportsPage(
                            viewModel,
                            onFullReports = { open("edit_reports") },
                            onTakaRegister = { open("edit_register") },
                            onBackup = { open("settings_editor/BACKUP") }
                        )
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
    // Legacy editors already own a real top app bar. Supplying a second
    // header here produced doubled top spacing on Powerlooms & Cuts,
    // TAKA Register, reports, trace and configuration.
    CompositionLocalProvider(LocalBusinessEditorBack provides onBack) {
        Box(modifier = Modifier.fillMaxSize()
            .background(LoomFlowTheme.colors.background)
            .testTag("business_advanced_editor")) {
            content()
        }
    }
}
