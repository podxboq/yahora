// SPDX-License-Identifier: GPL-3.0
package com.podxboq.yahora.ui

import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.podxboq.yahora.R

data class GridSettings(
    val grid: Boolean = false,
    val columns: Int = 2,
    val height: Int = 112,
    val font: Int = 20,
    val gap: Int = 8,
    val night: Boolean = false,
) {
    fun save(prefs: SharedPreferences) {
        prefs.edit {
            putBoolean("grid", grid)
            putInt("columns", columns)
            putInt("height", height)
            putInt("font", font)
            putInt("gap", gap)
            putBoolean("night", night)
        }
    }

    companion object {
        fun read(p: SharedPreferences) = GridSettings(
            grid = p.getBoolean("grid", false),
            columns = p.getInt("columns", 2).coerceIn(1, 4),
            height = p.getInt("height", 112).coerceIn(64, 224),
            font = p.getInt("font", 20).coerceIn(14, 32),
            gap = p.getInt("gap", 8).coerceIn(4, 20),
            night = p.getBoolean("night", false),
        )
    }
}

val LocalGrid = compositionLocalOf { GridSettings() }
val LocalEditGrid = staticCompositionLocalOf<(GridSettings) -> Unit> { {} }

@Composable
private fun Toggle(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = change)
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
private fun Stepper(label: String, value: Int, limits: IntProgression, set: (Int) -> Unit) {
    val decrease = stringResource(R.string.grid_decrease, label)
    val increase = stringResource(R.string.grid_increase, label)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        TextButton({ set(value - limits.step) }, Modifier.width(48.dp).semantics { contentDescription = decrease },
            enabled = value > limits.first, contentPadding = PaddingValues(0.dp)) { Text("−") }
        Text(value.toString(), style = MaterialTheme.typography.titleMedium)
        TextButton({ set(value + limits.step) }, Modifier.width(48.dp).semantics { contentDescription = increase },
            enabled = value < limits.last, contentPadding = PaddingValues(0.dp)) { Text("+") }
    }
}

@Composable
internal fun GridDialog(close: () -> Unit) {
    val g = LocalGrid.current
    val change = LocalEditGrid.current
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(R.string.grid_settings)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Toggle(stringResource(R.string.night_mode), g.night) { change(g.copy(night = it)) }
                Toggle(stringResource(R.string.grid_mode), g.grid) { change(g.copy(grid = it)) }
                if (g.grid) {
                    Stepper(stringResource(R.string.grid_columns), g.columns, 1..4) { change(g.copy(columns = it)) }
                    Stepper(stringResource(R.string.grid_height), g.height, 64..224 step 16) { change(g.copy(height = it)) }
                    Stepper(stringResource(R.string.grid_font), g.font, 14..32 step 2) { change(g.copy(font = it)) }
                    Stepper(stringResource(R.string.grid_gap), g.gap, 4..20 step 4) { change(g.copy(gap = it)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = close) { Text(stringResource(android.R.string.ok)) } },
    )
}
