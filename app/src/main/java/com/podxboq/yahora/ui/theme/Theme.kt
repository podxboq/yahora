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
import androidx.compose.ui.graphics.Color
import com.podxboq.yahora.ui.LocalGrid
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
fun YahoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Material You wallpaper colors, available from Android 12 onwards.
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val ember = Color(0xFFFF937B)
    val panel = Color(0xFF211210)
    val ink = Color(0xFFE9A397)
    val colorScheme = when {
        LocalGrid.current.night -> darkColorScheme(
            primary = ember, onPrimary = Color.Black, primaryContainer = Color(0xFF5A251D),
            onPrimaryContainer = ink, secondary = ember, onSecondary = Color.Black,
            secondaryContainer = Color(0xFF51221A), onSecondaryContainer = ink,
            background = Color.Black, onBackground = ink, surface = Color.Black,
            onSurface = ink, surfaceVariant = panel, onSurfaceVariant = ink,
            surfaceTint = Color.Transparent, outline = Color(0xFF99584C),
            outlineVariant = Color(0xFF61362D), surfaceContainerLowest = Color.Black,
            surfaceContainerLow = panel, surfaceContainer = panel,
            surfaceContainerHigh = panel, surfaceContainerHighest = panel,
            inverseSurface = Color(0xFF49241D), inverseOnSurface = ink, inversePrimary = ember,
        )

        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> darkColorScheme()
        else -> lightColorScheme()
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
