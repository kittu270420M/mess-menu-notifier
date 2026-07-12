package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AlmostBlack
import com.example.ui.theme.GlassBorderDark
import com.example.ui.theme.GlassBorderWhite
import com.example.ui.theme.GlassDark
import com.example.ui.theme.GlassWhite

@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 32.dp,
    borderWidth: Dp = 1.dp,
    isHighlighted: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background == AlmostBlack

    val glassBgColor = if (isDark) GlassDark else GlassWhite
    val glassBorderColor = if (isDark) GlassBorderDark else GlassBorderWhite

    val finalCornerShape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(finalCornerShape)
            .background(glassBgColor)
            // Draw extremely subtle gradient background for minimalism
            .drawBehind {
                val sheenBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.03f else 0.12f),
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.01f else 0.03f)
                    ),
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width, size.height)
                )
                drawRect(sheenBrush)
            }
            .border(
                width = borderWidth,
                brush = Brush.linearGradient(
                    colors = if (isHighlighted) {
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        )
                    } else {
                        listOf(
                            glassBorderColor,
                            glassBorderColor.copy(alpha = 0.05f)
                        )
                    }
                ),
                shape = finalCornerShape
            )
            .padding(16.dp),
        content = content
    )
}
