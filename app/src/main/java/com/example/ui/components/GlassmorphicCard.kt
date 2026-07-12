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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AlmostBlack

@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    borderWidth: Dp = 1.dp,
    isHighlighted: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background == AlmostBlack

    val finalCornerShape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            // 1. Draw premium dual soft diffused dropshadows
            .drawBehind {
                drawIntoCanvas { canvas ->
                    // A. Wide diffused key shadow for deep 3D lift
                    val paintKey = android.graphics.Paint().apply {
                        color = android.graphics.Color.TRANSPARENT
                        setShadowLayer(
                            24.dp.toPx(), // Soft wide blur radius
                            0f,
                            10.dp.toPx(), // Downward vertical offset
                            if (isDark) {
                                android.graphics.Color.argb(65, 0, 0, 0) // Rich obsidian shadow
                            } else {
                                android.graphics.Color.argb(18, 15, 23, 42) // Elegant light slate shadow
                            }
                        )
                    }
                    canvas.nativeCanvas.drawRoundRect(
                        0f, 0f, size.width, size.height,
                        cornerRadius.toPx(), cornerRadius.toPx(),
                        paintKey
                    )

                    // B. Tighter ambient shadow to ground the element
                    val paintAmbient = android.graphics.Paint().apply {
                        color = android.graphics.Color.TRANSPARENT
                        setShadowLayer(
                            8.dp.toPx(), // Tighter blur radius
                            0f,
                            2.dp.toPx(), // Small offset
                            if (isDark) {
                                android.graphics.Color.argb(35, 0, 0, 0)
                            } else {
                                android.graphics.Color.argb(10, 15, 23, 42)
                            }
                        )
                    }
                    canvas.nativeCanvas.drawRoundRect(
                        0f, 0f, size.width, size.height,
                        cornerRadius.toPx(), cornerRadius.toPx(),
                        paintAmbient
                    )
                }
            }
            .clip(finalCornerShape)
            // 2. Base liquid glass background gradient
            .background(
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(
                            Color(0x3D1E293B), // Translucent premium deep blue-slate
                            Color(0x290F172A)  // Translucent premium deep dark slate
                        )
                    } else {
                        listOf(
                            Color(0xCCFFFFFF), // Smooth liquid white
                            Color(0x94F1F5F9)  // Translucent crisp slate-white
                        )
                    }
                )
            )
            // 3. Draw high-gloss specular sheen (diagonal light reflections)
            .drawBehind {
                val sheenBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.08f else 0.28f),
                        Color.White.copy(alpha = if (isDark) 0.02f else 0.05f),
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.0f else 0.02f),
                        Color.White.copy(alpha = if (isDark) 0.05f else 0.15f)
                    )
                )
                drawRect(sheenBrush)
            }
            // 4. Draw crisp refractive border representing cut glass edges
            .border(
                width = borderWidth,
                brush = Brush.linearGradient(
                    colors = if (isHighlighted) {
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        )
                    } else {
                        if (isDark) {
                            listOf(
                                Color.White.copy(alpha = 0.22f), // Crisp top-left light catcher
                                Color.White.copy(alpha = 0.03f)  // Faded bottom-right
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.75f), // High sheen reflection top-left
                                Color.Black.copy(alpha = 0.05f)  // Soft occlusion shadow bottom-right
                            )
                        }
                    }
                ),
                shape = finalCornerShape
            )
            .padding(16.dp),
        content = content
    )
}

