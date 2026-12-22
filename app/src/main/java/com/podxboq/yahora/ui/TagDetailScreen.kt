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

import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.podxboq.yahora.R
import com.podxboq.yahora.data.Entry
import com.podxboq.yahora.ui.theme.YahoraTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Everything the detail screen can ask of its host. */
data class TagDetailCallbacks(
    val onToggleNode: (String) -> Unit,
    val onBack: () -> Unit,
    val onEntryLongClick: (TimeNode) -> Unit,
    val onDismissEntryMenu: () -> Unit,
    val onDeleteEntryClick: (TimeNode) -> Unit,
    val onConfirmDeleteEntry: () -> Unit,
    val onDismissDeleteEntry: () -> Unit,
    val onBranchLongClick: (BranchNode) -> Unit,
    val onDismissBranchMenu: () -> Unit,
    val onDeleteBranchClick: (BranchNode) -> Unit,
    val onDeleteAllEntriesClick: () -> Unit,
    val onConfirmBulkDeletion: () -> Unit,
    val onDismissBulkDeletion: () -> Unit,
    val onEditEntryClick: (TimeNode) -> Unit,
    val onConfirmEditEntry: (date: LocalDate, hour: Int, minute: Int) -> Unit,
    val onDismissEditEntry: () -> Unit,
)

@Composable
fun TagDetailScreen(
    viewModel: TagDetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    TagDetailContent(
        state = state,
        callbacks = TagDetailCallbacks(
            onToggleNode = viewModel::onToggleNode,
            onBack = onBack,
            onEntryLongClick = viewModel::onEntryLongClick,
            onDismissEntryMenu = viewModel::onDismissEntryMenu,
            onDeleteEntryClick = viewModel::onDeleteEntryClick,
            onConfirmDeleteEntry = viewModel::onConfirmDeleteEntry,
            onDismissDeleteEntry = viewModel::onDismissDeleteEntry,
            onBranchLongClick = viewModel::onBranchLongClick,
            onDismissBranchMenu = viewModel::onDismissBranchMenu,
            onDeleteBranchClick = viewModel::onDeleteBranchClick,
            onDeleteAllEntriesClick = viewModel::onDeleteAllEntriesClick,
            onConfirmBulkDeletion = viewModel::onConfirmBulkDeletion,
            onDismissBulkDeletion = viewModel::onDismissBulkDeletion,
            onEditEntryClick = viewModel::onEditEntryClick,
            onConfirmEditEntry = viewModel::onConfirmEditEntry,
            onDismissEditEntry = viewModel::onDismissEditEntry,
        ),
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagDetailContent(
    state: TagDetailUiState,
    callbacks: TagDetailCallbacks,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(state.tagName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = callbacks.onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    // Nothing to empty on a tag without history.
                    if (state.months.isNotEmpty()) DetailOverflowMenu(callbacks)
                },
            )
        },
    ) { innerPadding ->
        if (state.months.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.tag_detail_empty),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        } else {
            val rows = remember(state.months, state.expandedKeys) {
                state.months.flattenVisible(state.expandedKeys)
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                items(rows, key = { it.node.key }) { row ->
                    TreeRow(
                        row = row,
                        isExpanded = state.isExpanded(row.node.key),
                        isMenuOpen = when (val node = row.node) {
                            is TimeNode -> state.menuEntryId == node.entry.id
                            is BranchNode -> state.menuBranchKey == node.key
                        },
                        callbacks = callbacks,
                        // Rows shift as branches open and close; animating the
                        // move keeps the eye on the row it was reading, and the
                        // children fade in after the rows below have made room.
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(durationMillis = 220, delayMillis = 60),
                            placementSpec = spring(
                                stiffness = Spring.StiffnessMediumLow,
                                visibilityThreshold = IntOffset.VisibilityThreshold,
                            ),
                            fadeOutSpec = tween(durationMillis = 120),
                        ),
                    )
                }
            }
        }
    }

    state.entryPendingDeletion?.let { node ->
        DeleteEntryDialog(node = node, callbacks = callbacks)
    }

    state.bulkDeletion?.let { pending ->
        BulkDeletionDialog(pending = pending, tagName = state.tagName, callbacks = callbacks)
    }

    state.entryBeingEdited?.let { node ->
        EditEntryTimeDialog(node = node, error = state.editTimeError, callbacks = callbacks)
    }
}

/** Actions on the tag's history as a whole. */
@Composable
private fun DetailOverflowMenu(callbacks: TagDetailCallbacks) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.more_options),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.tag_detail_delete_all)) },
                onClick = {
                    expanded = false
                    callbacks.onDeleteAllEntriesClick()
                },
            )
        }
    }
}

/**
 * Asks before a block of history goes, naming the tag, the period and the
 * count — a month picked by mistake from a long list should not slip through
 * on a reflexive tap.
 */
@Composable
private fun BulkDeletionDialog(
    pending: PendingBulkDeletion,
    tagName: String,
    callbacks: TagDetailCallbacks,
) {
    val locale = LocalConfiguration.current.locales[0]
    val count = pending.entries.size
    val text = when (val scope = pending.scope) {
        is DeletionScope.Month -> stringResource(
            R.string.bulk_delete_month_text,
            tagName,
            dateFormatter(R.string.month_year_pattern, locale).format(scope.month),
        )

        is DeletionScope.Day -> stringResource(
            R.string.bulk_delete_day_text,
            tagName,
            DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(scope.date),
        )

        DeletionScope.AllEntries -> stringResource(R.string.bulk_delete_all_text, tagName)
    }

    AlertDialog(
        onDismissRequest = callbacks.onDismissBulkDeletion,
        icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
        title = { Text(pluralStringResource(R.plurals.bulk_delete_dialog_title, count, count)) },
        text = { Text(text) },
        confirmButton = {
            TextButton(
                onClick = callbacks.onConfirmBulkDeletion,
                colors = destructiveButtonColors(),
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = callbacks.onDismissBulkDeletion) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/**
 * Removing an entry is asked about first: unlike deleting an empty tag, this
 * one loses history, and nothing brings it back.
 */
@Composable
private fun DeleteEntryDialog(node: TimeNode, callbacks: TagDetailCallbacks) {
    AlertDialog(
        onDismissRequest = callbacks.onDismissDeleteEntry,
        icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
        title = { Text(stringResource(R.string.delete_entry_dialog_title)) },
        text = { Text(stringResource(R.string.delete_entry_dialog_text, node.label())) },
        confirmButton = {
            TextButton(
                onClick = callbacks.onConfirmDeleteEntry,
                colors = destructiveButtonColors(),
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = callbacks.onDismissDeleteEntry) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/**
 * Moves an entry to another moment: a date, picked from a calendar, and a time
 * to the minute. The repository refuses a moment in the future; the calendar
 * only offers days up to today, so that refusal is rare.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditEntryTimeDialog(
    node: TimeNode,
    error: EntryTimeError?,
    callbacks: TagDetailCallbacks,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    var date by remember(node.key) { mutableStateOf(node.time.toLocalDate()) }
    var isPickingDate by remember { mutableStateOf(false) }
    val timeState = rememberTimePickerState(
        initialHour = node.time.hour,
        initialMinute = node.time.minute,
        // The device's own 12h/24h preference, as everywhere else in the app.
        is24Hour = DateFormat.is24HourFormat(context),
    )

    AlertDialog(
        onDismissRequest = callbacks.onDismissEditEntry,
        icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
        title = { Text(stringResource(R.string.edit_entry_dialog_title)) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OutlinedButton(
                    onClick = { isPickingDate = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = stringResource(R.string.edit_entry_pick_date),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
                            .withLocale(locale)
                            .format(date),
                    )
                }
                TimeInput(state = timeState)
                if (error != null) {
                    Text(
                        text = stringResource(
                            when (error) {
                                EntryTimeError.IN_FUTURE -> R.string.edit_entry_error_future
                            },
                        ),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { callbacks.onConfirmEditEntry(date, timeState.hour, timeState.minute) },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = callbacks.onDismissEditEntry) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )

    if (isPickingDate) {
        // The date picker speaks UTC midnights, whatever the device's zone.
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = UpToToday,
        )
        DatePickerDialog(
            onDismissRequest = { isPickingDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        isPickingDate = false
                    },
                ) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { isPickingDate = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/** Days up to today: nothing logged can have happened later. */
@OptIn(ExperimentalMaterial3Api::class)
private object UpToToday : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
        !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
            .isAfter(LocalDate.now())

    override fun isSelectableYear(year: Int): Boolean = year <= LocalDate.now().year
}

/** The confirm button of a dialog that loses history: coloured as a warning. */
@Composable
internal fun destructiveButtonColors() =
    ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)

/** One node, plus where it sits in the tree. */
private data class VisibleRow(val node: EntryNode, val depth: Int)

/**
 * Flattens the tree into the rows currently on screen. A node's children are
 * only reachable when every ancestor is open, so a collapsed month hides its
 * days' own expansion state without discarding it.
 */
private fun List<MonthNode>.flattenVisible(expandedKeys: Set<String>): List<VisibleRow> =
    buildList {
        this@flattenVisible.forEach { month ->
            add(VisibleRow(month, depth = 0))
            if (month.key !in expandedKeys) return@forEach
            month.days.forEach { day ->
                add(VisibleRow(day, depth = 1))
                if (day.key !in expandedKeys) return@forEach
                day.times.forEach { time -> add(VisibleRow(time, depth = 2)) }
            }
        }
    }

@Composable
private fun TreeRow(
    row: VisibleRow,
    isExpanded: Boolean,
    isMenuOpen: Boolean,
    callbacks: TagDetailCallbacks,
    modifier: Modifier = Modifier,
) {
    // Entries are the last level, with nothing left to open; a tap on a branch
    // opens it, and a long press on either offers to delete it.
    val branch = row.node as? BranchNode
    val entry = row.node as? TimeNode
    val view = LocalView.current

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (entry != null) {
                        // A tap changes when the entry happened; a long press
                        // offers that and deleting it.
                        Modifier.combinedClickable(
                            onClick = { callbacks.onEditEntryClick(entry) },
                            onLongClick = {
                                // Same tick the cloud gives: the menu is opening.
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                callbacks.onEntryLongClick(entry)
                            },
                        )
                    } else if (branch != null) {
                        Modifier.combinedClickable(
                            onClick = { callbacks.onToggleNode(branch.key) },
                            onLongClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                callbacks.onBranchLongClick(branch)
                            },
                        )
                    } else {
                        Modifier
                    },
                )
                // Months sit on a faint band, so a long history reads as blocks.
                .then(
                    if (row.node is MonthNode) {
                        Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)
                    } else {
                        Modifier
                    },
                )
                .padding(
                    start = 16.dp + 24.dp * row.depth,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 12.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (branch != null) {
                ExpandIndicator(isExpanded = isExpanded)
            } else {
                Spacer(Modifier.width(24.dp))
            }
            Text(
                text = row.node.label(),
                modifier = Modifier.weight(1f),
                style = row.node.textStyle(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // An entry states its own time in the label; only branches count.
            if (branch != null) {
                Text(
                    text = branch.childCountLabel(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (entry != null) {
            DropdownMenu(expanded = isMenuOpen, onDismissRequest = callbacks.onDismissEntryMenu) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.entry_menu_edit_time)) },
                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                    onClick = { callbacks.onEditEntryClick(entry) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.entry_menu_delete)) },
                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                    onClick = { callbacks.onDeleteEntryClick(entry) },
                )
            }
        }

        if (branch != null) {
            DropdownMenu(expanded = isMenuOpen, onDismissRequest = callbacks.onDismissBranchMenu) {
                val count = branch.entries.size
                DropdownMenuItem(
                    // The count is in the label, so the menu itself says how
                    // much is about to go before the dialog repeats it.
                    text = { Text(pluralStringResource(R.plurals.delete_entries_action, count, count)) },
                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                    onClick = { callbacks.onDeleteBranchClick(branch) },
                )
            }
        }
    }
}

/**
 * A chevron that turns as the branch opens: the state change is the point.
 * Shared with the statistics tree, so both trees open the same way.
 */
@Composable
internal fun ExpandIndicator(isExpanded: Boolean) {
    val collapsedRotation = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 90f else -90f
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 0f else collapsedRotation,
        label = "chevronRotation",
    )

    Icon(
        imageVector = Icons.Filled.KeyboardArrowDown,
        contentDescription = stringResource(
            if (isExpanded) R.string.tag_detail_collapse else R.string.tag_detail_expand,
        ),
        modifier = Modifier
            .size(24.dp)
            .rotate(rotation),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * The row's own name. Date patterns come from resources so a new locale is a
 * translation, never a code change.
 */
@Composable
private fun EntryNode.label(): String {
    // Read through LocalConfiguration so a locale change recomposes the labels.
    val locale = LocalConfiguration.current.locales[0]

    return when (this) {
        is MonthNode -> dateFormatter(R.string.month_year_pattern, locale).format(month)
        is DayNode -> dateFormatter(R.string.day_pattern, locale).format(date)
        is TimeNode -> dateFormatter(R.string.entry_time_pattern, locale).format(time)
    }
}

/**
 * Each level of the tree has its own weight, so the eye finds months, days and
 * entries without counting indents. Times use tabular figures, so they align.
 */
@Composable
private fun EntryNode.textStyle(): TextStyle = when (this) {
    is MonthNode -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
    is DayNode -> MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
    is TimeNode -> MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum")
}

@Composable
private fun dateFormatter(patternRes: Int, locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern(stringResource(patternRes), locale)

/**
 * How many children the row holds, one level down. A month also says how many
 * entries it holds in all: "how is my coffee going" is answered here, where
 * the tag's history already is, rather than by a second statistics screen.
 */
@Composable
private fun BranchNode.childCountLabel(): String = when (this) {
    is MonthNode -> stringResource(
        R.string.month_summary,
        pluralStringResource(R.plurals.day_count, childCount, childCount),
        pluralStringResource(R.plurals.entry_count, entries.size, entries.size),
    )

    is DayNode -> pluralStringResource(R.plurals.entry_count, childCount, childCount)
}

@Preview(showBackground = true)
@Composable
private fun TagDetailContentPreview() {
    val entries = listOf(
        Entry(id = 1, tagId = 1, timestamp = 1_755_162_900_000),
        Entry(id = 2, tagId = 1, timestamp = 1_755_164_820_000),
        Entry(id = 3, tagId = 1, timestamp = 1_754_120_000_000),
    )

    YahoraTheme(dynamicColor = false) {
        TagDetailContent(
            state = TagDetailUiState(
                tagName = "Coffee",
                months = entries.groupIntoMonths(ZoneOffset.UTC),
                expandedKeys = setOf("2026-08"),
            ),
            callbacks = TagDetailCallbacks(
                {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _, _ -> }, {},
            ),
        )
    }
}
