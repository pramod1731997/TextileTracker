package com.example

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.ui.BusinessCard
import com.example.ui.BusinessBottomBar
import com.example.ui.BusinessPageHeader
import com.example.ui.BusinessLoomMap
import com.example.ui.HomeProductionHero
import com.example.ui.FactoryQuickActions
import com.example.ui.FactoryEditorHeader
import com.example.ui.BusinessWorkspaceTiles
import com.example.ui.AdvancedTakaRegisterRow
import com.example.ui.AdvancedRegisterMetrics
import com.example.ui.RegisterMetric
import com.example.ui.registerUsesWideTable
import com.example.data.Taka
import com.example.ui.WarpingHallOverview
import com.example.ui.warpingHallCounts
import com.example.data.Beam
import com.example.data.Powerloom
import com.example.ui.BusinessInput
import com.example.ui.businessDayRange
import com.example.ui.theme.LoomFlowTheme
import com.example.ui.theme.AtelierTopBar
import com.example.ui.theme.LocalBusinessEditorBack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BusinessEditionUiTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun businessEntryHasReadableLabelAndAcceptsDecimals() {
        var captured = ""
        composeRule.setContent {
            var meters by remember { mutableStateOf("") }
            LoomFlowTheme {
                BusinessCard {
                    BusinessInput("Fabric length (meters)", meters,
                        onChange = { meters = it; captured = it }, decimal = true)
                }
            }
        }
        composeRule.onNodeWithText("Fabric length (meters)").assertExists()
        composeRule.onNode(hasSetTextAction()).performTextInput("195.50")
        composeRule.runOnIdle { assertEquals("195.50", captured) }
    }

    @Test
    fun vividHomeHeroShowsSavedProductionAndRecordsNewTaka() {
        var clicked = 0
        composeRule.setContent {
            LoomFlowTheme {
                HomeProductionHero(
                    produced = 4, meters = 752.5, kilograms = 58.4,
                    today = 1795064400000L, onRecord = { clicked++ }
                )
            }
        }
        composeRule.onNodeWithTag("home_vibrant_hero").assertExists()
        composeRule.onNodeWithText("4").assertExists()
        composeRule.onNodeWithText("TAKAs recorded").assertExists()
        composeRule.onNodeWithTag("home_hero_record").performClick()
        composeRule.runOnIdle { assertEquals(1, clicked) }
    }

    @Test
    fun colorfulQuickActionsPreserveAllThreeDestinations() {
        val actions = mutableListOf<String>()
        composeRule.setContent {
            LoomFlowTheme {
                FactoryQuickActions(
                    onRecord = { actions.add("record") },
                    onBeams = { actions.add("beams") },
                    onLooms = { actions.add("looms") }
                )
            }
        }
        composeRule.onNodeWithTag("home_action_takas").performClick()
        composeRule.onNodeWithTag("home_action_beams").performClick()
        composeRule.onNodeWithTag("home_action_looms").performClick()
        composeRule.runOnIdle {
            assertEquals(listOf("record", "beams", "looms"), actions)
        }
    }

    @Test
    fun moreWorkspacesOfferDirectBackupAccess() {
        var last = ""
        composeRule.setContent {
            LoomFlowTheme {
                BusinessWorkspaceTiles(
                    onReports = { last = "reports" },
                    onActivity = { last = "activity" },
                    onSetup = { last = "setup" },
                    onBackup = { last = "backup" }
                )
            }
        }
        composeRule.onNodeWithTag("more_workspace_tiles").assertExists()
        composeRule.onNodeWithTag("home_action_backup").performClick()
        composeRule.runOnIdle { assertEquals("backup", last) }
    }

    @Test
    fun advancedRegisterUsesReadableMobileRowsAndKeepsEditNavigation() {
        assertTrue(!registerUsesWideTable(393))
        assertTrue(!registerUsesWideTable(699))
        assertTrue(registerUsesWideTable(700))
        var opened = false
        composeRule.setContent {
            LoomFlowTheme {
                androidx.compose.foundation.layout.Column {
                    AdvancedRegisterMetrics(listOf(
                        RegisterMetric("TAKAs", "12", "Recorded cuts", 2),
                        RegisterMetric("Meters", "2,400 m", "Fabric length", 0)
                    ))
                    AdvancedTakaRegisterRow(
                        taka = Taka("T1", "B1", 4, "PRODUCED", 190.0, 12.5),
                        beam = Beam("B1", "1001", "WM1", "Cotton", "ON_LOOM",
                            dateString = "11-2026"),
                        serial = "COT-1004",
                        onOpen = { opened = true }
                    )
                }
            }
        }
        composeRule.onNodeWithTag("advanced_register_metrics").assertExists()
        composeRule.onNodeWithText("COT-1004").assertExists()
        composeRule.onNodeWithTag("taka_badge_T1").performClick()
        composeRule.runOnIdle { assertTrue(opened) }
    }

    @Test
    fun masterEditorsHaveLiveSavedCountsAndReadableContext() {
        composeRule.setContent {
            LoomFlowTheme {
                FactoryEditorHeader(
                    section = "LOOMS", machines = 3, looms = 90,
                    beamTypes = 4, workers = 2, galas = 2
                )
            }
        }
        composeRule.onNodeWithTag("factory_editor_header").assertExists()
        composeRule.onNodeWithText("Powerloom units").assertExists()
        composeRule.onNodeWithText("90").assertExists()
    }

    @Test
    fun phaseOneHeaderShowsContextAndExecutesPrimaryAction() {
        var clicked = false
        composeRule.setContent {
            LoomFlowTheme {
                BusinessPageHeader(
                    title = "TAKA Register",
                    subtitle = "Recorded fabric production",
                    action = "Record",
                    onAction = { clicked = true }
                )
            }
        }
        composeRule.onNodeWithText("FABRIC PRODUCTION").assertExists()
        composeRule.onNodeWithText("TAKA Register").assertExists()
        composeRule.onNodeWithTag("business_header_action").performClick()
        composeRule.runOnIdle { assertTrue(clicked) }
    }

    @Test
    fun bottomDockPreservesFiveRoutesAndSelection() {
        var navigatedTo = ""
        composeRule.setContent {
            var active by remember { mutableStateOf("home") }
            LoomFlowTheme {
                BusinessBottomBar(activeRoot = active) { route ->
                    navigatedTo = route
                    active = route
                }
            }
        }
        composeRule.onNodeWithTag("business_bottom_nav").assertExists()
        composeRule.onNodeWithTag("nav_item_selected_home").assertExists()
        composeRule.onNodeWithTag("nav_item_beams").assertExists()
        composeRule.onNodeWithTag("nav_item_looms").assertExists()
        composeRule.onNodeWithTag("nav_item_production").performClick()
        composeRule.runOnIdle { assertEquals("production", navigatedTo) }
        composeRule.onNodeWithTag("nav_item_selected_production").assertExists()
        composeRule.onNodeWithTag("nav_item_more").assertExists()
    }

    @Test
    fun dockDoesNotRenavigateWhenAlreadySelected() {
        var navigations = 0
        composeRule.setContent {
            var active by remember { mutableStateOf("home") }
            LoomFlowTheme {
                BusinessBottomBar(activeRoot = active) {
                    navigations++
                    active = it
                }
            }
        }
        composeRule.onNodeWithTag("nav_item_selected_home").performClick()
        composeRule.runOnIdle { assertEquals(0, navigations) }
        composeRule.onNodeWithTag("nav_item_beams").performClick()
        composeRule.runOnIdle { assertEquals(1, navigations) }
        composeRule.onNodeWithTag("nav_item_selected_beams").performClick()
        composeRule.runOnIdle { assertEquals(1, navigations) }
    }

    @Test
    fun largeTextDoesNotRemoveNavigationOrHeaderAction() {
        var actionCount = 0
        composeRule.setContent {
            LoomFlowTheme {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1.6f)) {
                    androidx.compose.foundation.layout.Column {
                        BusinessPageHeader(
                            "Powerlooms", "All mounted and available looms in this factory",
                            action = "Register", onAction = { actionCount++ }
                        )
                        BusinessBottomBar(activeRoot = "looms", onNavigate = {})
                    }
                }
            }
        }
        composeRule.onNodeWithTag("business_header_action").performClick()
        composeRule.runOnIdle { assertEquals(1, actionCount) }
        composeRule.onNodeWithTag("nav_item_selected_looms").assertExists()
        composeRule.onNodeWithTag("nav_item_more").assertExists()
    }

    @Test
    fun warpingHallDashboardFiltersByRecordedBeamStatus() {
        val sample = listOf(
            Beam("B1", "1001", "M1", "Cotton", "CREATED", dateString = "11-2026"),
            Beam("B2", "1002", "M1", "Cotton", "WAREHOUSE", dateString = "11-2026")
        )
        var selected = "ALL"
        composeRule.setContent {
            var active by remember { mutableStateOf("ALL") }
            LoomFlowTheme {
                WarpingHallOverview(
                    counts = warpingHallCounts(sample),
                    selectedStatus = active,
                    onStatus = {
                        selected = it
                        active = it
                    }
                )
            }
        }
        composeRule.onNodeWithTag("warping_flow_overview").assertExists()
        composeRule.onNodeWithTag("warping_filter_CREATED").performClick()
        composeRule.runOnIdle { assertEquals("CREATED", selected) }
    }

    @Test
    fun floorMapSupportsConfigurableCountAndFullscreen() {
        val looms = (1..30).map {
            Powerloom("Unit 1-$it", "Unit 1", it.toString())
        }
        composeRule.setContent {
            LoomFlowTheme {
                BusinessLoomMap(
                    looms = looms, beamsById = emptyMap(),
                    remainingCuts = emptyMap(), onManage = {}
                )
            }
        }
        composeRule.onNodeWithTag("loom_map_count_trigger").performClick()
        composeRule.onNodeWithTag("loom_map_count_10").performClick()
        composeRule.onNodeWithTag("loom_map_compact_controls").assertExists()
        composeRule.onNodeWithTag("loom_map_fullscreen").performClick()
        composeRule.onNodeWithTag("loom_map_fullscreen_dialog").assertExists()
        // The expanded register must ignore the compact 10-loom Show limit.
        composeRule.onNodeWithText("All 30 looms · 0 mounted").assertExists()
        composeRule.onNodeWithTag("loom_map_full_register").assertExists()
        composeRule.onNodeWithTag("loom_map_zoom_in").performClick()
        composeRule.onNodeWithTag("loom_map_close_fullscreen").performClick()
        composeRule.onNodeWithTag("loom_map_fullscreen").assertExists()
    }

    @Test
    fun advancedEditorUsesItsOwnToolbarForBackNavigation() {
        composeRule.setContent {
            LoomFlowTheme {
                CompositionLocalProvider(LocalBusinessEditorBack provides {}) {
                    AtelierTopBar(
                        eyebrow = "Weaving Floor",
                        title = "Powerlooms & Cuts"
                    )
                }
            }
        }
        composeRule.onNodeWithText("Powerlooms & Cuts").assertExists()
        composeRule.onNodeWithContentDescription("Back").assertExists()
    }

    @Test
    fun localDayRangeContainsTheSelectedProductionTime() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 18, 14, 25, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val timestamp = cal.timeInMillis
        val bounds = businessDayRange(timestamp)
        assertTrue(bounds.first <= timestamp)
        assertTrue(timestamp < bounds.second)
        assertTrue(bounds.second > bounds.first)
    }

    @Test
    fun adjacentProductionDaysDoNotOverlap() {
        val first = businessDayRange(System.currentTimeMillis())
        val second = businessDayRange(first.second)
        assertEquals(first.second, second.first)
    }
}
