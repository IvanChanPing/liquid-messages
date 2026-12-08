package dev.liquid.messages

import org.json.JSONArray
import org.json.JSONObject

/**
 * Purpose: migrate existing saveable string arrays to stable-ID records without losing old keys.
 * Invocation: MessagesApp transcript reads and appendLocalMessageJson.
 * Contract: legacy array entry i becomes ID i; existing records retain their ID and exact text.
 * No database, persistent cold-launch history, or renderer cache is introduced.
 * Verification: LocalMessageCodecTest covers old/new records and repeated trimming on Android.
 */
internal fun decodeLocalMessages(encoded: String, route: String): List<LocalMessage> {
    val thread = JSONObject(encoded).optJSONArray(route) ?: return emptyList()
    return (0 until thread.length()).map { index ->
        val record = thread.optJSONObject(index)
        if (record == null) LocalMessage(index.toLong(), thread.getString(index))
        else LocalMessage(record.getLong("id"), record.getString("text"))
    }
}

internal data class MessageAppend(val encoded: String, val message: LocalMessage)

/**
 * Purpose: one append transaction for composer, Camera, Photos, stickers, New Message and Forward.
 * Invocation: MessagesApp.appendSent; Contract: preserves other threads and the newest 50 entries,
 * returning the inserted identity for the existing animation's destination lookup.
 * Verification: Android codec regression covers legacy migration, other-thread isolation and IDs.
 */
internal fun appendLocalMessageJson(encoded: String, route: String, text: String): MessageAppend {
    val messages = appendLocalMessage(decodeLocalMessages(encoded, route), text)
    val thread = JSONArray()
    messages.forEach { thread.put(JSONObject().put("id", it.id).put("text", it.text)) }
    return MessageAppend(JSONObject(encoded).put(route, thread).toString(), messages.last())
}
