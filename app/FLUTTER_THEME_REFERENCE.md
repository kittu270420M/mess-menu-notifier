# Liquid Glass Design System - Theme Reference

This reference documentation defines the **Liquid Glass** design system specifications for both **Flutter (ThemeData)** and its equivalent implementation in our native **Android Jetpack Compose** app.

---

## 1. Flutter ThemeData Specification (`Liquid Glass`)

The following Flutter code defines the custom `ThemeData` and a reusable `LiquidGlassCard` component utilizing a translucent white background and **20px backdrop blur**:

```dart
import 'dart:ui';
import 'package:flutter/material.dart';

/// Liquid Glass Custom Color Palette
class LiquidGlassColors {
  static const Color scaffoldBackground = Color(0xFFF7F8FA);
  static const Color cardBackground = Color(0x1EFFFFFF); // Translucent White (~12% Opacity)
  static const Color cardBorder = Color(0x2EFFFFFF);     // Translucent Border (~18% Opacity)
  static const Color textDark = Color(0xFF1F2937);       // Charcoal
  static const Color textLight = Color(0xFF6B7280);      // Slate Gray
  static const Color accentGreen = Color(0xFF22C55E);    // Emerald
  static const Color accentOrange = Color(0xFFF59E0B);   // Amber
}

/// Liquid Glass ThemeData Configuration
final ThemeData liquidGlassTheme = ThemeData(
  useMaterial3: true,
  brightness: Brightness.light,
  scaffoldBackgroundColor: LiquidGlassColors.scaffoldBackground,
  
  // Color Scheme Alignment
  colorScheme: ColorScheme.fromSeed(
    seedColor: LiquidGlassColors.accentGreen,
    background: LiquidGlassColors.scaffoldBackground,
    surface: LiquidGlassColors.cardBackground,
    primary: LiquidGlassColors.accentGreen,
    secondary: LiquidGlassColors.accentOrange,
    onBackground: LiquidGlassColors.textDark,
    onSurface: LiquidGlassColors.textDark,
  ),
  
  // Card Theme
  cardTheme: CardTheme(
    color: LiquidGlassColors.cardBackground,
    elevation: 0,
    shape: RoundedCornerShape(20.0),
  ),

  // Typography Settings
  textTheme: const TextTheme(
    displayLarge: TextStyle(color: LiquidGlassColors.textDark, fontWeight: FontWeight.bold),
    bodyLarge: TextStyle(color: LiquidGlassColors.textDark),
    bodyMedium: TextStyle(color: LiquidGlassColors.textLight),
  ),
);

/// Reusable Glassmorphic Card with 20px Backdrop Blur
class LiquidGlassCard extends StatelessWidget {
  final Widget child;
  final double borderRadius;
  final double borderWidth;
  final EdgeInsetsGeometry padding;

  const LiquidGlassCard({
    Key? key,
    required this.child,
    this.borderRadius = 24.0,
    this.borderWidth = 1.0,
    this.padding = const EdgeInsets.all(16.0),
  }) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return ClipRRect(
      borderRadius: BorderRadius.circular(borderRadius),
      child: BackdropFilter(
        // Applying 20px of high-fidelity backdrop blur
        filter: ImageFilter.blur(sigmaX: 20.0, sigmaY: 20.0),
        child: Container(
          padding: padding,
          decoration: BoxDecoration(
            color: LiquidGlassColors.cardBackground,
            borderRadius: BorderRadius.circular(borderRadius),
            border: Border.all(
              color: LiquidGlassColors.cardBorder,
              width: borderWidth,
            ),
          ),
          child: child,
        ),
      ),
    );
  }
}
```

---

## 2. Jetpack Compose Equivalent (Already Integrated in Android App)

In our native Android Jetpack Compose codebase, the design parameters are defined and implemented as follows:

### Colors Configuration (`Color.kt`)
The scaffold background is set to `#F7F8FA` using `AppBgLight`, and the translucent white values are handled via `GlassWhite` and `GlassBorderWhite`:
```kotlin
val AppBgLight = Color(0xFFF7F8FA)        // #F7F8FA Scaffold Background
val GlassWhite = Color(0x1EFFFFFF)        // Translucent White Card Background
val GlassBorderWhite = Color(0x2EFFFFFF)  // Translucent Card Border
```

### Theme Configuration (`Theme.kt`)
```kotlin
private val LightColorScheme = lightColorScheme(
    background = AppBgLight, // #F7F8FA Background
    surface = GlassWhite,    // Translucent White
    ...
)
```

### Component Configuration (`GlassmorphicCard.kt`)
The card utilizes the `GlassWhite` tint and applies gradient sheens and rounded borders:
```kotlin
@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val glassBgColor = GlassWhite
    val glassBorderColor = GlassBorderWhite

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(glassBgColor)
            .border(
                width = borderWidth,
                brush = Brush.linearGradient(
                    colors = listOf(glassBorderColor, glassBorderColor.copy(alpha = 0.05f))
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
            .padding(16.dp),
        content = content
    )
}
```
