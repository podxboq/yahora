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
package com.podxboq.yahora.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.podxboq.yahora.R
import com.podxboq.yahora.data.BlockSettings

/** Tunes the block view. Every step applies at once: there is nothing to confirm. */
@Composable
fun BlockSettingsDialog(
    settings: BlockSettings,
    onChange: (BlockSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.block_settings)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Stepper(
                    label = stringResource(R.string.block_columns),
                    value = settings.columns,
                    limits = BlockSettings.COLUMNS,
                    step = 1,
                    onChange = { onChange(settings.copy(columns = it)) },
                )
                Stepper(
                    label = stringResource(R.string.block_height),
                    value = settings.height,
                    limits = BlockSettings.HEIGHT,
                    step = 16,
                    onChange = { onChange(settings.copy(height = it)) },
                )
                Stepper(
                    label = stringResource(R.string.block_text_size),
                    value = settings.textSize,
                    limits = BlockSettings.TEXT_SIZE,
                    step = 2,
                    onChange = { onChange(settings.copy(textSize = it)) },
                )
                Stepper(
                    label = stringResource(R.string.block_spacing),
                    value = settings.spacing,
                    limits = BlockSettings.SPACING,
                    step = 4,
                    onChange = { onChange(settings.copy(spacing = it)) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) }
        },
    )
}

/** Buttons rather than a slider: a slider asks for an aim not every hand has. */
@Composable
private fun Stepper(
    label: String,
    value: Int,
    limits: IntRange,
    step: Int,
    onChange: (Int) -> Unit,
) {
    val decrease = stringResource(R.string.block_decrease, label)
    val increase = stringResource(R.string.block_increase, label)

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        IconButton(
            onClick = { onChange((value - step).coerceIn(limits)) },
            modifier = Modifier.semantics { contentDescription = decrease },
            enabled = value > limits.first,
        ) {
            Text("−", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            text = value.toString(),
            modifier = Modifier.widthIn(min = 32.dp),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        IconButton(
            onClick = { onChange((value + step).coerceIn(limits)) },
            modifier = Modifier.semantics { contentDescription = increase },
            enabled = value < limits.last,
        ) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}
