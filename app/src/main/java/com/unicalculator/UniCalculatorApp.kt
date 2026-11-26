package com.unicalculator

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unicalculator.core.common.prefs.UniCalculatorPreferences
import com.unicalculator.core.designsystem.component.NeumorphicSlidingBottomBar
import com.unicalculator.core.designsystem.component.NeumorphicTabItem
import com.unicalculator.core.designsystem.modifier.NeumorphicShape
import com.unicalculator.core.designsystem.modifier.neumorphic
import com.unicalculator.core.designsystem.theme.LocalNeumorphicColors
import com.unicalculator.core.designsystem.theme.RupeeEmeraldGreen
import com.unicalculator.core.designsystem.util.rememberAdaptiveWindowInfo
import com.unicalculator.feature.calculator.GSTProScreen
import com.unicalculator.feature.calculator.StandardCalculatorScreen
import com.unicalculator.feature.cashtally.CashTallyScreen
import com.unicalculator.feature.history.HistoryFilter
import com.unicalculator.feature.history.HistoryTapeScreen
import com.unicalculator.feature.tools.BusinessToolsScreen
import kotlinx.coroutines.launch

enum class MainTab(val title: String, val icon: ImageVector) {
    STANDARD("Standard", Icons.Default.Calculate),
    GST_PRO("GST Pro", Icons.Default.ReceiptLong),
    CASH_TALLY("Cash Tally", Icons.Default.CurrencyRupee),
    TOOLS("Tools", Icons.Default.Tune),
    HISTORY("History", Icons.Default.History)
}

@Composable
fun UniCalculatorApp(
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {}
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 5 })
    val coroutineScope = rememberCoroutineScope()
    var historyFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    val colors = LocalNeumorphicColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { UniCalculatorPreferences.getInstance(context) }
    val isProOrTrialActive by prefs.isProOrTrialActive.collectAsState()
    val subscriptionConfig by prefs.subscriptionConfig.collectAsState()
    var showProSubscriptionSheet by remember { mutableStateOf(false) }

    fun isTabLocked(tabIndex: Int): Boolean {
        return when (tabIndex) {
            1 -> !prefs.isFeatureUnlocked(com.unicalculator.core.model.ProFeature.GST_PRO)
            2 -> !prefs.isFeatureUnlocked(com.unicalculator.core.model.ProFeature.CASH_TALLY)
            3 -> !prefs.isFeatureUnlocked(com.unicalculator.core.model.ProFeature.BUSINESS_TOOLS)
            else -> false
        }
    }

    val adaptiveInfo = rememberAdaptiveWindowInfo()

    if (showProSubscriptionSheet) {
        com.unicalculator.core.designsystem.component.NeumorphicSubscriptionSheet(
            onDismiss = { showProSubscriptionSheet = false }
        )
    }

    if (adaptiveInfo.isTwoPaneSupported) {
        // Landscape / Tablet Adaptive Mode with Neumorphic Side Navigation Rail
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            Surface(
                color = colors.background,
                modifier = Modifier
                    .fillMaxHeight()
                    .navigationBarsPadding()
                    .statusBarsPadding()
                    .width(76.dp)
                    .padding(vertical = 4.dp, horizontal = 5.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    MainTab.entries.forEachIndexed { index, tab ->
                        val isSelected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .neumorphic(
                                    shape = if (isSelected) NeumorphicShape.CONCAVE else NeumorphicShape.CONVEX,
                                    cornerRadius = 14.dp,
                                    elevation = if (isSelected) 2.dp else 4.dp,
                                    lightShadowColor = colors.lightHighlight,
                                    darkShadowColor = colors.darkShadow,
                                    backgroundColor = if (isSelected) colors.lcdWellBackground else colors.background
                                )
                                .clickable {
                                    if (isTabLocked(index)) {
                                        showProSubscriptionSheet = true
                                    } else {
                                        if (index == 4 && pagerState.currentPage != 4) {
                                            historyFilter = HistoryFilter.ALL
                                        }
                                        coroutineScope.launch {
                                            pagerState.scrollToPage(index)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title,
                                    tint = if (isSelected) RupeeEmeraldGreen else colors.textSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tab.title,
                                    fontSize = 7.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (isSelected) RupeeEmeraldGreen else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                AppPagerContent(
                    pagerState = pagerState,
                    coroutineScope = coroutineScope,
                    historyFilter = historyFilter,
                    onUpdateHistoryFilter = { historyFilter = it },
                    onToggleTheme = onToggleTheme
                )
            }
        }
    } else {
        // Canonical Phone Scaffold with Sliding Bottom Bar
        Scaffold(
            bottomBar = {
                Surface(
                    color = colors.background,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        val tabs = remember {
                            MainTab.entries.map {
                                NeumorphicTabItem(
                                    title = it.title,
                                    icon = it.icon
                                )
                            }
                        }

                        NeumorphicSlidingBottomBar(
                            tabs = tabs,
                            selectedTab = pagerState.currentPage,
                            fractionalPosition = null,
                            onFractionalDrag = null,
                            onDragEnd = { targetTab ->
                                if (isTabLocked(targetTab)) {
                                    showProSubscriptionSheet = true
                                } else {
                                    if (targetTab == 4 && pagerState.currentPage != 4) {
                                        historyFilter = HistoryFilter.ALL
                                    }
                                    coroutineScope.launch {
                                        pagerState.scrollToPage(targetTab)
                                    }
                                }
                            },
                            onTabSelected = { index ->
                                if (isTabLocked(index)) {
                                    showProSubscriptionSheet = true
                                } else {
                                    if (index == 4 && pagerState.currentPage != 4) {
                                        historyFilter = HistoryFilter.ALL
                                    }
                                    coroutineScope.launch {
                                        pagerState.scrollToPage(index)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .padding(innerPadding)
            ) {
                AppPagerContent(
                    pagerState = pagerState,
                    coroutineScope = coroutineScope,
                    historyFilter = historyFilter,
                    onUpdateHistoryFilter = { historyFilter = it },
                    onToggleTheme = onToggleTheme
                )
            }
        }
    }
}

@Composable
private fun AppPagerContent(
    pagerState: androidx.compose.foundation.pager.PagerState,
    coroutineScope: kotlinx.coroutines.CoroutineScope,
    historyFilter: HistoryFilter,
    onUpdateHistoryFilter: (HistoryFilter) -> Unit,
    onToggleTheme: () -> Unit
) {
    HorizontalPager(
        state = pagerState,
        userScrollEnabled = false,
        modifier = Modifier.fillMaxSize(),
        beyondViewportPageCount = 1
    ) { page ->
        when (page) {
            0 -> StandardCalculatorScreen(
                onNavigateToHistory = {
                    onUpdateHistoryFilter(HistoryFilter.STANDARD)
                    coroutineScope.launch {
                        pagerState.scrollToPage(4)
                    }
                },
                onToggleTheme = onToggleTheme
            )
            1 -> GSTProScreen(
                onNavigateToHistory = {
                    onUpdateHistoryFilter(HistoryFilter.GST_PRO)
                    coroutineScope.launch {
                        pagerState.scrollToPage(4)
                    }
                },
                onToggleTheme = onToggleTheme
            )
            2 -> CashTallyScreen(
                onNavigateToHistory = {
                    onUpdateHistoryFilter(HistoryFilter.CASH_TALLY)
                    coroutineScope.launch {
                        pagerState.scrollToPage(4)
                    }
                },
                onToggleTheme = onToggleTheme
            )
            3 -> BusinessToolsScreen(
                onNavigateToHistory = {
                    onUpdateHistoryFilter(HistoryFilter.TOOLS)
                    coroutineScope.launch {
                        pagerState.scrollToPage(4)
                    }
                },
                onToggleTheme = onToggleTheme,
                onNavigateToGstPro = {
                    coroutineScope.launch {
                        pagerState.scrollToPage(1)
                    }
                }
            )
            4 -> HistoryTapeScreen(initialFilter = historyFilter)
        }
    }
}
