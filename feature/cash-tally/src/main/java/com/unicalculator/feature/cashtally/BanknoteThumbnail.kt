package com.unicalculator.feature.cashtally

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unicalculator.core.designsystem.theme.LocalNeumorphicColors
import com.unicalculator.core.designsystem.theme.RupeeEmeraldGreen

/**
 * Authentic Indian Banknote & Coin visual thumbnail.
 * Designed with ~20% enlarged dimensions (72dp x 34dp) matching the 2.12:1 RBI aspect ratio.
 * Displays official Reserve Bank of India Mahatma Gandhi Series uncirculated dummy notes
 * (000000 serial numbers, zero SPECIMEN watermarks) and official high-resolution coin graphics.
 *
 * For dual-circulation denominations (₹10 & ₹20), tapping the thumbnail switches between Note and Coin.
 */
@Composable
fun BanknoteThumbnail(
    faceValue: Int,
    isCoin: Boolean = false,
    onToggleCoin: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isToggleable = onToggleCoin != null && (faceValue == 10 || faceValue == 20)

    Box(
        modifier = modifier
            .width(80.dp)
            .height(if (isCoin) 44.dp else 37.5.dp)
            .then(
                if (!isCoin) Modifier.clip(RoundedCornerShape(6.dp)) else Modifier
            )
            .then(
                if (isToggleable) {
                    Modifier.clickable(onClick = onToggleCoin)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isCoin) {
            Box(
                modifier = Modifier.size(43.dp),
                contentAlignment = Alignment.Center
            ) {
                CoinThumbnail(faceValue = faceValue)

                if (isToggleable) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 2.dp, y = 2.dp)
                            .size(16.dp)
                            .shadow(elevation = 2.dp, shape = CircleShape)
                            .clip(CircleShape)
                            .background(Color(0xFF0F172A))
                            .border(0.6.dp, RupeeEmeraldGreen.copy(alpha = 0.8f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = "Toggle between Note and Coin",
                            tint = RupeeEmeraldGreen,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        } else {
            NoteThumbnail(faceValue = faceValue)

            if (isToggleable) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 1.dp, y = 1.dp)
                        .size(16.dp)
                        .shadow(elevation = 2.dp, shape = CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFF0F172A))
                        .border(0.6.dp, RupeeEmeraldGreen.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = "Toggle between Note and Coin",
                        tint = RupeeEmeraldGreen,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteThumbnail(
    faceValue: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalNeumorphicColors.current
    val noteDrawable = when (faceValue) {
        2000 -> R.drawable.note_2000
        500 -> R.drawable.note_500
        200 -> R.drawable.note_200
        100 -> R.drawable.note_100
        50 -> R.drawable.note_50
        20 -> R.drawable.note_20
        10 -> R.drawable.note_10
        else -> null
    }

    if (noteDrawable != null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .shadow(elevation = 2.5.dp, shape = RoundedCornerShape(5.dp))
                .clip(RoundedCornerShape(5.dp))
                .border(
                    width = 0.6.dp,
                    color = colors.textSecondary.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(5.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = noteDrawable),
                contentDescription = "₹$faceValue Indian Currency Note",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        // Fallback for custom face value
        Box(
            modifier = modifier
                .fillMaxSize()
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(5.dp))
                .clip(RoundedCornerShape(5.dp))
                .background(colors.background)
                .border(0.8.dp, colors.accentEmerald, RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "₹$faceValue",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun CoinThumbnail(
    faceValue: Int,
    modifier: Modifier = Modifier
) {
    val coinDrawable = when (faceValue) {
        20 -> R.drawable.coin_20
        10 -> R.drawable.coin_10
        5 -> R.drawable.coin_5
        2 -> R.drawable.coin_2
        1 -> R.drawable.coin_1
        else -> null
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (coinDrawable != null) {
            Box(
                modifier = Modifier
                    .size(43.dp)
                    .shadow(elevation = 2.5.dp, shape = CircleShape)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = coinDrawable),
                    contentDescription = "₹$faceValue Indian Coin",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            // Fallback embossed coin disc
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .shadow(elevation = 2.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF92400E))
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(listOf(Color(0xFFFEF3C7), Color(0xFF78350F))),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "₹$faceValue",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color.White
                )
            }
        }
    }
}
