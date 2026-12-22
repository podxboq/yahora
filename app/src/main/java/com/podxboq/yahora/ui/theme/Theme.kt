/*
 * Copyright (C) 2026 podxboq
 *
 * This file is part of Yahora.
 *
 * Yahora is free software: you can redistribute it and/or modify it under the
 * terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with
 * this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.podxboq.yahora.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/*
 * The app's own colours, for phones without Material You. They come from the
 * launcher icon — its deep navy background and the steel blue of its Y — so
 * the app and its icon read as one thing. Text pairs stay well above 4.5:1.
 */
private val LightColors = lightColorScheme(
    primary = Color(0xFF2E6584),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC6E3F3),
    onPrimaryContainer = Color(0xFF0F2A3D),
    secondary = Color(0xFF4E6170),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD1E5F3),
    onSecondaryContainer = Color(0xFF0A1E2B),
    tertiary = Color(0xFF6A5779),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF1DAFF),
    onTertiaryContainer = Color(0xFF241432),
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF181C20),
    surface = Color(0xFFF7F9FC),
    onSurface = Color(0xFF181C20),
    surfaceVariant = Color(0xFFDCE3E9),
    onSurfaceVariant = Color(0xFF41484D),
    outline = Color(0xFF71787E),
    outlineVariant = Color(0xFFC1C7CE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F4F8),
    surfaceContainer = Color(0xFFEBEEF3),
    surfaceContainerHigh = Color(0xFFE5E8ED),
    surfaceContainerHighest = Color(0xFFDFE3E7),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FB8CE),
    onPrimary = Color(0xFF0F2A3D),
    primaryContainer = Color(0xFF1F4A63),
    onPrimaryContainer = Color(0xFFC6E3F3),
    secondary = Color(0xFFB5C9D8),
    onSecondary = Color(0xFF20333F),
    secondaryContainer = Color(0xFF374956),
    onSecondaryContainer = Color(0xFFD1E5F3),
    tertiary = Color(0xFFD5BEE5),
    onTertiary = Color(0xFF3A2948),
    tertiaryContainer = Color(0xFF523F60),
    onTertiaryContainer = Color(0xFFF1DAFF),
    background = Color(0xFF0F1A22),
    onBackground = Color(0xFFDFE3E7),
    surface = Color(0xFF0F1A22),
    onSurface = Color(0xFFDFE3E7),
    surfaceVariant = Color(0xFF41484D),
    onSurfaceVariant = Color(0xFFC1C7CE),
    outline = Color(0xFF8B9298),
    outlineVariant = Color(0xFF41484D),
    surfaceContainerLowest = Color(0xFF0A1015),
    surfaceContainerLow = Color(0xFF172028),
    surfaceContainer = Color(0xFF1B252D),
    surfaceContainerHigh = Color(0xFF263038),
    surfaceContainerHighest = Color(0xFF313B43),
)

/** Softer corners than the Material defaults: chips and fields read as friendly handles. */
private val YahoraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun YahoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Material You wallpaper colors, available from Android 12 onwards.
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = YahoraShapes,
        content = content,
    )
}
