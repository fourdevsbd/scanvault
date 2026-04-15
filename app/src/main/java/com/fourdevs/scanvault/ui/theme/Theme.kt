package com.fourdevs.scanvault.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = SurfaceLight,

    secondary = BrandIndigo,
    tertiary = BrandPurple,

    background = BackgroundLight,
    onBackground = SurfaceDark,

    surface = SurfaceLight,
    onSurface = SurfaceDark,

    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,

    outline = BorderLight,

    error = ErrorRed
)

private val DarkScheme = darkColorScheme(
    primary = BrandBlue,
    onPrimary = SurfaceLight,

    secondary = BrandIndigo,
    tertiary = BrandPurple,

    background = BackgroundDark,
    onBackground = SurfaceLight,

    surface = SurfaceDark,
    onSurface = SurfaceLight,

    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,

    outline = BorderDark,

    error = ErrorRed
)

private val ScanVaultShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ScanVaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkScheme
        else -> LightScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ScanVaultTypography,
        shapes = ScanVaultShapes,
        content = content
    )
}