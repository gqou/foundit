package com.leprompt.foundit

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** Menyalin foto dari kamera/Photo Picker ke penyimpanan internal aplikasi. */
class PhotoStore(private val context: Context) {
    private val dir: File get() = File(context.filesDir, "photos").apply { mkdirs() }

    /** File sementara + content Uri untuk ActivityResultContracts.TakePicture. */
    fun newCameraTarget(): Pair<File, Uri> {
        val file = File(dir, "cam_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    /** Salin [source] ke folder internal; mengembalikan Uri file yang stabil, atau null bila gagal. */
    suspend fun importFrom(source: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(dir, "img_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(source)?.use { input ->
                target.outputStream().use { input.copyTo(it) }
            } ?: return@runCatching null
            Uri.fromFile(target).toString()
        }.getOrNull()
    }

    fun delete(uri: String?) {
        uri?.let { Uri.parse(it).path }?.let(::File)?.takeIf { it.exists() && it.startsWith(dir) }?.delete()
    }
}
