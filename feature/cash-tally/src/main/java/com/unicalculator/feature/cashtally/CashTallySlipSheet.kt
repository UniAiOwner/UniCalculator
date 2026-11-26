package com.unicalculator.feature.cashtally

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

private val VoucherCreamCanvas = Color(0xFFE8E5DF)
private val VoucherPaperIvory = Color(0xFFFAF9F5)
private val VoucherBorderStone = Color(0xFFD6D2C9)
private val VoucherForestGreen = Color(0xFF15623A)
private val VoucherInkCharcoal = Color(0xFF1A1C1E)
private val VoucherInkMuted = Color(0xFF6B6E72)
private val VoucherShortRed = Color(0xFFDC2626)
private val VoucherExcessAmber = Color(0xFFB45309)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashTallySlipSheet(
    slipData: CashTallySlipData,
    slipText: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VoucherCreamCanvas,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cash Tally Voucher",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = VoucherInkCharcoal
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = VoucherInkCharcoal)
                }
            }

            // Scrollable Voucher Card Preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                CashTallyVoucherCardPreview(slip = slipData)
            }

            // 3 Crisp 48dp Share / Copy Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Primary: Share Image (PNG)
                Row(
                    modifier = Modifier
                        .weight(1.45f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VoucherForestGreen)
                        .clickable {
                            shareVoucherPng(context, slipData)
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Share Image",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                // Secondary: Share Text
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VoucherPaperIvory)
                        .border(1.dp, VoucherBorderStone, RoundedCornerShape(12.dp))
                        .clickable {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, slipText)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Cash Tally Slip"))
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, tint = VoucherInkCharcoal, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Text",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = VoucherInkCharcoal,
                        maxLines = 1
                    )
                }

                // Tertiary: Copy Text
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VoucherPaperIvory)
                        .border(1.dp, VoucherBorderStone, RoundedCornerShape(12.dp))
                        .clickable {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Cash Tally Voucher", slipText))
                            Toast.makeText(context, "Slip Copied to Clipboard", Toast.LENGTH_SHORT).show()
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = VoucherInkCharcoal, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Copy",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = VoucherInkCharcoal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CashTallyVoucherCardPreview(slip: CashTallySlipData) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(VoucherPaperIvory)
            .border(1.5.dp, VoucherBorderStone, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top forest accent bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(VoucherForestGreen)
        )

        // Header
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (slip.firmName.isNotBlank()) {
                Text(
                    text = slip.firmName.uppercase(),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = VoucherInkCharcoal,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = "CASH TALLY VOUCHER",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = VoucherForestGreen,
                letterSpacing = 1.sp
            )
            Text(
                text = slip.dateTimeFormatted,
                fontSize = 11.sp,
                color = VoucherInkMuted
            )
        }

        HorizontalDivider(color = VoucherBorderStone, thickness = 1.dp)

        // Meta rows
        if (slip.cashierName.isNotBlank()) {
            VoucherMetaRow("Cashier / Owner", slip.cashierName)
        }
        if (slip.tallyTitle.isNotBlank()) {
            VoucherMetaRow("Tally For", slip.tallyTitle)
        }

        // Table Header
        HorizontalDivider(color = VoucherInkCharcoal, thickness = 1.5.dp)
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("DENOM", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = VoucherInkMuted, modifier = Modifier.weight(1f))
            Text("TYPE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = VoucherInkMuted, modifier = Modifier.weight(0.7f))
            Text("QTY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = VoucherInkMuted, modifier = Modifier.weight(0.8f))
            Text("AMOUNT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = VoucherInkMuted, textAlign = TextAlign.End, modifier = Modifier.weight(1.3f))
        }
        HorizontalDivider(color = VoucherBorderStone, thickness = 1.dp)

        if (slip.rows.isEmpty()) {
            Text(
                text = "No denominations entered yet",
                fontSize = 12.sp,
                color = VoucherInkMuted,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            slip.rows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(row.denomLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = VoucherInkCharcoal, modifier = Modifier.weight(1f))
                    Text(row.typeLabel, fontSize = 12.sp, color = VoucherInkMuted, modifier = Modifier.weight(0.7f))
                    Text(row.qtyLabel, fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = VoucherInkCharcoal, modifier = Modifier.weight(0.8f))
                    Text(row.amountFormatted, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = VoucherInkCharcoal, textAlign = TextAlign.End, modifier = Modifier.weight(1.3f))
                }
            }
        }

        HorizontalDivider(color = VoucherBorderStone, thickness = 1.dp)

        // Single-line summary (zero rainbow pills)
        Text(
            text = "${slip.totalNotesCount} Notes  •  ${slip.totalCoinsCount} Coins  •  ${slip.totalPacketsCount} Gaddi  •  ${slip.looseNotesCount} Loose",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = VoucherInkCharcoal,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider(color = VoucherInkCharcoal, thickness = 1.5.dp)

        // Grand Total + Stamp Match Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("GRAND TOTAL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = VoucherForestGreen)
                Text(
                    text = slip.grandTotalFormatted,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = VoucherForestGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (slip.hasExpectedTarget) {
                val (stampLabel, stampColor) = when (slip.matchStatus) {
                    TallyMatchStatus.MATCHED -> "MATCHED (₹0)" to VoucherForestGreen
                    TallyMatchStatus.SHORTAGE -> "SHORT (${slip.varianceFormatted})" to VoucherShortRed
                    TallyMatchStatus.EXCESS -> "EXCESS (${slip.varianceFormatted})" to VoucherExcessAmber
                    TallyMatchStatus.NONE -> "" to VoucherInkMuted
                }
                if (stampLabel.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(stampColor.copy(alpha = 0.1f))
                            .border(1.5.dp, stampColor, RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stampLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = stampColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (slip.hasExpectedTarget) {
            VoucherMetaRow("Expected / Target", slip.expectedFormatted)
        }

        HorizontalDivider(color = VoucherBorderStone, thickness = 1.dp)

        if (slip.amountInWords.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("AMOUNT IN WORDS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = VoucherInkMuted)
                Text(slip.amountInWords, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = VoucherInkCharcoal)
            }
        }

        Text(
            text = "UniCalculator  •  Counter Cash Record",
            fontSize = 10.5.sp,
            color = VoucherInkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        )
    }
}

@Composable
private fun VoucherMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, color = VoucherInkMuted, modifier = Modifier.weight(1f))
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = VoucherInkCharcoal,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.2f)
        )
    }
}

private fun shareVoucherPng(context: Context, slip: CashTallySlipData) {
    try {
        val bitmap = renderCashTallyVoucherBitmap(slip)
        val dir = File(context.cacheDir, "cash_slips").apply { mkdirs() }
        val file = File(dir, "cash_tally_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Cash Tally Receipt"))
    } catch (e: Exception) {
        Toast.makeText(context, "Unable to export image: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Renders an editorial Warm Cream + Deep Forest Green Cash Tally Voucher Bitmap for crisp PNG sharing.
 */
fun renderCashTallyVoucherBitmap(slip: CashTallySlipData): Bitmap {
    val width = 800
    val rowCount = slip.rows.size.coerceAtLeast(1)
    val extraMetaLines = (if (slip.cashierName.isNotBlank()) 1 else 0) +
        (if (slip.tallyTitle.isNotBlank()) 1 else 0) +
        (if (slip.hasExpectedTarget) 1 else 0)
    val height = 540 + (rowCount * 42) + (extraMetaLines * 34) + 120

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Outer cream canvas
    canvas.drawColor(android.graphics.Color.parseColor("#E8E5DF"))

    val x0 = 40f
    val y0 = 36f
    val x1 = width - 40f
    val y1 = height - 36f

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#FAF9F5")
        style = Paint.Style.FILL
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#D6D2C9")
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    canvas.drawRoundRect(RectF(x0, y0, x1, y1), 20f, 20f, cardPaint)
    canvas.drawRoundRect(RectF(x0, y0, x1, y1), 20f, 20f, borderPaint)

    val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#15623A") }
    canvas.drawRect(x0 + 18f, y0 + 16f, x1 - 18f, y0 + 22f, greenPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#1A1C1E")
        textSize = 28f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#15623A")
        textSize = 16f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val mutedCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#6B6E72")
        textSize = 15f
        textAlign = Paint.Align.CENTER
    }
    val leftMutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#6B6E72")
        textSize = 18f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val rightBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#1A1C1E")
        textSize = 18f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }
    val monoBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#1A1C1E")
        textSize = 18f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val monoRightBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#1A1C1E")
        textSize = 18f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }
    val monoRegPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#1A1C1E")
        textSize = 18f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }
    val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#C9C4B8")
        strokeWidth = 2f
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
    }
    val solidLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#1A1C1E")
        strokeWidth = 2.5f
    }
    val thinLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#C9C4B8")
        strokeWidth = 1.5f
    }

    var y = y0 + 68f
    if (slip.firmName.isNotBlank()) {
        canvas.drawText(slip.firmName.uppercase(), width / 2f, y, titlePaint)
        y += 32f
    }
    canvas.drawText("CASH TALLY VOUCHER", width / 2f, y, tagPaint)
    y += 26f
    canvas.drawText(slip.dateTimeFormatted, width / 2f, y, mutedCenterPaint)
    y += 24f
    canvas.drawLine(x0 + 28f, y, x1 - 28f, y, dashPaint)
    y += 30f

    if (slip.cashierName.isNotBlank()) {
        canvas.drawText("Cashier / Owner", x0 + 30f, y, leftMutedPaint)
        canvas.drawText(slip.cashierName, x1 - 30f, y, rightBoldPaint)
        y += 32f
    }
    if (slip.tallyTitle.isNotBlank()) {
        canvas.drawText("Tally For", x0 + 30f, y, leftMutedPaint)
        canvas.drawText(slip.tallyTitle, x1 - 30f, y, rightBoldPaint)
        y += 32f
    }

    canvas.drawLine(x0 + 28f, y, x1 - 28f, y, solidLinePaint)
    y += 26f
    val hdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#4A4D52")
        textSize = 15f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val hdrRightPaint = Paint(hdrPaint).apply { textAlign = Paint.Align.RIGHT }
    canvas.drawText("DENOM", x0 + 32f, y, hdrPaint)
    canvas.drawText("TYPE", x0 + 220f, y, hdrPaint)
    canvas.drawText("QTY", x0 + 365f, y, hdrPaint)
    canvas.drawText("AMOUNT", x1 - 32f, y, hdrRightPaint)
    y += 14f
    canvas.drawLine(x0 + 28f, y, x1 - 28f, y, thinLinePaint)
    y += 32f

    slip.rows.forEach { row ->
        canvas.drawText(row.denomLabel, x0 + 32f, y, monoBoldPaint)
        canvas.drawText(row.typeLabel, x0 + 220f, y, leftMutedPaint)
        canvas.drawText(row.qtyLabel, x0 + 365f, y, monoRegPaint)
        canvas.drawText(row.amountFormatted, x1 - 32f, y, monoRightBoldPaint)
        y += 40f
    }

    canvas.drawLine(x0 + 28f, y - 10f, x1 - 28f, y - 10f, thinLinePaint)
    y += 16f
    val summaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#4A4D52")
        textSize = 15f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(
        "${slip.totalNotesCount} Notes   •   ${slip.totalCoinsCount} Coins   •   ${slip.totalPacketsCount} Gaddi   •   ${slip.looseNotesCount} Loose",
        width / 2f,
        y,
        summaryPaint
    )
    y += 18f
    canvas.drawLine(x0 + 28f, y, x1 - 28f, y, solidLinePaint)
    y += 32f

    val totalLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#15623A")
        textSize = 15f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val grandTotalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#15623A")
        textSize = 36f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    canvas.drawText("GRAND TOTAL", x0 + 30f, y, totalLabelPaint)
    y += 40f
    canvas.drawText(slip.grandTotalFormatted, x0 + 30f, y, grandTotalPaint)

    if (slip.hasExpectedTarget) {
        val (stampText, stampHex) = when (slip.matchStatus) {
            TallyMatchStatus.MATCHED -> "MATCHED (₹0)" to "#15623A"
            TallyMatchStatus.SHORTAGE -> "SHORT (${slip.varianceFormatted})" to "#DC2626"
            TallyMatchStatus.EXCESS -> "EXCESS (${slip.varianceFormatted})" to "#B45309"
            TallyMatchStatus.NONE -> "" to "#6B6E72"
        }
        if (stampText.isNotEmpty()) {
            val stampColor = android.graphics.Color.parseColor(stampHex)
            val stampBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stampColor
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            val stampTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stampColor
                textSize = 16f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val boxRect = RectF(x1 - 245f, y - 34f, x1 - 30f, y + 12f)
            canvas.drawRoundRect(boxRect, 8f, 8f, stampBorder)
            canvas.drawText(stampText, boxRect.centerX(), boxRect.centerY() + 6f, stampTextPaint)
        }
        y += 38f
        canvas.drawText("Expected / Target", x0 + 30f, y, leftMutedPaint)
        canvas.drawText(slip.expectedFormatted, x1 - 30f, y, monoRightBoldPaint)
    }

    y += 28f
    canvas.drawLine(x0 + 28f, y, x1 - 28f, y, dashPaint)
    y += 28f

    if (slip.amountInWords.isNotBlank()) {
        canvas.drawText("AMOUNT IN WORDS", x0 + 30f, y, hdrPaint)
        y += 26f
        val wordsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#1A1C1E")
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(slip.amountInWords, x0 + 30f, y, wordsPaint)
    }

    canvas.drawText("UniCalculator  •  Counter Cash Record", width / 2f, y1 - 26f, mutedCenterPaint)
    return bitmap
}
