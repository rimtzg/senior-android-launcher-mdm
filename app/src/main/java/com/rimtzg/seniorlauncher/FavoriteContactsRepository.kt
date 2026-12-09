package com.rimtzg.seniorlauncher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat

data class FavoriteContact(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val photoUri: String?
)

/**
 * Repositorio para cargar contactos favoritos (STARRED = 1) con foto y número telefónico.
 * Si no hay favoritos marcados, muestra los primeros contactos disponibles con teléfono.
 */
object FavoriteContactsRepository {

    fun loadFavorites(context: Context): List<FavoriteContact> {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return emptyList()
        }

        val starred = queryContacts(context, starredOnly = true)
        return starred.ifEmpty { queryContacts(context, starredOnly = false).take(10) }
    }

    private fun queryContacts(context: Context, starredOnly: Boolean): List<FavoriteContact> {
        val results = mutableListOf<FavoriteContact>()
        val seenIds = mutableSetOf<String>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI
        )

        val selection = if (starredOnly) {
            "${ContactsContract.CommonDataKinds.Phone.STARRED} = 1"
        } else {
            null
        }

        val sortOrder = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC"

        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
            val phoneIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val photoIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)

            while (cursor.moveToNext()) {
                val id = cursor.getString(idIdx) ?: continue
                if (!seenIds.add(id)) continue

                val name = cursor.getString(nameIdx)?.trim().orEmpty()
                val phone = cursor.getString(phoneIdx)?.trim().orEmpty()
                val photoUri = cursor.getString(photoIdx)

                if (name.isNotEmpty() && phone.isNotEmpty()) {
                    results.add(
                        FavoriteContact(
                            id = id,
                            name = name,
                            phoneNumber = phone,
                            photoUri = photoUri
                        )
                    )
                }
            }
        }
        return results
    }
}
