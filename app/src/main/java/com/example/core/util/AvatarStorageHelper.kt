package com.example.core.util

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

object AvatarStorageHelper {
    suspend fun copyUriToInternalAvatar(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val avatarsDir = File(context.filesDir, "avatars").apply {
                    if (!exists()) mkdirs()
                }
                val targetFile = File(avatarsDir, "avatar_${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                targetFile.absolutePath
            } catch (_: Exception) {
                null
            }
        }
}
