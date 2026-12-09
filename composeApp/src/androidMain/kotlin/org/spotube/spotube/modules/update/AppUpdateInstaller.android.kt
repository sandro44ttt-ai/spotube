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

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import org.koin.core.context.GlobalContext
import org.spotube.spotube.openUrlInBrowser
import java.io.File
import java.io.IOException

private const val APK_MIME = "application/vnd.android.package-archive"

actual suspend fun downloadAndInstallAppUpdate(
    url: String,
    fileName: String,
    fallbackUrl: String,
    onProgress: (Float) -> Unit): AppUpdateInstallResult {
    val context = GlobalContext.get().get<Context>()

    if (!context.packageManager.canRequestPackageInstalls()) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return AppUpdateInstallResult.PermissionRequired
    }

    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val target = File(
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
        fileName
    )
    if (target.exists()) target.delete()

    val request = DownloadManager.Request(Uri.parse(url)).apply {
        setTitle("Spotube $fileName")
        setDescription("Aggiornamento dell'app")
        setMimeType(APK_MIME)
        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
        setAllowedOverMetered(true)
        setAllowedOverRoaming(true)
    }
    val downloadId = manager.enqueue(request)

    withTimeout(15 * 60 * 1000L) {
        val query = DownloadManager.Query().setFilterById(downloadId)
        while (true) {
            delay(500)
            manager.query(query).use { cursor ->
                if (!cursor.moveToFirst()) throw IOException("Update download disappeared")
                val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                val downloaded =
                    cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                if (total > 0) {
                    onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                }
                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> return@withTimeout
                    DownloadManager.STATUS_FAILED -> {
                        val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                        throw IOException("Update download failed ($reason)")
                    }
                }
            }
        }
    }

    val uri = manager.getUriForDownloadedFile(downloadId) ?: run {
        openUrlInBrowser(fallbackUrl)
        return AppUpdateInstallResult.FallbackOpened
    }

    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        AppUpdateInstallResult.Started
    }.getOrElse {
        openUrlInBrowser(fallbackUrl)
        AppUpdateInstallResult.FallbackOpened
    }
}
