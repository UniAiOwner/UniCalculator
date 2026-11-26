package com.unicalculator.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unicalculator.core.designsystem.modifier.NeumorphicShape
import com.unicalculator.core.designsystem.modifier.neumorphic
import com.unicalculator.core.designsystem.theme.LocalNeumorphicColors

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun NeumorphicButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    textColor: Color? = null,
    fontSize: Int = 24,
    isAccent: Boolean = false,
    accentColor: Color? = null,
    isSolidAccent: Boolean = false,
    backgroundColor: Color? = null,
    contentPadding: Dp = 6.dp,
    onLongClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val colors = LocalNeumorphicColors.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1.0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
        label = "button_scale"
    )

    val currentShape = if (isPressed) NeumorphicShape.CONCAVE else NeumorphicShape.CONVEX
    val activeNeonColor = textColor ?: if (isAccent) (accentColor ?: colors.accentEmerald) else colors.accentEmerald

    val resolvedBgColor = when {
        isSolidAccent -> backgroundColor ?: (accentColor ?: colors.accentEmerald)
        backgroundColor != null -> backgroundColor
        else -> colors.background
    }

    val resolvedTextColor = when {
        isSolidAccent -> textColor ?: Color.White
        textColor != null -> textColor
        isAccent -> accentColor ?: colors.accentEmerald
        else -> colors.textPrimary
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .neumorphic(
                shape = currentShape,
                cornerRadius = cornerRadius,
                elevation = if (isPressed) 4.dp else 6.dp,
                lightShadowColor = if (isSolidAccent) colors.lightHighlight.copy(alpha = 0.6f) else colors.lightHighlight,
                darkShadowColor = if (isSolidAccent) colors.darkShadow.copy(alpha = 0.7f) else colors.darkShadow,
                backgroundColor = resolvedBgColor,
                neonGlowColor = if (isPressed) (if (isSolidAccent) Color.White.copy(alpha = 0.7f) else activeNeonColor) else null
            )
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                }
            )
            .padding(horizontal = 8.dp, vertical = contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize.sp,
                color = resolvedTextColor
            )
        )
    }
}
