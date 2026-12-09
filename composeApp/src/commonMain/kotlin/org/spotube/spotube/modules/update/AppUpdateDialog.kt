/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.modules.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composeunstyled.Text
import com.mikepenz.markdown.m3.Markdown
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.composables.MillenniumAlertDialog
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.app_update_dialog_no_notes
import spotube.composeapp.generated.resources.app_update_dialog_title
import spotube.composeapp.generated.resources.app_update_downloading
import spotube.composeapp.generated.resources.app_update_failed
import spotube.composeapp.generated.resources.app_update_installing
import spotube.composeapp.generated.resources.app_update_permission
import spotube.composeapp.generated.resources.common_retry
import spotube.composeapp.generated.resources.update_action_ignore
import spotube.composeapp.generated.resources.update_action_update

/**
 * Prompts the user that a newer custom Spotube release is available and downloads it in-app.
 * [onUpdate] downloads the release APK and opens the platform installer; [onIgnore] persistently
 * silences this specific release tag so the check moves on to the next newer one.
 */
@Composable
fun AppUpdateDialog(
    update: AvailableAppUpdate,
    downloadState: AppUpdateDownloadState,
    onDismiss: () -> Unit,
    onIgnore: () -> Unit,
    onUpdate: () -> Unit) {
    val downloading = downloadState as? AppUpdateDownloadState.Downloading
    val installing = downloadState is AppUpdateDownloadState.Installing
    val failed = downloadState as? AppUpdateDownloadState.Failed

    MillenniumAlertDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.app_update_dialog_title, update.tag)) },
        content = {
            Column {
                if (update.releaseNotesMarkdown.isNotBlank()) {
                    SelectionContainer {
                        Markdown(content = update.releaseNotesMarkdown)
                    }
                } else {
                    Text(stringResource(Res.string.app_update_dialog_no_notes))
                }
                when {
                    downloading != null -> {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(
                                Res.string.app_update_downloading,
                                (downloading.progress * 100).toInt()))
                    }

                    installing -> {
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(Res.string.app_update_installing))
                    }

                    failed != null -> {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(
                                if (failed.permissionRequired) Res.string.app_update_permission
                                else Res.string.app_update_failed))
                    }
                }
            }
        }) {
        MillenniumButton(
            onClick = onIgnore,
            style = MillenniumButtonStyle.Secondary) {
            Text(stringResource(Res.string.update_action_ignore))
        }
        MillenniumButton(onClick = onUpdate) {
            Text(
                stringResource(
                    if (failed != null) Res.string.common_retry
                    else Res.string.update_action_update))
        }
    }
}
