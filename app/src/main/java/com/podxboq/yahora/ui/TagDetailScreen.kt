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

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.collectLatest
import com.podxboq.yahora.R
import com.podxboq.yahora.data.Entry
import com.podxboq.yahora.ui.theme.YahoraTheme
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
)

@Composable
fun TagDetailScreen(
    viewModel: TagDetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val minutes = (TagDetailViewModel.DELETE_WINDOW_MILLIS / 60_000).toInt()
    val deleteWindowClosed =
        pluralStringResource(R.plurals.delete_window_closed, minutes, minutes)

    LaunchedEffect(viewModel) {
        viewModel.messages.collectLatest { message ->
            when (message) {
                TagDetailMessage.DeleteWindowClosed ->
                    snackbarHostState.showSnackbar(deleteWindowClosed)
            }
        }
    }

    TagDetailContent(
        state = state,
        snackbarHostState = snackbarHostState,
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
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                        // move keeps the eye on the row it was reading.
                        modifier = Modifier.animateItem(),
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
        title = { Text(pluralStringResource(R.plurals.bulk_delete_dialog_title, count, count)) },
        text = { Text(text) },
        confirmButton = {
            DestructiveButton(
                label = stringResource(R.string.action_delete),
                onClick = callbacks.onConfirmBulkDeletion,
            )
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
        title = { Text(stringResource(R.string.delete_entry_dialog_title)) },
        text = { Text(stringResource(R.string.delete_entry_dialog_text, node.label())) },
        confirmButton = {
            DestructiveButton(
                label = stringResource(R.string.action_delete),
                onClick = callbacks.onConfirmDeleteEntry,
            )
        },
        dismissButton = {
            TextButton(onClick = callbacks.onDismissDeleteEntry) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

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
                // Months sit on a faint band, so a long history reads as blocks.
                .then(
                    if (row.node is MonthNode) {
                        Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)
                    } else {
                        Modifier
                    },
                )
                .then(
                    if (entry != null) {
                        // The short tap is left free on purpose: editing a
                        // timestamp is what will claim it.
                        Modifier.combinedClickable(
                            onClick = {},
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
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = row.node.fontWeight),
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
                    text = { Text(stringResource(R.string.entry_menu_delete)) },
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

/** The eye finds months, days and entries by weight, without counting indents. */
private val EntryNode.fontWeight: FontWeight
    get() = when (this) {
        is MonthNode -> FontWeight.Bold
        is DayNode -> FontWeight.Medium
        is TimeNode -> FontWeight.Normal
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
            callbacks = TagDetailCallbacks({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}),
        )
    }
}
