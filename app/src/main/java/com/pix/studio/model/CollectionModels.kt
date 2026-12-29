package com.pix.studio.model

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.pix.studio.util.ImageIo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class PhotoFormatFilter(val label: String) {
    ALL("Todos"),
    EDITED("Editadas"),
    STAGED("Originais"),
    PORTRAIT("Retrato"),
    SQUARE("Quadrado"),
    LANDSCAPE("Paisagem")
}

data class CollectionPhoto(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val width: Int,
    val height: Int,
    val dateAddedSec: Long,
    val isStaged: Boolean = false,
    val isEdited: Boolean = false,
    val stagedFilePath: String? = null
) {
    val aspectRatio: Float
        get() = if (height > 0) width.toFloat() / height.toFloat() else 1f

    val formatTag: String
        get() = when {
            aspectRatio < 0.90f -> "RETRATO"
            aspectRatio > 1.11f -> "PAISAGEM"
            else -> "1:1"
        }

    fun matches(filter: PhotoFormatFilter): Boolean = when (filter) {
        PhotoFormatFilter.ALL -> true
        PhotoFormatFilter.EDITED -> isEdited
        PhotoFormatFilter.STAGED -> !isEdited
        PhotoFormatFilter.PORTRAIT -> aspectRatio < 0.90f
        PhotoFormatFilter.SQUARE -> aspectRatio in 0.90f..1.11f
        PhotoFormatFilter.LANDSCAPE -> aspectRatio > 1.11f
    }
}

class CollectionRepository(private val context: Context) {

    private val queueDir: File
        get() = File(context.filesDir, "collection_queue").apply { mkdirs() }

    suspend fun loadAllPhotos(): List<CollectionPhoto> = withContext(Dispatchers.IO) {
        val staged = loadStagedPhotos()
        val album = queryPixAlbum()
        (staged + album).sortedByDescending { it.dateAddedSec }
    }

    fun loadStagedPhotos(): List<CollectionPhoto> {
        val dir = queueDir
        if (!dir.exists()) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && (it.extension.equals("jpg", true) || it.extension.equals("jpeg", true) || it.extension.equals("png", true)) }
            ?.mapNotNull { file ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@mapNotNull null
                CollectionPhoto(
                    id = "staged_${file.name}",
                    uri = Uri.fromFile(file),
                    displayName = file.nameWithoutExtension,
                    width = bounds.outWidth,
                    height = bounds.outHeight,
                    dateAddedSec = file.lastModified() / 1000L,
                    isStaged = true,
                    isEdited = false,
                    stagedFilePath = file.absolutePath
                )
            }
            ?.sortedByDescending { it.dateAddedSec }
            ?: emptyList()
    }

    fun queryPixAlbum(): List<CollectionPhoto> {
        val result = mutableListOf<CollectionPhoto>()
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.DATE_ADDED
        )
        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
        } else {
            "${MediaStore.Images.Media.DATA} LIKE ?"
        }
        val selectionArgs = arrayOf("%Pictures/PIX%")
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val wCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val hCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val w = cursor.getInt(wCol)
                    val h = cursor.getInt(hCol)
                    if (w <= 0 || h <= 0) continue
                    val contentUri = ContentUris.withAppendedId(collection, mediaId)
                    result.add(
                        CollectionPhoto(
                            id = "album_$mediaId",
                            uri = contentUri,
                            displayName = cursor.getString(nameCol) ?: "PIX_$mediaId",
                            width = w,
                            height = h,
                            dateAddedSec = cursor.getLong(dateCol),
                            isStaged = false,
                            isEdited = true
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            // Permission not granted yet; return staged items gracefully
        } catch (_: Exception) {
            // Ignore provider errors gracefully
        }
        return result
    }

    suspend fun stageUri(uri: Uri): CollectionPhoto? = withContext(Dispatchers.IO) {
        val bmp = ImageIo.loadBitmapWithExif(context, uri, maxDimension = 2560) ?: return@withContext null
        stageBitmap(bmp, prefix = "STAGE")
    }

    suspend fun stageBitmap(bitmap: Bitmap, prefix: String = "STAGE"): CollectionPhoto? = withContext(Dispatchers.IO) {
        try {
            val shortId = UUID.randomUUID().toString().take(8)
            val file = File(queueDir, "${prefix}_${System.currentTimeMillis()}_$shortId.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            CollectionPhoto(
                id = "staged_${file.name}",
                uri = Uri.fromFile(file),
                displayName = file.nameWithoutExtension,
                width = bitmap.width,
                height = bitmap.height,
                dateAddedSec = file.lastModified() / 1000L,
                isStaged = true,
                isEdited = false,
                stagedFilePath = file.absolutePath
            )
        } catch (_: Exception) {
            null
        }
    }

    fun removeStagedPhoto(id: String): Boolean {
        if (!id.startsWith("staged_")) return false
        val name = id.removePrefix("staged_")
        val file = File(queueDir, name)
        return file.exists() && file.delete()
    }

    fun clearAllStagedForTesting() {
        queueDir.listFiles()?.forEach { it.delete() }
    }

    suspend fun loadThumbBitmap(photo: CollectionPhoto, targetSize: Int = 280): Bitmap? =
        ImageIo.loadBitmapWithExif(context, photo.uri, maxDimension = targetSize)

    companion object {
        const val MAX_BATCH_SELECTION = 10

        fun filterPhotos(photos: List<CollectionPhoto>, filter: PhotoFormatFilter): List<CollectionPhoto> =
            photos.filter { it.matches(filter) }
    }
}
