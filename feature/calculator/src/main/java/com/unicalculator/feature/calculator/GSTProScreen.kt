package com.unicalculator.feature.calculator

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unicalculator.core.common.format.IndianVedicFormatter
import com.unicalculator.core.common.prefs.UniCalculatorPreferences
import com.unicalculator.core.database.LocalCalculationHistoryRepository
import com.unicalculator.core.designsystem.component.NeumorphicButton
import com.unicalculator.core.designsystem.component.NeumorphicGstPill
import com.unicalculator.core.designsystem.component.NeumorphicHapticEngine
import com.unicalculator.core.designsystem.component.NeumorphicIconButton
import com.unicalculator.core.designsystem.component.NeumorphicImageButton
import com.unicalculator.core.designsystem.component.NeumorphicPlate
import com.unicalculator.core.designsystem.component.NeumorphicSlideSwitch
import com.unicalculator.core.designsystem.modifier.NeumorphicShape
import com.unicalculator.core.designsystem.modifier.neumorphic
import com.unicalculator.core.designsystem.theme.DeleteRed
import com.unicalculator.core.designsystem.theme.GstSaffronAmber
import com.unicalculator.core.designsystem.theme.LocalNeumorphicColors
import com.unicalculator.core.designsystem.theme.OperatorOrange
import com.unicalculator.core.designsystem.theme.RupeeEmeraldGreen
import com.unicalculator.core.designsystem.theme.withNeonGlow
import com.unicalculator.core.designsystem.util.rememberAdaptiveWindowInfo
import com.unicalculator.core.model.CalculationHistoryItem
import com.unicalculator.core.model.CalculationType

private val SapphireBlue = Color(0xFF2980B9)
private val RoyalIndigo = Color(0xFF34495E)

@Composable
fun GSTProScreen(
    onNavigateToHistory: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    viewModel: GSTProViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val colors = LocalNeumorphicColors.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val hapticEngine = remember { NeumorphicHapticEngine(context) }
    val historyRepo = remember { LocalCalculationHistoryRepository(context) }
    val prefs = remember { UniCalculatorPreferences.getInstance(context) }
    val defaultGstRate by prefs.defaultGstRate.collectAsState()
    val isInterStateDefault by prefs.isInterStateDefault.collectAsState()
    val wordsLanguage by prefs.wordsLanguage.collectAsState()
    val hapticIntensity by prefs.hapticIntensity.collectAsState()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showActionMenu by remember { mutableStateOf(false) }

    fun click() = hapticEngine.playKeyClick(hapticIntensity)
    fun tick() = hapticEngine.playOperatorTick(hapticIntensity)

    LaunchedEffect(defaultGstRate, isInterStateDefault, wordsLanguage) {
        viewModel.setPreferences(prefs)
    }

    val breakdown = state.taxBreakdown
    val netBaseStr = breakdown?.let { IndianVedicFormatter.formatCurrency(it.netBaseAmount) } ?: "₹ 0.00"
    val cgstStr = breakdown?.let { IndianVedicFormatter.formatCurrency(it.cgstAmount) } ?: "₹ 0.00"
    val sgstStr = breakdown?.let { IndianVedicFormatter.formatCurrency(it.sgstAmount) } ?: "₹ 0.00"
    val igstStr = breakdown?.let { IndianVedicFormatter.formatCurrency(it.igstAmount) } ?: "₹ 0.00"
    val totalTaxStr = breakdown?.let { IndianVedicFormatter.formatCurrency(it.totalGstAmount) } ?: "₹ 0.00"
    val grossFinalStr = breakdown?.let { IndianVedicFormatter.formatCurrency(it.grossFinalAmount) } ?: "₹ 0.00"

    val onCopySlip: () -> Unit = {
        val amount = state.amountInput.trim()
        if (amount.isBlank() || amount == "0" || state.taxBreakdown == null) {
            Toast.makeText(context, "Enter an amount first", Toast.LENGTH_SHORT).show()
        } else {
            click()
            clipboardManager.setText(AnnotatedString(viewModel.generateShareableSummary()))
            Toast.makeText(context, "Slip Copied", Toast.LENGTH_SHORT).show()
        }
    }

    val onShareSlip: () -> Unit = {
        val amount = state.amountInput.trim()
        if (amount.isBlank() || amount == "0" || state.taxBreakdown == null) {
            Toast.makeText(context, "Enter an amount first", Toast.LENGTH_SHORT).show()
        } else {
            click()
            val summary = viewModel.generateShareableSummary()
            val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, summary)
                type = "text/plain"
            }
            context.startActivity(Intent.createChooser(sendIntent, "Share GST Calculation"))
        }
    }

    val onSaveSlip: () -> Unit = {
        val amount = state.amountInput.trim()
        if (amount.isBlank() || amount == "0" || state.taxBreakdown == null) {
            Toast.makeText(context, "Enter an amount first", Toast.LENGTH_SHORT).show()
        } else {
            click()
            val resultVal = if (state.isReverseGst) netBaseStr else grossFinalStr
            val expr = "${state.amountInput} ${if (state.isReverseGst) "−" else "+"} ${state.selectedGstRate}% GST"
            historyRepo.insert(
                CalculationHistoryItem(
                    type = if (state.isReverseGst) CalculationType.GST_REVERSE else CalculationType.GST_FORWARD,
                    formulaExpression = expr,
                    primaryResult = resultVal,
                    netBaseAmount = netBaseStr,
                    totalTaxAmount = totalTaxStr,
                    cgstAmount = cgstStr,
                    sgstAmount = sgstStr,
                    igstAmount = igstStr
                )
            )
            Toast.makeText(context, "Saved to History", Toast.LENGTH_SHORT).show()
        }
    }

    if (showSettingsSheet) {
        GSTProSettingsSheet(onDismiss = { showSettingsSheet = false })
    }

    val adaptiveInfo = rememberAdaptiveWindowInfo()
    val isTwoPane = adaptiveInfo.isTwoPaneSupported

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = if (isTwoPane) 8.dp else 6.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (isTwoPane) Arrangement.spacedBy(6.dp) else Arrangement.SpaceBetween
    ) {
        // 0. Top App Bar: Screen Title (Left) + 3D Action / History / Theme / Settings Buttons (Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "GST Pro",
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = colors.textPrimary,
                    letterSpacing = 0.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    NeumorphicImageButton(
                        painter = painterResource(com.unicalculator.core.designsystem.R.drawable.ic_action_hub_3d),
                        contentDescription = "Share, Copy & Save Hub",
                        onClick = {
                            tick()
                            showActionMenu = true
                        },
                        size = if (isTwoPane) 32.dp else 36.dp,
                        iconSize = if (isTwoPane) 16.dp else 18.dp
                    )

                    DropdownMenu(
                        expanded = showActionMenu,
                        onDismissRequest = { showActionMenu = false },
                        modifier = Modifier.background(colors.background)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Copy Calculation",
                                    style = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = colors.textPrimary
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showActionMenu = false
                                onCopySlip()
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Share Slip",
                                    style = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = RupeeEmeraldGreen
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Share",
                                    tint = RupeeEmeraldGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showActionMenu = false
                                onShareSlip()
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Save to History",
                                    style = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = SapphireBlue
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Save,
                                    contentDescription = "Save",
                                    tint = SapphireBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showActionMenu = false
                                onSaveSlip()
                            }
                        )
                    }
                }

                NeumorphicIconButton(
                    icon = Icons.Outlined.History,
                    contentDescription = "GST History",
                    onClick = {
                        tick()
                        onNavigateToHistory?.invoke()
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
            // Adaptive Two-Pane Landscape Mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Center Pane ("Beech Me"): Calculation Screen + Controls + Slabs
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GstLcdCanvas(
                        state = state,
                        netBaseStr = netBaseStr,
                        grossFinalStr = grossFinalStr,
                        cgstStr = cgstStr,
                        sgstStr = sgstStr,
                        igstStr = igstStr,
                        totalTaxStr = totalTaxStr,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

                    GstControlSwitches(
                        state = state,
                        onSetReverseMode = { viewModel.onSetReverseMode(it) },
                        onSetJurisdiction = { viewModel.onSetJurisdiction(it) },
                        onTick = { tick() },
                        height = 32.dp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    GstSlabRow(
                        state = state,
                        onSelectSlab = { viewModel.onSelectSlab(it) },
                        onTick = { tick() },
                        height = 32.dp,
                        fontSize = 11,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Right Pane ("Last Me"): Keypad Grid
                Box(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                ) {
                    GstKeypadGrid(
                        onClear = { viewModel.onClear() },
                        onDelete = { viewModel.onDelete() },
                        onDigit = { viewModel.onDigit(it) },
                        onEquals = { viewModel.onEquals() },
                        onClick = { click() },
                        onTick = { tick() },
                        isTwoPane = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            // Canonical Single-Column Vertical Stack (Portrait Phones)
            GstLcdCanvas(
                state = state,
                netBaseStr = netBaseStr,
                grossFinalStr = grossFinalStr,
                cgstStr = cgstStr,
                sgstStr = sgstStr,
                igstStr = igstStr,
                totalTaxStr = totalTaxStr,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.78f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            GstControlSwitches(
                state = state,
                onSetReverseMode = { viewModel.onSetReverseMode(it) },
                onSetJurisdiction = { viewModel.onSetJurisdiction(it) },
                onTick = { tick() },
                height = 38.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            GstSlabRow(
                state = state,
                onSelectSlab = { viewModel.onSelectSlab(it) },
                onTick = { tick() },
                height = 40.dp,
                fontSize = 12,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            GstKeypadGrid(
                onClear = { viewModel.onClear() },
                onDelete = { viewModel.onDelete() },
                onDigit = { viewModel.onDigit(it) },
                onEquals = { viewModel.onEquals() },
                onClick = { click() },
                onTick = { tick() },
                isTwoPane = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.48f)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
private fun GstLcdCanvas(
    state: GSTProUiState,
    netBaseStr: String,
    grossFinalStr: String,
    cgstStr: String,
    sgstStr: String,
    igstStr: String,
    totalTaxStr: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalNeumorphicColors.current

    Box(
        modifier = modifier
            .neumorphic(
                shape = NeumorphicShape.CONCAVE,
                cornerRadius = 20.dp,
                elevation = 4.dp,
                lightShadowColor = colors.lightHighlight,
                darkShadowColor = colors.darkShadow,
                backgroundColor = colors.lcdWellBackground
            )
            .padding(bottom = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Row 1: Top Context & Live Formula Tape
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 3.dp, top = 5.dp, bottom = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                val formulaTag = "${if (state.isReverseGst) "−" else "+"}${state.selectedGstRate}% GST"
                val jurisdictionTag = if (state.isInterState) "(IGST)" else "(CGST+SGST)"

                Column(
                    verticalArrangement = Arrangement.spacedBy(3.5.dp)
                ) {
                    Text(
                        text = formulaTag,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.5.sp,
                            color = if (state.isReverseGst) GstSaffronAmber else RupeeEmeraldGreen,
                            letterSpacing = 0.5.sp
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = jurisdictionTag,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (colors.isDark) Color(0xFF7DD3FC) else SapphireBlue,
                            letterSpacing = 0.4.sp
                        ),
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                val baseAccentColor = if (state.isReverseGst) {
                    if (colors.isDark) Color(0xFF34D399) else Color(0xFF059669)
                } else {
                    if (colors.isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
                }
                val baseTextColor = if (state.isReverseGst) {
                    if (colors.isDark) Color(0xFF34D399) else Color(0xFF047857)
                } else {
                    if (colors.isDark) Color(0xFFFB923C) else Color(0xFFC2410C)
                }
                val baseBadgeLabel = if (state.isReverseGst) "GROSS AMOUNT" else "BASE AMOUNT"
                val amountLength = state.displayAmount.length
                val baseFontSize = when {
                    amountLength <= 8 -> 28.sp
                    amountLength <= 11 -> 24.5.sp
                    amountLength <= 14 -> 21.sp
                    else -> 18.sp
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Micro rounded rectangular shape with hairline neon highlighted border for label only
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(baseAccentColor.copy(alpha = if (colors.isDark) 0.15f else 0.08f))
                            .border(
                                width = 0.8.dp,
                                color = baseAccentColor,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = baseBadgeLabel,
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.sp,
                                color = baseAccentColor,
                                letterSpacing = 0.4.sp
                            )
                        )
                    }

                    // Digits typed directly underneath the neon badge
                    Text(
                        text = state.displayAmount,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = baseFontSize,
                            color = baseTextColor,
                            letterSpacing = 0.4.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                thickness = 0.8.dp,
                color = colors.textSecondary.copy(alpha = 0.15f)
            )

            // Row 2: Massive Headline Calculated Result (34sp / 36sp) with Neon LED Glow (Absorbs available space)
            val finalAnswerStr = if (state.isReverseGst) netBaseStr else grossFinalStr
            val coreResultColor = if (state.isReverseGst) GstSaffronAmber else RupeeEmeraldGreen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = finalAnswerStr,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = if (finalAnswerStr.length > 14) 28.sp else if (finalAnswerStr.length > 10) 32.sp else 36.sp,
                        color = coreResultColor,
                        textAlign = TextAlign.End
                    ).withNeonGlow(
                        glowColor = coreResultColor,
                        blurRadius = if (colors.isDark) 20f else 12f,
                        glowAlpha = if (colors.isDark) 0.85f else 0.45f
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }

            HorizontalDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                thickness = 0.8.dp,
                color = colors.textSecondary.copy(alpha = 0.15f)
            )

            Spacer(modifier = Modifier.height(3.dp))

            // Row 3: Statutory Tax Breakdown - Stacked CGST/SGST on Left with Values in front + Total Tax on Right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                fun taxValFontSize(len: Int) = when {
                    len <= 10 -> 12.sp
                    len <= 13 -> 11.sp
                    len <= 16 -> 10.sp
                    len <= 19 -> 9.sp
                    else -> 8.sp
                }

                if (state.isInterState) {
                    Column(
                        modifier = Modifier.weight(1.5f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "IGST (${state.selectedGstRate}%):",
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary
                                )
                            )
                            Text(
                                text = igstStr,
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = taxValFontSize(igstStr.length),
                                    fontWeight = FontWeight.Bold,
                                    color = if (colors.isDark) Color(0xFF7DD3FC) else SapphireBlue
                                ).withNeonGlow(
                                    glowColor = if (colors.isDark) Color(0xFF7DD3FC) else SapphireBlue,
                                    blurRadius = if (colors.isDark) 10f else 6f,
                                    glowAlpha = if (colors.isDark) 0.70f else 0.35f
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Jurisdiction:",
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary
                                )
                            )
                            Text(
                                text = "Inter-State",
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(0.8.dp)
                            .height(28.dp)
                            .background(colors.textSecondary.copy(alpha = 0.2f))
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Total Tax (${state.selectedGstRate}%):",
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = totalTaxStr,
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = taxValFontSize(totalTaxStr.length),
                                fontWeight = FontWeight.Black,
                                color = GstSaffronAmber,
                                textAlign = TextAlign.End
                            ).withNeonGlow(
                                glowColor = GstSaffronAmber,
                                blurRadius = if (colors.isDark) 14f else 8f,
                                glowAlpha = if (colors.isDark) 0.80f else 0.40f
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    val halfRate = state.selectedGstRate / 2.0
                    val halfRateStr = if (halfRate % 1.0 == 0.0) "${halfRate.toInt()}%" else "${halfRate}%"
                    Column(
                        modifier = Modifier.weight(1.5f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CGST ($halfRateStr):",
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary
                                )
                            )
                            Text(
                                text = cgstStr,
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = taxValFontSize(cgstStr.length),
                                    fontWeight = FontWeight.Bold,
                                    color = if (colors.isDark) Color(0xFF7DD3FC) else SapphireBlue
                                ).withNeonGlow(
                                    glowColor = if (colors.isDark) Color(0xFF7DD3FC) else SapphireBlue,
                                    blurRadius = if (colors.isDark) 10f else 6f,
                                    glowAlpha = if (colors.isDark) 0.70f else 0.35f
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SGST ($halfRateStr):",
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary
                                )
                            )
                            Text(
                                text = sgstStr,
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = taxValFontSize(sgstStr.length),
                                    fontWeight = FontWeight.Bold,
                                    color = if (colors.isDark) Color(0xFF7DD3FC) else SapphireBlue
                                ).withNeonGlow(
                                    glowColor = if (colors.isDark) Color(0xFF7DD3FC) else SapphireBlue,
                                    blurRadius = if (colors.isDark) 10f else 6f,
                                    glowAlpha = if (colors.isDark) 0.70f else 0.35f
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(0.8.dp)
                            .height(28.dp)
                            .background(colors.textSecondary.copy(alpha = 0.2f))
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Total Tax (${state.selectedGstRate}%):",
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = totalTaxStr,
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = taxValFontSize(totalTaxStr.length),
                                fontWeight = FontWeight.Black,
                                color = GstSaffronAmber,
                                textAlign = TextAlign.End
                            ).withNeonGlow(
                                glowColor = GstSaffronAmber,
                                blurRadius = if (colors.isDark) 14f else 8f,
                                glowAlpha = if (colors.isDark) 0.80f else 0.40f
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            // Row 4: Seamless Cheque In-Words Readout (English & Hindi)
            if (state.inWordsText.isNotBlank()) {
                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    thickness = 0.8.dp,
                    color = colors.textSecondary.copy(alpha = 0.15f)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = state.inWordsText,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = colors.textPrimary,
                            textAlign = TextAlign.End
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .basicMarquee(iterations = Int.MAX_VALUE)
                    )
                    if (state.inWordsHindiText.isNotBlank()) {
                        Text(
                            text = state.inWordsHindiText,
                            style = TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp,
                                color = colors.textSecondary,
                                textAlign = TextAlign.End
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier
                                .fillMaxWidth()
                                .basicMarquee(iterations = Int.MAX_VALUE)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GstControlSwitches(
    state: GSTProUiState,
    onSetReverseMode: (Boolean) -> Unit,
    onSetJurisdiction: (Boolean) -> Unit,
    onTick: () -> Unit,
    height: androidx.compose.ui.unit.Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NeumorphicSlideSwitch(
            leftLabel = "+GST",
            rightLabel = "−GST",
            isRightSelected = state.isReverseGst,
            onToggle = { isRev ->
                onTick()
                onSetReverseMode(isRev)
            },
            modifier = Modifier.weight(1f),
            leftActiveColor = RupeeEmeraldGreen,
            rightActiveColor = GstSaffronAmber,
            height = height
        )

        NeumorphicSlideSwitch(
            leftLabel = "CGST+SGST",
            rightLabel = "IGST",
            isRightSelected = state.isInterState,
            onToggle = { isInter ->
                onTick()
                onSetJurisdiction(isInter)
            },
            modifier = Modifier.weight(1f),
            leftActiveColor = SapphireBlue,
            rightActiveColor = RoyalIndigo,
            height = height
        )
    }
}

@Composable
private fun GstSlabRow(
    state: GSTProUiState,
    onSelectSlab: (Int) -> Unit,
    onTick: () -> Unit,
    height: androidx.compose.ui.unit.Dp = 40.dp,
    fontSize: Int = 12,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(3, 5, 12, 18, 28).forEach { rate ->
            val sign = if (state.isReverseGst) "−" else "+"
            NeumorphicGstPill(
                text = "$sign$rate%",
                isSelected = state.selectedGstRate == rate,
                onClick = {
                    onTick()
                    onSelectSlab(rate)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(height),
                accentColor = when (rate) {
                    3, 28 -> GstSaffronAmber
                    else -> RupeeEmeraldGreen
                },
                fontSize = fontSize,
                horizontalPadding = 2.dp
            )
        }
    }
}

@Composable
private fun GstKeypadGrid(
    onClear: () -> Unit,
    onDelete: () -> Unit,
    onDigit: (String) -> Unit,
    onEquals: () -> Unit,
    onClick: () -> Unit,
    onTick: () -> Unit,
    isTwoPane: Boolean = false,
    modifier: Modifier = Modifier
) {
    val spacing = if (isTwoPane) 6.dp else 7.dp
    val buttonPadding = if (isTwoPane) 4.dp else 6.dp
    val cornerRadius = if (isTwoPane) 16.dp else 20.dp
    val digitFontSize = if (isTwoPane) 18 else 20
    val opFontSize = if (isTwoPane) 18 else 20
    val equalsFontSize = if (isTwoPane) 20 else 22

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        // Row 1: C | ⌫ | % | ÷
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            NeumorphicButton(
                text = "C",
                onClick = { onTick(); onClear() },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                textColor = DeleteRed,
                fontSize = if (isTwoPane) 18 else 18,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
            NeumorphicButton(
                text = "⌫",
                onClick = { onClick(); onDelete() },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                textColor = OperatorOrange,
                fontSize = if (isTwoPane) 18 else 18,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
            NeumorphicButton(
                text = "%",
                onClick = { onClick(); onDigit("%") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                textColor = OperatorOrange,
                fontSize = if (isTwoPane) 18 else 18,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
            NeumorphicButton(
                text = "÷",
                onClick = { onClick(); onDigit(" ÷ ") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                textColor = OperatorOrange,
                fontSize = opFontSize,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
        }

        // Row 2: 7 | 8 | 9 | ×
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            NeumorphicButton(text = "7", onClick = { onClick(); onDigit("7") }, modifier = Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(text = "8", onClick = { onClick(); onDigit("8") }, modifier = Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(text = "9", onClick = { onClick(); onDigit("9") }, modifier = Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(
                text = "×",
                onClick = { onClick(); onDigit(" × ") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                textColor = OperatorOrange,
                fontSize = opFontSize,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
        }

        // Row 3: 4 | 5 | 6 | −
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            NeumorphicButton(text = "4", onClick = { onClick(); onDigit("4") }, modifier = Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(text = "5", onClick = { onClick(); onDigit("5") }, modifier = Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(text = "6", onClick = { onClick(); onDigit("6") }, modifier = Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(
                text = "−",
                onClick = { onClick(); onDigit(" − ") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                textColor = OperatorOrange,
                fontSize = opFontSize,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
        }

        // Row 4: 1 | 2 | 3 | +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            NeumorphicButton(text = "1", onClick = { onClick(); onDigit("1") }, modifier = Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(text = "2", onClick = { onClick(); onDigit("2") }, modifier = Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(text = "3", onClick = { onClick(); onDigit("3") }, modifier = Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(
                text = "+",
                onClick = { onClick(); onDigit(" + ") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                textColor = OperatorOrange,
                fontSize = opFontSize,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
        }

        // Row 5: 00 | 0 | . | =
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            NeumorphicButton(text = "00", onClick = { onClick(); onDigit("00") }, modifier = Modifier.weight(1f).fillMaxHeight(), fontSize = if (isTwoPane) 17 else 18, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(text = "0", onClick = { onClick(); onDigit("0") }, modifier = Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(text = ".", onClick = { onClick(); onDigit(".") }, modifier = Modifier.weight(1f).fillMaxHeight(), fontSize = digitFontSize, cornerRadius = cornerRadius, contentPadding = buttonPadding)
            NeumorphicButton(
                text = "=",
                onClick = {
                    onTick()
                    onEquals()
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                isSolidAccent = true,
                backgroundColor = RupeeEmeraldGreen,
                textColor = Color.White,
                fontSize = equalsFontSize,
                cornerRadius = cornerRadius,
                contentPadding = buttonPadding
            )
        }
    }
}
