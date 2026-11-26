package com.unicalculator.feature.calculator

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import android.content.Intent
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unicalculator.core.database.LocalCalculationHistoryRepository
import com.unicalculator.core.designsystem.component.LCDTapeItem
import com.unicalculator.core.designsystem.component.NeumorphicButton
import com.unicalculator.core.designsystem.component.NeumorphicHapticEngine
import com.unicalculator.core.designsystem.component.NeumorphicIconButton
import com.unicalculator.core.designsystem.component.NeumorphicLCDWell
import com.unicalculator.core.designsystem.component.NeumorphicPlate
import com.unicalculator.core.designsystem.modifier.NeumorphicShape
import com.unicalculator.core.designsystem.theme.DeleteRed
import com.unicalculator.core.designsystem.theme.LocalNeumorphicColors
import com.unicalculator.core.designsystem.theme.OperatorOrange
import com.unicalculator.core.designsystem.theme.RupeeEmeraldGreen
import com.unicalculator.core.designsystem.util.rememberAdaptiveWindowInfo

import androidx.compose.runtime.LaunchedEffect
import com.unicalculator.core.common.prefs.UniCalculatorPreferences

@Composable
fun StandardCalculatorScreen(
    viewModel: StandardCalculatorViewModel = viewModel(),
    onNavigateToHistory: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val colors = LocalNeumorphicColors.current
    val context = LocalContext.current
    val hapticEngine = remember { NeumorphicHapticEngine(context) }
    val historyRepo = remember { LocalCalculationHistoryRepository(context) }
    val prefs = remember { UniCalculatorPreferences.getInstance(context) }
    val showCurrencySymbol by prefs.showCurrencySymbol.collectAsState()
    val numberFormat by prefs.numberFormat.collectAsState()
    val decimalPrecision by prefs.decimalPrecision.collectAsState()
    val wordsLanguage by prefs.wordsLanguage.collectAsState()
    val hapticIntensity by prefs.hapticIntensity.collectAsState()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var isHistoryShadeExpanded by remember { mutableStateOf(false) }

    fun click() = hapticEngine.playKeyClick(hapticIntensity)
    fun tick() = hapticEngine.playOperatorTick(hapticIntensity)

    viewModel.setHistoryRepository(historyRepo)

    LaunchedEffect(showCurrencySymbol, numberFormat, decimalPrecision, wordsLanguage) {
        viewModel.setPreferences(prefs)
    }

    if (showSettingsSheet) {
        StandardSettingsSheet(onDismiss = { showSettingsSheet = false })
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val adaptiveInfo = rememberAdaptiveWindowInfo()
        val isTwoPane = adaptiveInfo.isTwoPaneSupported

        Spacer(modifier = Modifier.height(if (isTwoPane) 2.dp else 6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (isTwoPane) 2.dp else 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "UniCalculator",
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isTwoPane) 18.sp else 19.sp,
                    color = colors.textPrimary,
                    letterSpacing = 0.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.tapeHistory.isNotEmpty()) {
                    NeumorphicIconButton(
                        icon = Icons.Outlined.DeleteSweep,
                        contentDescription = "Clear Calculation Tape",
                        onClick = {
                            tick()
                            viewModel.onClearTape()
                            Toast.makeText(context, "Calculation tape cleared", Toast.LENGTH_SHORT).show()
                        },
                        iconTint = DeleteRed,
                        size = if (isTwoPane) 32.dp else 36.dp,
                        iconSize = if (isTwoPane) 16.dp else 18.dp
                    )
                }

                NeumorphicIconButton(
                    icon = Icons.Outlined.Share,
                    contentDescription = "Share Slip",
                    onClick = {
                        tick()
                        val slip = viewModel.getShareableSlip()
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, slip)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Calculation Slip"))
                    },
                    iconTint = colors.accentEmerald,
                    size = if (isTwoPane) 32.dp else 36.dp,
                    iconSize = if (isTwoPane) 16.dp else 18.dp
                )

                NeumorphicIconButton(
                    icon = Icons.Outlined.DarkMode,
                    contentDescription = "Toggle Theme",
                    onClick = {
                        tick()
                        onToggleTheme?.invoke()
                    },
                    iconTint = colors.textSecondary,
                    size = if (isTwoPane) 32.dp else 36.dp,
                    iconSize = if (isTwoPane) 16.dp else 18.dp
                )

                NeumorphicIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    onClick = {
                        tick()
                        if (onOpenSettings != null) onOpenSettings.invoke() else showSettingsSheet = true
                    },
                    iconTint = colors.textSecondary,
                    size = if (isTwoPane) 32.dp else 36.dp,
                    iconSize = if (isTwoPane) 16.dp else 18.dp
                )
            }
        }

        if (isTwoPane) {
            // Adaptive Two-Pane Layout (Foldables, Tablets, Landscape)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left Pane: Expansive Neumorphic LCD Well
                Box(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                ) {
                    NeumorphicLCDWell(
                        expressionText = state.expression,
                        resultText = state.displayResult,
                        wordsText = state.wordsText,
                        cursorPosition = state.cursorPosition,
                        selectionStart = state.selectionStart,
                        selectionEnd = state.selectionEnd,
                        onSetCursorPosition = { pos ->
                            tick()
                            viewModel.onSetCursorPosition(pos)
                        },
                        tapeHistory = state.tapeHistory.map { LCDTapeItem(it.expression, it.result) },
                        onTapeItemClick = { item ->
                            click()
                            viewModel.onTapeRecall(CalculationTapeItem(item.expression, item.result))
                        },
                        resultColor = colors.accentEmerald,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Right Pane: Ergonomic Keypad Grid
                Box(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                ) {
                    StandardKeypadGrid(
                        viewModel = viewModel,
                        onClick = { click() },
                        onTick = { tick() },
                        isTwoPane = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            // Canonical Vertical Stack (Portrait Phones)
            NeumorphicLCDWell(
                expressionText = state.expression,
                resultText = state.displayResult,
                wordsText = state.wordsText,
                cursorPosition = state.cursorPosition,
                selectionStart = state.selectionStart,
                selectionEnd = state.selectionEnd,
                onSetCursorPosition = { pos ->
                    tick()
                    viewModel.onSetCursorPosition(pos)
                },
                tapeHistory = state.tapeHistory.map { LCDTapeItem(it.expression, it.result) },
                onTapeItemClick = { item ->
                    click()
                    viewModel.onTapeRecall(CalculationTapeItem(item.expression, item.result))
                },
                resultColor = colors.accentEmerald,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            StandardKeypadGrid(
                viewModel = viewModel,
                onClick = { click() },
                onTick = { tick() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.8f)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun StandardKeypadGrid(
    viewModel: StandardCalculatorViewModel,
    onClick: () -> Unit,
    onTick: () -> Unit,
    isTwoPane: Boolean = false,
    modifier: Modifier = Modifier
) {
    val digitFontSize = if (isTwoPane) 20 else 24
    val opFontSize = if (isTwoPane) 22 else 26
    val spacing = if (isTwoPane) 6.dp else 8.dp
    val buttonPadding = if (isTwoPane) 4.dp else 6.dp
    val cornerRadius = if (isTwoPane) 16.dp else 20.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            NeumorphicButton(
                text = "C",
                onClick = { onTick(); viewModel.onClear() },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                isSolidAccent = true,
                backgroundColor = DeleteRed,
                textColor = androidx.compose.ui.graphics.Color.White,
                fontSize = if (isTwoPane) 20 else 24,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
            NeumorphicButton(
                text = "⌫",
                onClick = { onClick(); viewModel.onDelete() },
                onLongClick = { onTick(); viewModel.onClear() },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                textColor = OperatorOrange,
                fontSize = if (isTwoPane) 18 else 22,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
            NeumorphicButton(
                text = "%",
                onClick = { onTick(); viewModel.onPercentage() },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                textColor = OperatorOrange,
                fontSize = if (isTwoPane) 20 else 24,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
            NeumorphicButton(
                text = "÷",
                onClick = { onTick(); viewModel.onOperator("÷") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                textColor = OperatorOrange,
                fontSize = opFontSize,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            NeumorphicButton("7", { onClick(); viewModel.onDigit("7") }, Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton("8", { onClick(); viewModel.onDigit("8") }, Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton("9", { onClick(); viewModel.onDigit("9") }, Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton("×", { onTick(); viewModel.onOperator("×") }, Modifier.weight(1f).fillMaxHeight(), textColor = OperatorOrange, fontSize = opFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            NeumorphicButton("4", { onClick(); viewModel.onDigit("4") }, Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton("5", { onClick(); viewModel.onDigit("5") }, Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton("6", { onClick(); viewModel.onDigit("6") }, Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton("−", { onTick(); viewModel.onOperator("-") }, Modifier.weight(1f).fillMaxHeight(), textColor = OperatorOrange, fontSize = opFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            NeumorphicButton("1", { onClick(); viewModel.onDigit("1") }, Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton("2", { onClick(); viewModel.onDigit("2") }, Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton("3", { onClick(); viewModel.onDigit("3") }, Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton("+", { onTick(); viewModel.onOperator("+") }, Modifier.weight(1f).fillMaxHeight(), textColor = OperatorOrange, fontSize = opFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            NeumorphicButton(
                text = "00",
                onClick = { onClick(); viewModel.onDigit("00") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                fontSize = if (isTwoPane) 18 else 22,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
            NeumorphicButton(
                text = "0",
                onClick = { onClick(); viewModel.onDigit("0") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                fontSize = digitFontSize,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
            NeumorphicButton(".", { onClick(); viewModel.onDigit(".") }, Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(
                text = "=",
                onClick = { onTick(); viewModel.onEquals() },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                isSolidAccent = true,
                backgroundColor = RupeeEmeraldGreen,
                textColor = androidx.compose.ui.graphics.Color.White,
                fontSize = if (isTwoPane) 22 else 28,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
        }
    }
}
