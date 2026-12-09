package com.rimtzg.seniorlauncher

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.core.content.ContextCompat

data class DevicePhoto(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val dateAddedSeconds: Long
)

/**
 * Repositorio para listar y decodificar fotos del dispositivo desde MediaStore.
 */
object DevicePhotosRepository {

    fun loadPhotos(context: Context, limit: Int = 100): List<DevicePhoto> {
        val requiredPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(context, requiredPerm) != PackageManager.PERMISSION_GRANTED) {
            return emptyList()
        }

        val photos = mutableListOf<DevicePhoto>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED
        )
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dateIdx = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)

                while (cursor.moveToNext() && photos.size < limit) {
                    val id = cursor.getLong(idIdx)
                    val name = cursor.getString(nameIdx).orEmpty()
                    val dateAdded = cursor.getLong(dateIdx)
                    val uri = ContentUris.withAppendedId(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    photos.add(
                        DevicePhoto(
                            id = id,
                            uri = uri,
                            displayName = name,
                            dateAddedSeconds = dateAdded
                        )
                    )
                }
            }
        }
        return photos
    }

    fun loadThumbnail(context: Context, uri: Uri, sizePx: Int = 360): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val thumb = runCatching {
                context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
            }.getOrNull()
            if (thumb != null) return thumb
        }
        return loadFullBitmap(context, uri, maxDim = sizePx)
    }

    fun loadFullBitmap(context: Context, uri: Uri, maxDim: Int = 1280): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }

            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDim ||
                boundsOpts.outHeight / sampleSize > maxDim
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull()
    }
}
