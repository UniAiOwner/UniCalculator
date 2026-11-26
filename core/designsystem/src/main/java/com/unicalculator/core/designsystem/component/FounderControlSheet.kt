package com.unicalculator.core.designsystem.component

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unicalculator.core.common.prefs.UniCalculatorPreferences
import com.unicalculator.core.designsystem.modifier.NeumorphicShape
import com.unicalculator.core.designsystem.theme.DeleteRed
import com.unicalculator.core.designsystem.theme.GstSaffronAmber
import com.unicalculator.core.designsystem.theme.LocalNeumorphicColors
import com.unicalculator.core.designsystem.theme.RupeeEmeraldGreen
import com.unicalculator.core.model.SubscriptionConfig
import com.unicalculator.core.model.SubscriptionStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FounderControlSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalNeumorphicColors.current
    val context = LocalContext.current
    val prefs = remember { UniCalculatorPreferences.getInstance(context) }
    val subscriptionStatus by prefs.subscriptionStatus.collectAsState()
    val config by prefs.subscriptionConfig.collectAsState()

    var monthlyPriceInput by remember(config.monthlyPrice) { mutableStateOf(config.monthlyPrice) }
    var annualPriceInput by remember(config.annualPrice) { mutableStateOf(config.annualPrice) }
    var lifetimePriceInput by remember(config.lifetimePrice) { mutableStateOf(config.lifetimePrice) }
    var bannerInput by remember(config.discountBanner) { mutableStateOf(config.discountBanner ?: "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
        scrimColor = Color.Black.copy(alpha = 0.70f),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 96.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeumorphicPlate(
                        modifier = Modifier.size(42.dp),
                        shape = NeumorphicShape.CONVEX,
                        cornerRadius = 14.dp
                    ) {
                        Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Construction,
                                contentDescription = "Founder Desk",
                                tint = GstSaffronAmber,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Founder Control Desk",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Super-Admin Simulation & Remote Config",
                            fontSize = 11.5.sp,
                            color = colors.textSecondary
                        )
                    }
                }

                NeumorphicPlate(
                    modifier = Modifier.size(36.dp),
                    shape = NeumorphicShape.CONVEX,
                    cornerRadius = 12.dp
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Current Live Status Card
            NeumorphicPlate(
                modifier = Modifier.fillMaxWidth(),
                shape = NeumorphicShape.CONCAVE,
                cornerRadius = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "LIVE SUBSCRIPTION ENGINE STATUS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = colors.textSecondary
                    )

                    when (val status = subscriptionStatus) {
                        is SubscriptionStatus.TrialActive -> {
                            Text(
                                text = "✅ Trial Active: ${status.daysRemaining} days remaining of ${status.totalTrialDays} days",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (colors.isDark) Color(0xFF00FF9D) else RupeeEmeraldGreen
                            )
                            Text(
                                text = "Expires on: ${status.expiryDateFormatted}",
                                fontSize = 11.5.sp,
                                color = colors.textSecondary
                            )
                        }
                        is SubscriptionStatus.Subscribed -> {
                            Text(
                                text = "👑 Subscribed Plan: ${status.plan.title}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (colors.isDark) Color(0xFF00FF9D) else RupeeEmeraldGreen
                            )
                            Text(
                                text = "Expiry: ${status.expiryDateFormatted}",
                                fontSize = 11.5.sp,
                                color = colors.textSecondary
                            )
                        }
                        is SubscriptionStatus.LifetimePro -> {
                            Text(
                                text = "👑 Lifetime Vyapar Pro Active (Forever)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (colors.isDark) Color(0xFF00FF9D) else RupeeEmeraldGreen
                            )
                        }
                        is SubscriptionStatus.TrialExpired -> {
                            Text(
                                text = "⛔ Trial Expired (Paywall Blocked)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF6B6B)
                            )
                            Text(
                                text = "Standard Calculator remains free. Pro workstations are locked.",
                                fontSize = 11.5.sp,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // Section 1: Instant State Simulation
            Text(
                text = "⚡ Instant Subscription State Simulation",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeumorphicGstPill(
                    text = "7-Day Trial",
                    isSelected = config.trialDurationDays == 7,
                    onClick = {
                        prefs.simulateTrialActive(daysRemaining = 7, totalTrialDays = 7)
                        Toast.makeText(context, "Simulated 7-Day Free Trial", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    fontSize = 11
                )
                NeumorphicGstPill(
                    text = "14-Day Trial",
                    isSelected = config.trialDurationDays == 14,
                    onClick = {
                        prefs.simulateTrialActive(daysRemaining = 14, totalTrialDays = 14)
                        Toast.makeText(context, "Simulated 14-Day Free Trial", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    fontSize = 11
                )
                NeumorphicGstPill(
                    text = "30-Day Trial",
                    isSelected = config.trialDurationDays == 30,
                    onClick = {
                        prefs.simulateTrialActive(daysRemaining = 30, totalTrialDays = 30)
                        Toast.makeText(context, "Simulated 30-Day Free Trial", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    fontSize = 11
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeumorphicButton(
                    text = "⚠️ Expire Trial Now",
                    onClick = {
                        prefs.simulateTrialExpired()
                        Toast.makeText(context, "Trial Expired! Testing paywalls on Pro tabs", Toast.LENGTH_LONG).show()
                    },
                    accentColor = DeleteRed,
                    fontSize = 11,
                    modifier = Modifier.weight(1f).height(44.dp)
                )

                NeumorphicButton(
                    text = "👑 Lifetime Pro",
                    onClick = {
                        prefs.simulateLifetimePro()
                        Toast.makeText(context, "Lifetime Pro Activated!", Toast.LENGTH_SHORT).show()
                    },
                    accentColor = RupeeEmeraldGreen,
                    fontSize = 11,
                    modifier = Modifier.weight(1f).height(44.dp)
                )
            }

            // Section 2: Remote Config Pricing & Offer Editor
            Text(
                text = "🏷️ Dynamic Pricing & Festival Offer",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            NeumorphicPlate(
                modifier = Modifier.fillMaxWidth(),
                shape = NeumorphicShape.CONVEX,
                cornerRadius = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = monthlyPriceInput,
                            onValueChange = { monthlyPriceInput = it },
                            label = { Text("Monthly", fontSize = 10.sp) },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RupeeEmeraldGreen,
                                unfocusedBorderColor = colors.textSecondary.copy(alpha = 0.4f)
                            )
                        )
                        OutlinedTextField(
                            value = annualPriceInput,
                            onValueChange = { annualPriceInput = it },
                            label = { Text("Annual", fontSize = 10.sp) },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RupeeEmeraldGreen,
                                unfocusedBorderColor = colors.textSecondary.copy(alpha = 0.4f)
                            )
                        )
                        OutlinedTextField(
                            value = lifetimePriceInput,
                            onValueChange = { lifetimePriceInput = it },
                            label = { Text("Lifetime", fontSize = 10.sp) },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RupeeEmeraldGreen,
                                unfocusedBorderColor = colors.textSecondary.copy(alpha = 0.4f)
                            )
                        )
                    }

                    OutlinedTextField(
                        value = bannerInput,
                        onValueChange = { bannerInput = it },
                        label = { Text("Festival / Discount Banner (Optional)", fontSize = 11.sp) },
                        placeholder = { Text("e.g. Diwali Offer: Flat 50% OFF!", fontSize = 11.sp) },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 12.sp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GstSaffronAmber,
                            unfocusedBorderColor = colors.textSecondary.copy(alpha = 0.4f)
                        )
                    )

                    NeumorphicButton(
                        text = "💾 Apply Dynamic Pricing & Banner",
                        onClick = {
                            val updatedConfig = config.copy(
                                monthlyPrice = monthlyPriceInput.ifBlank { "₹29" },
                                annualPrice = annualPriceInput.ifBlank { "₹199" },
                                lifetimePrice = lifetimePriceInput.ifBlank { "₹499" },
                                discountBanner = bannerInput.ifBlank { null }
                            )
                            prefs.updateSubscriptionConfig(updatedConfig)
                            Toast.makeText(context, "Dynamic Remote Config Saved!", Toast.LENGTH_SHORT).show()
                        },
                        accentColor = RupeeEmeraldGreen,
                        fontSize = 12,
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    )
                }
            }

            // Section 3: Feature Paywall Switches
            Text(
                text = "🛡️ Feature Paywall Switches (Gating)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            NeumorphicPlate(
                modifier = Modifier.fillMaxWidth(),
                shape = NeumorphicShape.CONVEX,
                cornerRadius = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FeatureGateRow(
                        title = "GST Pro Gated",
                        subtitle = "If Off, GST Pro is free for everyone even after trial",
                        isGated = config.isGstProGated,
                        onToggle = { gated ->
                            prefs.updateSubscriptionConfig(config.copy(isGstProGated = gated))
                        }
                    )
                    FeatureGateRow(
                        title = "Cash Tally Gated",
                        subtitle = "If Off, Cash Tally is free for everyone even after trial",
                        isGated = config.isCashTallyGated,
                        onToggle = { gated ->
                            prefs.updateSubscriptionConfig(config.copy(isCashTallyGated = gated))
                        }
                    )
                    FeatureGateRow(
                        title = "Business Tools Gated",
                        subtitle = "If Off, 16 Business Tools are free for everyone",
                        isGated = config.isToolsGated,
                        onToggle = { gated ->
                            prefs.updateSubscriptionConfig(config.copy(isToolsGated = gated))
                        }
                    )
                }
            }

            // Factory Reset
            NeumorphicButton(
                text = "🔄 Factory Reset Subscription & Config",
                onClick = {
                    prefs.resetSubscriptionToFactoryDefaults()
                    monthlyPriceInput = "₹29"
                    annualPriceInput = "₹199"
                    lifetimePriceInput = "₹499"
                    bannerInput = ""
                    Toast.makeText(context, "Reset to clean 30-Day Trial & factory pricing", Toast.LENGTH_LONG).show()
                },
                accentColor = DeleteRed,
                fontSize = 12,
                modifier = Modifier.fillMaxWidth().height(44.dp)
            )

            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

@Composable
private fun FeatureGateRow(
    title: String,
    subtitle: String,
    isGated: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val colors = LocalNeumorphicColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                color = colors.textSecondary,
                lineHeight = 14.sp
            )
        }
        NeumorphicSlideSwitch(
            leftLabel = "Free",
            rightLabel = "Lock",
            isRightSelected = isGated,
            onToggle = { onToggle(it) },
            modifier = Modifier.width(100.dp)
        )
    }
}
