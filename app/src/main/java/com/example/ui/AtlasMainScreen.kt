package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.flow.collect

private data class AtlasDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val atlasDestinations = listOf(
    AtlasDestination("dashboard","Floor",Icons.Default.GridView),
    AtlasDestination("beams","Beams",Icons.Default.Layers),
    AtlasDestination("looms","Looms",Icons.Default.Factory),
    AtlasDestination("taka_register","Production",Icons.AutoMirrored.Filled.ReceiptLong),
    AtlasDestination("factory_trace","Trace",Icons.Default.History),
    AtlasDestination("reports","Reports",Icons.Default.BarChart),
    AtlasDestination("settings","Setup",Icons.Default.Settings)
)

/**
 * A NEW navigation shell, unrelated to the previous glass dock or LoomFlow home.
 * The seven destination screens are all new; old complex editors stay accessible
 * as explicit operational subroutes until each transaction flow is migrated.
 */
@Composable
fun AtlasMainScreen(viewModel: TextileViewModel = viewModel()) {
    val context = LocalContext.current
    val controller = rememberNavController()
    val stack by controller.currentBackStackEntryAsState()
    val route = stack?.destination?.route ?: "dashboard"
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val first by viewModel.isFirstTimeUser.collectAsStateWithLifecycle()
    var moreOpen by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel,context) {
        viewModel.operationErrors.collect { message ->
            android.widget.Toast.makeText(context,message,android.widget.Toast.LENGTH_LONG).show()
        }
    }

    val selectTab: (String) -> Unit = remember(controller) {
        { tab ->
            controller.navigate(tab) {
                popUpTo(controller.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    val active = when(route) {
        "atlas_quick","atlas_advanced_register" -> "taka_register"
        "atlas_advanced_beams" -> "beams"
        "atlas_advanced_looms" -> "looms"
        "atlas_advanced_trace" -> "factory_trace"
        "atlas_advanced_reports" -> "reports"
        "atlas_advanced_settings" -> "settings"
        else -> route
    }
    val theme = LoomFlowTheme.colors

    CompositionLocalProvider(LocalBottomBarClearance provides 10.dp) {
        Box(modifier = Modifier.fillMaxSize().background(theme.background)) {
            Row(modifier = Modifier.fillMaxSize()) {
                if(wide) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight().testTag("atlas_navigation_rail"),
                        containerColor = theme.surface,
                        header = {
                            Column(modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("M / A",fontWeight = FontWeight.Black,
                                    color = theme.primary, fontSize = 19.sp)
                                Text("MILL ATLAS",fontFamily = MonoFontFamily,fontSize = 9.sp,
                                    color = theme.onSurfaceVariant)
                            }
                        }
                    ){
                        atlasDestinations.forEach { item ->
                            NavigationRailItem(
                                selected = active == item.route,
                                onClick = { selectTab(item.route) },
                                icon = { Icon(item.icon,contentDescription=item.label) },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor=theme.primary,
                                    selectedTextColor=theme.primary,
                                    indicatorColor=theme.primaryContainer
                                )
                            )
                        }
                    }
                    HorizontalDivider()
                }
                NavHost(
                    navController=controller,
                    startDestination="dashboard",
                    modifier=Modifier.weight(1f).fillMaxHeight()
                        .padding(bottom=if(wide)0.dp else 70.dp)
                ) {
                    composable("dashboard") {
                        AtlasFloorPage(viewModel,
                            onBeams={selectTab("beams")},onLooms={selectTab("looms")},
                            onProduction={selectTab("atlas_quick")},
                            onTrace={selectTab("factory_trace")})
                    }
                    composable("beams") {
                        AtlasBeamsPage(viewModel,onOperations={controller.navigate("atlas_advanced_beams")})
                    }
                    composable("looms") {
                        AtlasLoomsPage(viewModel,onOperations={controller.navigate("atlas_advanced_looms")})
                    }
                    composable("taka_register") {
                        AtlasProductionPage(viewModel,
                            onQuickEntry={controller.navigate("atlas_quick")},
                            onFullRegister={controller.navigate("atlas_advanced_register")})
                    }
                    composable("atlas_quick") {
                        AtlasQuickEntryPage(viewModel,onBack={selectTab("taka_register")},
                            onFullRegister={controller.navigate("atlas_advanced_register")})
                    }
                    composable("factory_trace") {
                        AtlasTracePage(viewModel,onFullTrace={controller.navigate("atlas_advanced_trace")})
                    }
                    composable("reports") {
                        AtlasReportsPage(viewModel,onDetailedReports={controller.navigate("atlas_advanced_reports")})
                    }
                    composable("settings") {
                        AtlasSetupPage(viewModel,onManage={controller.navigate("atlas_advanced_settings")})
                    }
                    composable("atlas_advanced_beams") {
                        AtlasAdvancedPage("Beam operations",onBack={selectTab("beams")}) {
                            BeamManagementScreen(viewModel)
                        }
                    }
                    composable("atlas_advanced_looms") {
                        AtlasAdvancedPage("Loom operations",onBack={selectTab("looms")}) {
                            PowerloomScreen(viewModel)
                        }
                    }
                    composable("atlas_advanced_register") {
                        AtlasAdvancedPage("Full TAKA register",onBack={selectTab("taka_register")}) {
                            TakaRegisterScreen(viewModel)
                        }
                    }
                    composable("atlas_advanced_trace") {
                        AtlasAdvancedPage("Detailed trace",onBack={selectTab("factory_trace")}) {
                            FactoryTraceScreen(viewModel)
                        }
                    }
                    composable("atlas_advanced_reports") {
                        AtlasAdvancedPage("Reports and exports",onBack={selectTab("reports")}) {
                            ReportsScreen(viewModel)
                        }
                    }
                    composable("atlas_advanced_settings") {
                        AtlasAdvancedPage("Factory configuration",onBack={selectTab("settings")}) {
                            SettingsScreen(viewModel)
                        }
                    }
                }
            }

            if(!wide) {
                Surface(
                    modifier=Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .navigationBarsPadding().testTag("bottom_nav_bar"),
                    shape=RoundedCornerShape(0.dp),
                    color=theme.surface,
                    border=BorderStroke(1.dp,theme.outline),
                    shadowElevation=0.dp
                ) {
                    Row(modifier=Modifier.height(69.dp).padding(horizontal=5.dp),
                        verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                        atlasDestinations.take(4).forEach { item ->
                            val selected=active==item.route
                            Column(
                                modifier=Modifier.weight(1f).fillMaxHeight()
                                    .clickable{selectTab(item.route)}
                                    .padding(top=6.dp,bottom=4.dp)
                                    .testTag(if(selected)"nav_item_selected_"+item.route else "nav_item_"+item.route),
                                horizontalAlignment=Alignment.CenterHorizontally,
                                verticalArrangement=Arrangement.SpaceBetween
                            ){
                                Box(
                                    modifier=Modifier.width(38.dp).height(3.dp)
                                        .background(if(selected)theme.primary else theme.surface)
                                )
                                Icon(item.icon,contentDescription=item.label,
                                    tint=if(selected)theme.primary else theme.onSurfaceVariant,
                                    modifier=Modifier.size(21.dp))
                                Text(item.label,fontSize=10.sp,
                                    fontWeight=if(selected)FontWeight.Bold else FontWeight.Medium,
                                    color=if(selected)theme.primary else theme.onSurfaceVariant)
                            }
                        }
                        Box(modifier=Modifier.weight(1f)) {
                            Column(
                                modifier=Modifier.fillMaxWidth().height(69.dp)
                                    .clickable{moreOpen=true}
                                    .padding(top=6.dp,bottom=4.dp).testTag("nav_item_more"),
                                horizontalAlignment=Alignment.CenterHorizontally,
                                verticalArrangement=Arrangement.SpaceBetween
                            ){
                                Box(modifier=Modifier.width(38.dp).height(3.dp)
                                    .background(if(active in listOf("factory_trace","reports","settings"))
                                        theme.primary else theme.surface))
                                Icon(Icons.Default.MoreHoriz,contentDescription="More sections",
                                    tint=theme.onSurfaceVariant,modifier=Modifier.size(22.dp))
                                Text("More",fontSize=10.sp,color=theme.onSurfaceVariant)
                            }
                            DropdownMenu(expanded=moreOpen,onDismissRequest={moreOpen=false}){
                                atlasDestinations.drop(4).forEach{item->
                                    DropdownMenuItem(
                                        text={Text(item.label)},
                                        leadingIcon={Icon(item.icon,contentDescription=null)},
                                        onClick={moreOpen=false;selectTab(item.route)}
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if(first){
                AlertDialog(
                    onDismissRequest={},
                    shape=RoundedCornerShape(5.dp),
                    title={Text("MILL ATLAS / START",fontWeight=FontWeight.Bold)},
                    text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Text("A new control desk for textile production and beam management.")
                        Text("Your data remains local. Configure your mill before entering production.",
                            color=theme.onSurfaceVariant)
                    }},
                    confirmButton={
                        Button(onClick={
                            viewModel.completeOnboarding()
                            selectTab("settings")
                        },shape=RoundedCornerShape(4.dp)){Text("Set up factory")}
                    },
                    dismissButton={
                        TextButton(onClick={viewModel.completeOnboarding()}){Text("Explore app")}
                    }
                )
            }
        }
    }
}

@Composable
private fun AtlasAdvancedPage(
    title:String,
    onBack:()->Unit,
    content:@Composable ()->Unit
){
    Column(modifier=Modifier.fillMaxSize().background(LoomFlowTheme.colors.background)) {
        Row(
            modifier=Modifier.fillMaxWidth()
                .background(LoomFlowTheme.colors.surface)
                .padding(horizontal=10.dp,vertical=5.dp),
            verticalAlignment=Alignment.CenterVertically
        ){
            TextButton(onClick=onBack){
                Icon(Icons.AutoMirrored.Filled.ArrowBack,contentDescription=null)
                Spacer(Modifier.width(5.dp))
                Text("BACK")
            }
            Spacer(Modifier.width(8.dp))
            Text(title.uppercase(),fontFamily=MonoFontFamily,fontSize=11.sp,
                fontWeight=FontWeight.Bold,color=LoomFlowTheme.colors.onSurface)
        }
        HorizontalDivider(color=LoomFlowTheme.colors.outline)
        Box(modifier=Modifier.weight(1f)){content()}
    }
}
