package com.example.toodo.data.local.background

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Owns the custom background bitmap on disk.
 *
 * Images picked through the system picker are copied into app-private storage so
 * the app does not depend on a long-lived content Uri permission. Only one custom
 * background is kept at a time.
 */
@Singleton
class BackgroundImageStore @Inject constructor(
    @param:ApplicationContext private val context: Context
) {

    private val directory: File
        get() = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun fileFor(name: String): File = File(directory, name)

    suspend fun save(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val extension = extensionFor(context.contentResolver.getType(uri))
            val temp = File(directory, "custom_bg.tmp")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(temp).use { output -> input.copyTo(output) }
            } ?: return@withContext null

            val target = File(directory, "custom_bg.$extension")
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }

            // Drop older versions with a different extension.
            directory.listFiles()?.forEach { file ->
                if (file != target && file.name.startsWith("custom_bg.")) file.delete()
            }
            target.name
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        directory.listFiles()?.forEach { it.delete() }
    }

    private fun extensionFor(mimeType: String?): String = when {
        mimeType?.contains("png", ignoreCase = true) == true -> "png"
        mimeType?.contains("webp", ignoreCase = true) == true -> "webp"
        mimeType?.contains("gif", ignoreCase = true) == true -> "gif"
        else -> "jpg"
    }

    private companion object {
        const val DIR_NAME = "backgrounds"
    }
}
