// Agentic Support: Conversation history stored in SharedPreferences (Step 10 of Lab 07)
package com.example.gymworkoutlogger.data.ai

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class ChatHistoryManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("gemini_chat", Context.MODE_PRIVATE)

    fun load(): JSONArray {
        return try {
            JSONArray(prefs.getString(KEY_HISTORY, "[]"))
        } catch (e: JSONException) {
            JSONArray()
        }
    }

    fun append(role: String, content: String) {
        val all = load()
        all.put(JSONObject().put("role", role).put("content", content))

        // Keep only the latest messages to save tokens
        val trimmed = JSONArray()
        val start = (all.length() - MAX_MESSAGES).coerceAtLeast(0)
        for (i in start until all.length()) {
            trimmed.put(all.getJSONObject(i))
        }
        prefs.edit().putString(KEY_HISTORY, trimmed.toString()).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_HISTORY = "history"
        private const val MAX_MESSAGES = 20
    }
}
