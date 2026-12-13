// Agentic Support: AI Coach ViewModel (connects the chat UI, Gemini and the app actions)
package com.example.gymworkoutlogger.ui.assistant

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gymworkoutlogger.data.ai.AgentResponseParser
import com.example.gymworkoutlogger.data.ai.AgentScreen
import com.example.gymworkoutlogger.data.ai.AgentSystemPrompt
import com.example.gymworkoutlogger.data.ai.AgentToolExecutor
import com.example.gymworkoutlogger.data.ai.ChatHistoryManager
import com.example.gymworkoutlogger.data.ai.GeminiClient
import com.example.gymworkoutlogger.data.repository.GymRepository
import com.example.gymworkoutlogger.data.user.UserProfileManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

enum class ChatRole { USER, ASSISTANT, ACTION }

data class ChatMessage(
    val id: Long,
    val role: ChatRole,
    val text: String
)

class AssistantViewModel(
    repository: GymRepository,
    context: Context
) : ViewModel() {

    private val geminiClient = GeminiClient()
    private val historyManager = ChatHistoryManager(context)
    private val toolExecutor = AgentToolExecutor(repository, UserProfileManager(context))

    private var nextMessageId = 0L

    private val _messages = MutableStateFlow(restoreMessages())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _navigationEvents = MutableSharedFlow<AgentScreen>(extraBufferCapacity = 1)
    val navigationEvents: SharedFlow<AgentScreen> = _navigationEvents.asSharedFlow()

    fun sendMessage(prompt: String) {
        val text = prompt.trim()
        if (text.isEmpty() || _isLoading.value) return

        addMessage(ChatRole.USER, text)
        _isLoading.value = true

        viewModelScope.launch {
            try {
                // Step 6 + 10: system prompt (with live app state) + history + Step 7: current user prompt
                val requestMessages = JSONArray()
                requestMessages.put(
                    JSONObject()
                        .put("role", "system")
                        .put("content", AgentSystemPrompt.build(toolExecutor.describeAppState()))
                )
                val history = historyManager.load()
                for (i in 0 until history.length()) {
                    requestMessages.put(history.getJSONObject(i))
                }
                requestMessages.put(JSONObject().put("role", "user").put("content", text))

                val result = geminiClient.chat(requestMessages)
                val raw = result.getOrNull()

                if (raw == null) {
                    addMessage(ChatRole.ACTION, "⚠ ${result.exceptionOrNull()?.message ?: "Network error"}")
                } else {
                    // Step 8: model response
                    historyManager.append("user", text)
                    historyManager.append("assistant", raw)

                    val reply = AgentResponseParser.parse(raw)
                    addMessage(ChatRole.ASSISTANT, reply.text.ifEmpty { "Done." })

                    // Step 9: app actions
                    if (reply.commands.isNotEmpty()) {
                        val execution = toolExecutor.execute(reply.commands)
                        execution.messages.forEach { addMessage(ChatRole.ACTION, it) }
                        execution.navigateTo?.let { _navigationEvents.tryEmit(it) }
                    }
                }
            } catch (e: Exception) {
                addMessage(ChatRole.ACTION, "⚠ ${e.message ?: "Something went wrong"}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearChat() {
        historyManager.clear()
        _messages.value = emptyList()
    }

    private fun addMessage(role: ChatRole, text: String) {
        _messages.value = _messages.value + ChatMessage(nextMessageId++, role, text)
    }

    private fun restoreMessages(): List<ChatMessage> {
        val history = historyManager.load()
        val restored = mutableListOf<ChatMessage>()
        for (i in 0 until history.length()) {
            val item = history.getJSONObject(i)
            val content = item.optString("content")
            when (item.optString("role")) {
                "user" -> restored.add(ChatMessage(nextMessageId++, ChatRole.USER, content))
                "assistant" -> restored.add(
                    ChatMessage(nextMessageId++, ChatRole.ASSISTANT, AgentResponseParser.parse(content).text)
                )
            }
        }
        return restored
    }
}
