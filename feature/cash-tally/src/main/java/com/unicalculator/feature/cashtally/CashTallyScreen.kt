package com.unicalculator.feature.cashtally

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unicalculator.core.common.format.IndianVedicFormatter
import com.unicalculator.core.common.prefs.UniCalculatorPreferences
import com.unicalculator.core.database.LocalCalculationHistoryRepository
import com.unicalculator.core.designsystem.component.NeumorphicHapticEngine
import com.unicalculator.core.designsystem.component.NeumorphicIconButton
import com.unicalculator.core.designsystem.component.NeumorphicPlate
import com.unicalculator.core.designsystem.modifier.NeumorphicShape
import com.unicalculator.core.designsystem.modifier.neumorphic
import com.unicalculator.core.designsystem.theme.DeleteRed
import com.unicalculator.core.designsystem.theme.LocalNeumorphicColors
import com.unicalculator.core.designsystem.theme.RupeeEmeraldGreen
import com.unicalculator.core.designsystem.theme.withNeonGlow
import com.unicalculator.core.model.CalculationHistoryItem
import com.unicalculator.core.model.CalculationType
import com.unicalculator.core.model.DenominationItem
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CashTallyScreen(
    onNavigateToHistory: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    viewModel: CashTallyViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val colors = LocalNeumorphicColors.current
    val context = LocalContext.current
    val hapticEngine = remember { NeumorphicHapticEngine(context) }
    val historyRepo = remember { LocalCalculationHistoryRepository(context) }
    val prefs = remember { UniCalculatorPreferences.getInstance(context) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showSlipSheet by remember { mutableStateOf(false) }

    val show2000Note by prefs.show2000Note.collectAsState()
    val show2Note by prefs.show2Note.collectAsState()
    val show1Note by prefs.show1Note.collectAsState()
    val hapticIntensity by prefs.hapticIntensity.collectAsState()
    val autoCopySlip by prefs.autoCopySlip.collectAsState()
    val enableBundleMode by prefs.enableBundleMode.collectAsState()

    fun click() = hapticEngine.playKeyClick(hapticIntensity)
    fun tick() = hapticEngine.playOperatorTick(hapticIntensity)

    LaunchedEffect(Unit) {
        viewModel.setPreferences(prefs)
    }

    val filteredDenominations = remember(state.state.denominations, show2000Note, show2Note, show1Note) {
        state.state.denominations.filter { item ->
            when (item.faceValue) {
                2000 -> show2000Note
                2 -> show2Note
                1 -> show1Note
                else -> true
            }
        }
    }

    var liveDateTime by remember {
        mutableStateOf(LocalDateTime.now())
    }
    LaunchedEffect(Unit) {
        while (true) {
            liveDateTime = LocalDateTime.now()
            kotlinx.coroutines.delay(1000L)
        }
    }

    val liveDateFormatted = remember(liveDateTime.toLocalDate()) {
        try {
            liveDateTime.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))
        } catch (_: Exception) {
            "Today"
        }
    }

    val liveTimeFormatted = remember(liveDateTime.minute, liveDateTime.hour) {
        try {
            liveDateTime.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)).uppercase()
        } catch (_: Exception) {
            ""
        }
    }

    if (showSettingsSheet) {
        CashTallySettingsSheet(onDismiss = { showSettingsSheet = false })
    }

    if (showSlipSheet) {
        CashTallySlipSheet(
            slipData = viewModel.buildSlipData(),
            slipText = viewModel.generateWhatsAppSlipText(),
            onDismiss = { showSlipSheet = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Top Header Bar: Title + Live Date (Bold) + Live Time (Bold) + Top Action Icons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = "Cash Tally",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = colors.textPrimary,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Live Date (Bold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(top = 1.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(RupeeEmeraldGreen)
                    )
                    Text(
                        text = liveDateFormatted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Live Time with AM/PM (Bold, right below Date)
                if (liveTimeFormatted.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(top = 1.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = "Live Clock Time",
                            tint = RupeeEmeraldGreen,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = liveTimeFormatted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeumorphicIconButton(
                    icon = Icons.Outlined.History,
                    contentDescription = "Cash Tally History",
                    onClick = {
                        tick()
                        onNavigateToHistory?.invoke()
                    },
                    size = 38.dp,
                    cornerRadius = 11.dp,
                    iconSize = 19.dp,
                    iconTint = RupeeEmeraldGreen
                )

                NeumorphicIconButton(
                    icon = Icons.Outlined.DarkMode,
                    contentDescription = "Toggle Theme",
                    onClick = {
                        tick()
                        onToggleTheme?.invoke()
                    },
                    size = 38.dp,
                    cornerRadius = 11.dp,
                    iconSize = 19.dp,
                    iconTint = colors.textSecondary
                )

                NeumorphicIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "Cash Tally Settings",
                    onClick = {
                        tick()
                        if (onOpenSettings != null) onOpenSettings.invoke() else showSettingsSheet = true
                    },
                    size = 38.dp,
                    cornerRadius = 11.dp,
                    iconSize = 19.dp,
                    iconTint = colors.textSecondary
                )
            }
        }

        // 2. GRAND MASTER CALCULATION DISPLAY CARD
        NeumorphicPlate(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            elevation = 5.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // Top-Right Corner: Floating Neumorphic 3D Note Counter Badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-2).dp)
                        .neumorphic(
                            shape = NeumorphicShape.CONVEX,
                            cornerRadius = 14.dp,
                            elevation = 3.dp,
                            lightShadowColor = colors.lightHighlight,
                            darkShadowColor = colors.darkShadow,
                            backgroundColor = colors.background
                        )
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Payments,
                            contentDescription = "Notes Icon",
                            tint = RupeeEmeraldGreen,
                            modifier = Modifier.size(17.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${state.totalNotesCount}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = RupeeEmeraldGreen
                            )
                            Text(
                                text = "Notes",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = FontFamily.Monospace,
                                color = colors.textSecondary
                            )
                        }
                        if (state.totalCoinsCount > 0) {
                            Text(
                                text = "• ${state.totalCoinsCount} Coins",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                color = colors.accentAmber
                            )
                        }
                    }
                }

                // Main Content (TOTAL CASH + In Words)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Total Cash
                    Column(
                        modifier = Modifier.padding(end = 95.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "TOTAL CASH",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = colors.textSecondary,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = state.totalCashFormatted,
                            style = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                fontSize = 26.sp,
                                color = RupeeEmeraldGreen
                            ).withNeonGlow(
                                glowColor = RupeeEmeraldGreen,
                                blurRadius = if (colors.isDark) 20f else 12f,
                                glowAlpha = if (colors.isDark) 0.85f else 0.45f
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Bottom Section: Full-Width In Words + Optional Live Match Pill
                    if (state.hasExpectedTarget) {
                        val (badgeText, badgeColor) = when (state.tallyMatchStatus) {
                            TallyMatchStatus.MATCHED -> "TALLY MATCHED" to RupeeEmeraldGreen
                            TallyMatchStatus.SHORTAGE -> "SHORT: ${state.varianceFormatted}" to DeleteRed
                            TallyMatchStatus.EXCESS -> "EXCESS: ${state.varianceFormatted}" to colors.accentAmber
                            TallyMatchStatus.NONE -> "" to colors.textSecondary
                        }
                        if (badgeText.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(badgeColor.copy(alpha = 0.14f))
                                    .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Target: ${state.expectedAmountFormatted}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = badgeText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = badgeColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "In Words",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = FontFamily.Monospace,
                            color = colors.textSecondary
                        )
                        Text(
                            text = state.wordsText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = colors.textPrimary,
                            maxLines = 3,
                            lineHeight = 15.5.sp,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable {
                                click()
                                viewModel.toggleLanguage()
                            }
                        )
                    }
                }
            }
        }
        // 3. Scrollable Content Area: Action Tiles + Denominations (Grand Total Card stays pinned at top)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 4-Action Utility Buttons (Share | Save | Copy | C/CE)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionTile(
                    icon = Icons.Outlined.Share,
                    label = "Share",
                    iconTint = RupeeEmeraldGreen,
                    onClick = {
                        click()
                        showSlipSheet = true
                    },
                    modifier = Modifier.weight(1f)
                )

                ActionTile(
                    icon = Icons.Outlined.Save,
                    label = "Save",
                    iconTint = Color(0xFF2563EB),
                    onClick = {
                        click()
                        val slip = viewModel.generateWhatsAppSlipText()
                        val activeSummary = state.state.denominations.filter { it.count > 0 }
                            .joinToString(", ") { "₹${it.faceValue}×${it.count}" }
                        val titlePrefix = if (state.tallyTitle.isNotBlank()) "[${state.tallyTitle.trim()}] " else ""
                        val targetSuffix = if (state.hasExpectedTarget) " | Target: ${state.expectedAmountFormatted} (${state.tallyMatchStatus.name})" else ""
                        historyRepo.insert(
                            CalculationHistoryItem(
                                type = CalculationType.CASH_TALLY,
                                formulaExpression = "${titlePrefix}Total Notes: ${state.totalNotesCount} ($activeSummary)$targetSuffix",
                                primaryResult = IndianVedicFormatter.formatCurrency(state.state.grandTotal),
                                memoNote = slip
                            )
                        )
                        if (autoCopySlip) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Cash Tally Breakdown", slip)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Saved & Breakdown Copied to Clipboard", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Cash Tally Session Saved to History", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                ActionTile(
                    icon = Icons.Outlined.ContentCopy,
                    label = "Copy",
                    iconTint = Color(0xFF7C3AED),
                    onClick = {
                        click()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Cash Tally Breakdown", viewModel.generateWhatsAppSlipText())
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Breakdown Copied to Clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                )

                ActionTile(
                    icon = Icons.Outlined.CleaningServices,
                    label = "C/CE",
                    iconTint = DeleteRed,
                    onClick = {
                        tick()
                        viewModel.resetAll()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Tally Purpose & Expected Cash Card (Optional Target Matching)
            TallyTargetCard(
                tallyTitle = state.tallyTitle,
                expectedAmountInput = state.expectedAmountInput,
                onTitleChanged = { viewModel.updateTallyTitle(it) },
                onExpectedChanged = { viewModel.updateExpectedAmountInput(it) },
                onChipTap = { label ->
                    click()
                    viewModel.updateTallyTitle(label)
                }
            )

            // Denomination Rows (with Stepper, Count Field, and Subtotal)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filteredDenominations.forEach { item ->
                    androidx.compose.runtime.key(item.faceValue) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            DenominationRow(
                                item = item,
                                enableBundleMode = enableBundleMode,
                                onIncrement = {
                                    click()
                                    viewModel.increment(item.faceValue)
                                },
                                onDecrement = {
                                    click()
                                    viewModel.decrement(item.faceValue)
                                },
                                onCountChanged = { newCount ->
                                    viewModel.updateCount(item.faceValue, newCount)
                                },
                                onClear = {
                                    tick()
                                    viewModel.clearDenomination(item.faceValue)
                                },
                                onToggleCoin = if (item.faceValue == 10 || item.faceValue == 20) {
                                    {
                                        tick()
                                        viewModel.toggleCoinMode(item.faceValue)
                                    }
                                } else null
                            )

                            // 1-Tap Quick Gaddi Chips (Only when enabled in Settings and not a coin)
                            if (enableBundleMode && !item.isCoin) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 82.dp, end = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    QuickBundleChip(
                                        label = "+100 Gaddi",
                                        modifier = Modifier.weight(1.15f),
                                        onClick = {
                                            click()
                                            viewModel.updateCount(item.faceValue, item.count + 100)
                                        }
                                    )
                                    QuickBundleChip(
                                        label = "+50 Half",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            click()
                                            viewModel.updateCount(item.faceValue, item.count + 50)
                                        }
                                    )
                                    QuickBundleChip(
                                        label = "+10",
                                        modifier = Modifier.weight(0.75f),
                                        onClick = {
                                            click()
                                            viewModel.updateCount(item.faceValue, item.count + 10)
                                        }
                                    )
                                    QuickClearButton(
                                        onClick = {
                                            tick()
                                            viewModel.clearDenomination(item.faceValue)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}


@Composable
private fun ActionTile(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNeumorphicColors.current
    Box(
        modifier = modifier
            .height(58.dp)
            .neumorphic(
                shape = NeumorphicShape.CONVEX,
                cornerRadius = 15.dp,
                elevation = 3.5.dp,
                lightShadowColor = colors.lightHighlight,
                darkShadowColor = colors.darkShadow,
                backgroundColor = colors.background
            )
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun QuickBundleChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalNeumorphicColors.current
    Box(
        modifier = modifier
            .height(26.dp)
            .neumorphic(
                shape = NeumorphicShape.CONVEX,
                cornerRadius = 8.dp,
                elevation = 2.dp,
                lightShadowColor = colors.lightHighlight,
                darkShadowColor = colors.darkShadow,
                backgroundColor = colors.background
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = colors.textSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun QuickClearButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNeumorphicColors.current
    Box(
        modifier = modifier
            .size(width = 32.dp, height = 26.dp)
            .neumorphic(
                shape = NeumorphicShape.CONVEX,
                cornerRadius = 8.dp,
                elevation = 2.5.dp,
                lightShadowColor = colors.lightHighlight,
                darkShadowColor = colors.darkShadow,
                backgroundColor = DeleteRed
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "C",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFFFFFDF5)
        )
    }
}

@Composable
private fun DenominationRow(
    item: DenominationItem,
    enableBundleMode: Boolean = true,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onCountChanged: (Int) -> Unit,
    onClear: () -> Unit,
    onToggleCoin: (() -> Unit)? = null
) {
    val colors = LocalNeumorphicColors.current
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. Realistic 20% Enlarged Banknote & Coin Thumbnail (Tap to toggle Note/Coin on ₹10 & ₹20)
        BanknoteThumbnail(
            faceValue = item.faceValue,
            isCoin = item.isCoin,
            onToggleCoin = onToggleCoin
        )

        // 2. Decrement Button (−)
        Box(
            modifier = Modifier
                .size(32.dp)
                .neumorphic(
                    shape = NeumorphicShape.CONVEX,
                    cornerRadius = 16.dp,
                    elevation = 2.dp,
                    lightShadowColor = colors.lightHighlight,
                    darkShadowColor = colors.darkShadow,
                    backgroundColor = colors.background
                )
                .clickable(onClick = onDecrement),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = "Decrease",
                tint = colors.textPrimary,
                modifier = Modifier.size(15.dp)
            )
        }

        // 3. Recessed Count Box
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(32.dp)
                .neumorphic(
                    shape = NeumorphicShape.CONCAVE,
                    cornerRadius = 10.dp,
                    elevation = 2.dp,
                    lightShadowColor = colors.lightHighlight,
                    darkShadowColor = colors.darkShadow,
                    backgroundColor = colors.lcdWellBackground
                ),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = if (item.count == 0) "" else "${item.count}",
                onValueChange = { input ->
                    val sanitized = input.filter { it.isDigit() }
                    val count = sanitized.toIntOrNull() ?: 0
                    onCountChanged(count)
                },
                textStyle = TextStyle(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = if (item.count > 0) colors.textPrimary else colors.textSecondary.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                cursorBrush = SolidColor(RupeeEmeraldGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            )
            if (item.count == 0) {
                Text(
                    text = "0",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = colors.textSecondary.copy(alpha = 0.35f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // 4. Increment Button (+)
        Box(
            modifier = Modifier
                .size(32.dp)
                .neumorphic(
                    shape = NeumorphicShape.CONVEX,
                    cornerRadius = 16.dp,
                    elevation = 2.dp,
                    lightShadowColor = colors.lightHighlight,
                    darkShadowColor = colors.darkShadow,
                    backgroundColor = colors.background
                )
                .clickable(onClick = onIncrement),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Increase",
                tint = colors.textPrimary,
                modifier = Modifier.size(15.dp)
            )
        }

        // 5. Subtotal & Note Count Display (Right)
        Column(
            modifier = Modifier.weight(1f, fill = true),
            horizontalAlignment = Alignment.End
        ) {
            val subtotalFormatted = IndianVedicFormatter.formatCurrency(item.subtotal, includeSymbol = true, decimalPrecision = 0)
            Text(
                text = subtotalFormatted,
                fontSize = if (subtotalFormatted.length > 9) 12.sp else 13.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = if (item.count > 0) colors.textPrimary else colors.textSecondary.copy(alpha = 0.5f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${item.count} Pcs",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 6. Overflow Menu (⋮)
        Box {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Row Options",
                tint = colors.textSecondary.copy(alpha = 0.6f),
                modifier = Modifier
                    .size(20.dp)
                    .clickable { showMenu = true }
            )
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                if (onToggleCoin != null) {
                    DropdownMenuItem(
                        text = {
                            Text(if (item.isCoin) "Switch to ₹${item.faceValue} Note" else "Switch to ₹${item.faceValue} Coin")
                        },
                        onClick = {
                            showMenu = false
                            onToggleCoin()
                        }
                    )
                }
                if (enableBundleMode && !item.isCoin) {
                    DropdownMenuItem(
                        text = { Text("Add 1 Bundle (+100 Pcs)") },
                        onClick = {
                            showMenu = false
                            onCountChanged(item.count + 100)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add 10 Notes (+10 Pcs)") },
                        onClick = {
                            showMenu = false
                            onCountChanged(item.count + 10)
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Zero / Clear Count") },
                    onClick = {
                        showMenu = false
                        onClear()
                    }
                )
            }
        }
    }
}

@Composable
private fun TallyTargetCard(
    tallyTitle: String,
    expectedAmountInput: String,
    onTitleChanged: (String) -> Unit,
    onExpectedChanged: (String) -> Unit,
    onChipTap: (String) -> Unit
) {
    val colors = LocalNeumorphicColors.current
    val presets = listOf("Counter Closing", "Bank Deposit", "Supplier Payment", "Party Cash")

    NeumorphicPlate(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        elevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { label ->
                    val selected = tallyTitle.equals(label, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) RupeeEmeraldGreen.copy(alpha = 0.16f) else colors.background)
                            .border(
                                width = 1.dp,
                                color = if (selected) RupeeEmeraldGreen else colors.textSecondary.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onChipTap(label) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = FontFamily.Monospace,
                            color = if (selected) RupeeEmeraldGreen else colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tally Purpose Input
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(44.dp)
                        .neumorphic(
                            shape = NeumorphicShape.CONCAVE,
                            cornerRadius = 10.dp,
                            elevation = 2.dp,
                            lightShadowColor = colors.lightHighlight,
                            darkShadowColor = colors.darkShadow,
                            backgroundColor = colors.background
                        )
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (tallyTitle.isEmpty()) {
                        Text(
                            text = "Tally For (e.g. Closing)",
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = colors.textSecondary.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = tallyTitle,
                        onValueChange = onTitleChanged,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = colors.textPrimary
                        ),
                        cursorBrush = SolidColor(RupeeEmeraldGreen),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Expected Cash Input
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .neumorphic(
                            shape = NeumorphicShape.CONCAVE,
                            cornerRadius = 10.dp,
                            elevation = 2.dp,
                            lightShadowColor = colors.lightHighlight,
                            darkShadowColor = colors.darkShadow,
                            backgroundColor = colors.background
                        )
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (expectedAmountInput.isEmpty()) {
                        Text(
                            text = "Target ₹",
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = colors.textSecondary.copy(alpha = 0.7f),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = expectedAmountInput,
                        onValueChange = onExpectedChanged,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = TextStyle(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = RupeeEmeraldGreen
                        ),
                        cursorBrush = SolidColor(RupeeEmeraldGreen),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
