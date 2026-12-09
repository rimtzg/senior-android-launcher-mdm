package com.rimtzg.seniorlauncher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import androidx.core.content.ContextCompat

data class CallHistoryEntry(
    val id: String,
    val number: String,
    val cachedName: String?,
    val type: Int,
    val dateMillis: Long
)

/**
 * Repositorio para consultar las llamadas recientes desde CallLog.Calls.
 */
object CallHistoryRepository {

    fun loadRecentCalls(context: Context, limit: Int = 30): List<CallHistoryEntry> {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CALL_LOG
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return emptyList()
        }

        val results = mutableListOf<CallHistoryEntry>()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE
        )
        val sortOrder = "${CallLog.Calls.DATE} DESC"

        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
                val numberIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)

                while (cursor.moveToNext() && results.size < limit) {
                    val id = cursor.getString(idIdx) ?: continue
                    val number = cursor.getString(numberIdx)?.trim().orEmpty()
                    val name = cursor.getString(nameIdx)?.trim()?.takeIf { it.isNotEmpty() }
                    val type = cursor.getInt(typeIdx)
                    val dateMillis = cursor.getLong(dateIdx)

                    if (number.isNotEmpty()) {
                        results.add(
                            CallHistoryEntry(
                                id = id,
                                number = number,
                                cachedName = name,
                                type = type,
                                dateMillis = dateMillis
                            )
                        )
                    }
                }
            }
        }
        return results
    }
}
