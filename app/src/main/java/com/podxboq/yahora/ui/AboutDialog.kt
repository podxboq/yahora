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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.podxboq.yahora.BuildConfig
import com.podxboq.yahora.R

/** What the app is, who makes it and helps, where to get it, under which licences. */
@Composable
fun AboutDialog(onDismiss: () -> Unit, version: String = BuildConfig.VERSION_NAME) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.menu_about)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(stringResource(R.string.about_version, version))
                Text(stringResource(R.string.about_description), Modifier.padding(top = 8.dp))

                SectionTitle(stringResource(R.string.about_authors))
                Text(stringResource(R.string.about_author, stringResource(R.string.author_name)))
                Text(stringResource(R.string.about_coauthor, stringResource(R.string.coauthor_name)))

                SectionTitle(stringResource(R.string.about_contributors))
                Text(stringResource(R.string.contributors_thanks))
                Contributors()

                SectionTitle(stringResource(R.string.about_download))
                LinkRow(stringResource(R.string.fdroid_name), stringResource(R.string.fdroid_url))
                LinkRow(stringResource(R.string.play_name), stringResource(R.string.play_url))
                LinkRow(stringResource(R.string.github_name), stringResource(R.string.github_url))

                SectionTitle(stringResource(R.string.about_licences))
                LinkRow(stringResource(R.string.licence_name), stringResource(R.string.licence_url))
                Text(
                    text = stringResource(R.string.about_third_party),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) }
        },
    )
}

/**
 * The people whose ideas, reports or code made the app better, drawn as the
 * tags of the cloud are. Each chip opens a GitHub profile.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Contributors() {
    val openLink = rememberLinkOpener()

    FlowRow(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        stringArrayResource(R.array.contributors).forEach { name ->
            val profile = stringResource(R.string.github_profile_url, name)
            TagChipFace(
                name = name,
                isFavorite = false,
                color = null,
                style = compactChipStyle(),
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button) { openLink(profile) },
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleSmall,
    )
}

/** A whole row to touch, underlined so that it reads as a link without its colour. */
@Composable
private fun LinkRow(label: String, url: String) {
    val openLink = rememberLinkOpener()

    Text(
        text = label,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { openLink(url) }
            .heightIn(min = 48.dp)
            .wrapContentHeight(),
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
    )
}

/** Hands links to the browser: the app itself never touches the network. */
@Composable
private fun rememberLinkOpener(): (String) -> Unit {
    val uriHandler = LocalUriHandler.current

    return remember(uriHandler) {
        { url ->
            try {
                uriHandler.openUri(url)
            } catch (_: IllegalArgumentException) {
                // Nothing on this phone opens links; there is no more to do.
            }
        }
    }
}
