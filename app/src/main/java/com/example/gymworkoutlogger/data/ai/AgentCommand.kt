// Agentic Support: Commands the LLM can send to the app + parser for the "Reply||{json}" protocol
package com.example.gymworkoutlogger.data.ai

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

enum class AgentScreen { HOME, EXERCISES, HISTORY, PROFILE, ACTIVE_WORKOUT }

sealed class AgentCommand {
    data class AddExercise(val name: String, val category: String, val notes: String) : AgentCommand()
    data class DeleteExercise(val name: String) : AgentCommand()
    data class StartWorkout(val title: String) : AgentCommand()
    data class LogSet(val exercise: String, val weightKg: Double, val reps: Int) : AgentCommand()
    object FinishWorkout : AgentCommand()
    data class SetUserName(val name: String) : AgentCommand()
    data class Navigate(val screen: AgentScreen) : AgentCommand()
}

data class AgentReply(
    val text: String,
    val commands: List<AgentCommand>
)

object AgentResponseParser {

    private const val SEPARATOR = "||"

    /**
     * Splits "Your reply||{json}" into the text shown to the user
     * and the hidden commands executed by the app (Step 8 + Step 9).
     */
    fun parse(raw: String): AgentReply {
        val index = raw.indexOf(SEPARATOR)
        if (index < 0) return AgentReply(raw.trim(), emptyList())

        val text = raw.substring(0, index).trim()
        val payload = raw.substring(index + SEPARATOR.length)
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val commands = try {
            if (payload.startsWith("[")) {
                val array = JSONArray(payload)
                (0 until array.length()).mapNotNull { toCommand(array.getJSONObject(it)) }
            } else {
                listOfNotNull(toCommand(JSONObject(payload)))
            }
        } catch (e: JSONException) {
            emptyList()
        }

        return AgentReply(text, commands)
    }

    private fun toCommand(json: JSONObject): AgentCommand? {
        return when (json.optString("action").uppercase()) {
            "ADD_EXERCISE" -> AgentCommand.AddExercise(
                name = json.optString("name").trim(),
                category = json.optString("category").trim(),
                notes = json.optString("notes").trim()
            )
            "DELETE_EXERCISE" -> AgentCommand.DeleteExercise(json.optString("name").trim())
            "START_WORKOUT" -> AgentCommand.StartWorkout(json.optString("title").trim())
            "LOG_SET" -> AgentCommand.LogSet(
                exercise = json.optString("exercise").trim(),
                weightKg = json.optDouble("weight_kg", 0.0),
                reps = json.optInt("reps", 0)
            )
            "FINISH_WORKOUT" -> AgentCommand.FinishWorkout
            "SET_USER_NAME" -> AgentCommand.SetUserName(json.optString("name").trim())
            "NAVIGATE" -> {
                val screen = runCatching {
                    AgentScreen.valueOf(json.optString("screen").uppercase())
                }.getOrNull()
                screen?.let { AgentCommand.Navigate(it) }
            }
            else -> null
        }
    }
}
