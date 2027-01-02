/*
 * Bottom navigation (Logbook, Records, Calculator, Settings), the Add button, back-button
 * handling and the slide-up entry form overlay.
 */
package com.example.mylogbook.ui.navigation

import android.app.Activity
import android.content.SharedPreferences
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mylogbook.ui.components.StartupDialogs
import com.example.mylogbook.ui.screens.calculator.TimeCalculatorScreen
import com.example.mylogbook.ui.screens.entry.FlightEntryScreen
import com.example.mylogbook.ui.screens.logbook.LogbookScreen
import com.example.mylogbook.ui.screens.records.RecordsScreen
import com.example.mylogbook.ui.screens.settings.SettingsScreen
import com.example.mylogbook.viewmodel.FlightLogViewModel
import kotlinx.coroutines.launch

@Composable
fun MainNavigationApp(
    airlineName: String,
    prefs: SharedPreferences,
    currentTheme: String,
    onThemeChange: (String) -> Unit,
    dynamicColor: Boolean = true,
    onDynamicColorChange: (Boolean) -> Unit = {},
    vm: FlightLogViewModel = viewModel()
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val coroutineScope = rememberCoroutineScope()
    // Page changes: a smooth spring without overshoot, so the pages don't bounce past the edge.
    val pageSpec = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    val labelSpec = spring<androidx.compose.ui.unit.IntSize>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)

    var isAddOverlayVisible by remember { mutableStateOf(false) }
    var activeSubTab by remember { mutableStateOf("Entries") }

    val context = LocalContext.current
    var backPressTime by remember { mutableStateOf(0L) }

    // NEW MASTER ROUTER: Handles all back button presses for the entire app!
    BackHandler {
        if (isAddOverlayVisible) {
            // If the form is open, close it!
            isAddOverlayVisible = false
            vm.logsBeingEdited = null
        } else if (pagerState.currentPage != 0) {
            // If on Settings/Calculator, go back to Logbook
            coroutineScope.launch { pagerState.animateScrollToPage(0) }
        } else {
            // If on the Logbook, do the double-tap exit!
            val currentTime = System.currentTimeMillis()
            if (currentTime - backPressTime < 2000) {
                (context as? Activity)?.finish()
            } else {
                Toast.makeText(context, "Press back again to exit", Toast.LENGTH_SHORT).show()
                backPressTime = currentTime
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            // Material 3 Expressive floating toolbar: the four pages plus the Add button.
            // One toolbar that never changes shape: the Add button is always there, and the
            // highlighted page follows the tap straight away (not halfway through the page slide).
            bottomBar = {
                val pages = listOf(
                    Triple("Logbook", Icons.AutoMirrored.Filled.List, 0),
                    Triple("Records", Icons.Default.DateRange, 1),
                    Triple("Calculator", Icons.Default.Calculate, 2),
                    Triple("Settings", Icons.Default.Settings, 3)
                )
                Box(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HorizontalFloatingToolbar(
                        expanded = true,
                        floatingActionButton = {
                            FloatingToolbarDefaults.VibrantFloatingActionButton(onClick = {
                                vm.logsBeingEdited = null
                                isAddOverlayVisible = true
                            }) {
                                Icon(Icons.Default.Add, contentDescription = "Add")
                            }
                        }
                    ) {
                        pages.forEach { (label, icon, page) ->
                            val selected = pagerState.targetPage == page
                            ToggleButton(
                                checked = selected,
                                onCheckedChange = {
                                    if (pagerState.targetPage != page) {
                                        coroutineScope.launch { pagerState.animateScrollToPage(page, animationSpec = pageSpec) }
                                    }
                                },
                                colors = ToggleButtonDefaults.colors(
                                    containerColor = Color.Transparent,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                // Fixed widths: the selected pill is always 124 dp and the others 52 dp, so the
                                // toolbar keeps the same total width and never slides sideways when pages change.
                                modifier = Modifier
                                    .width(buttonWidth(selected))
                                    .semantics { contentDescription = label }
                            ) {
                                Icon(icon, contentDescription = null)
                                // The label slides in smoothly (no bounce) so the toolbar doesn't wobble.
                                AnimatedVisibility(
                                    visible = selected,
                                    enter = expandHorizontally(labelSpec) + fadeIn(),
                                    exit = shrinkHorizontally(labelSpec) + fadeOut()
                                ) {
                                    Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.padding(innerPadding).fillMaxSize(),
                userScrollEnabled = false
            ) { page ->
                when (page) {
                    0 -> LogbookScreen(
                        vm = vm,
                        activeSubTab = activeSubTab,
                        onSubTabChange = { activeSubTab = it },
                        onEditClicked = { isAddOverlayVisible = true }
                    )
                    1 -> RecordsScreen(
                        vm = vm,
                        title = "Training, Health & Documents",
                        allowedTypes = listOf("Training", "Health Card", "Document"),
                        onEditClicked = { isAddOverlayVisible = true }
                    )
                    2 -> TimeCalculatorScreen()
                    3 -> SettingsScreen(
                        prefs = prefs,
                        airlineName = airlineName,
                        currentTheme = currentTheme,
                        onThemeChange = onThemeChange,
                        dynamicColor = dynamicColor,
                        onDynamicColorChange = onDynamicColorChange,
                        vm = vm
                    )
                }
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = isAddOverlayVisible,
            enter = androidx.compose.animation.slideInVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(), initialOffsetY = { it }),
            exit = androidx.compose.animation.slideOutVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(), targetOffsetY = { it }),
            modifier = Modifier.fillMaxSize()
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Box(modifier = Modifier.fillMaxSize().clickable(enabled = false) {}) {
                    FlightEntryScreen(
                        onSaveSuccess = { savedRecordType ->
                            isAddOverlayVisible = false
                            val targetPage = if (savedRecordType in listOf("Training", "Health Card", "Document")) 1 else 0
                            coroutineScope.launch { pagerState.animateScrollToPage(targetPage) }
                        },
                        vm = vm,
                        onClose = {
                            isAddOverlayVisible = false
                            vm.logsBeingEdited = null
                        }
                    )
                }
            }
        }

        StartupDialogs(prefs)
    }
}

/**
 * Width of a toolbar page button: 124 dp when selected, 52 dp otherwise. The selected button grows
 * while the previous one shrinks with the same spring, so the toolbar's total width stays constant.
 */
@Composable
private fun buttonWidth(selected: Boolean): androidx.compose.ui.unit.Dp =
    animateDpAsState(
        targetValue = if (selected) 124.dp else 52.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "toolbarButtonWidth"
    ).value
