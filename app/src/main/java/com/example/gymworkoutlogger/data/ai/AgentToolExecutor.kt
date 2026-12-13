// Agentic Support: Executes the commands requested by the LLM on the real app data (Step 9 of Lab 07)
package com.example.gymworkoutlogger.data.ai

import com.example.gymworkoutlogger.data.entity.Exercise
import com.example.gymworkoutlogger.data.entity.WorkoutSet
import com.example.gymworkoutlogger.data.repository.GymRepository
import com.example.gymworkoutlogger.data.user.UserProfileManager
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AgentExecutionResult(
    val messages: List<String>,
    val navigateTo: AgentScreen?
)

class AgentToolExecutor(
    private val repository: GymRepository,
    private val userProfileManager: UserProfileManager
) {

    private val categories = listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core")

    suspend fun execute(commands: List<AgentCommand>): AgentExecutionResult {
        val results = mutableListOf<String>()
        var navigateTo: AgentScreen? = null

        for (command in commands) {
            try {
                when (command) {
                    is AgentCommand.AddExercise -> results.add(addExercise(command))
                    is AgentCommand.DeleteExercise -> results.add(deleteExercise(command))
                    is AgentCommand.StartWorkout -> {
                        results.add(startWorkout(command))
                        navigateTo = AgentScreen.ACTIVE_WORKOUT
                    }
                    is AgentCommand.LogSet -> results.add(logSet(command))
                    is AgentCommand.FinishWorkout -> results.add(finishWorkout())
                    is AgentCommand.SetUserName -> results.add(setUserName(command))
                    is AgentCommand.Navigate -> {
                        navigateTo = command.screen
                        results.add("Opened ${command.screen.name.lowercase().replace('_', ' ')}")
                    }
                }
            } catch (e: Exception) {
                results.add("Failed: ${e.message ?: "unknown error"}")
            }
        }
        return AgentExecutionResult(results, navigateTo)
    }

    private suspend fun addExercise(command: AgentCommand.AddExercise): String {
        if (command.name.isEmpty()) return "Exercise name is missing"
        val exercises = repository.getAllExercises().first()
        if (exercises.any { it.name.equals(command.name, ignoreCase = true) }) {
            return "'${command.name}' already exists"
        }
        val category = categories.firstOrNull { it.equals(command.category, ignoreCase = true) }
            ?: command.category.ifEmpty { "Core" }
        repository.insertExercise(Exercise(name = command.name, category = category, notes = command.notes))
        return "Added exercise: ${command.name} ($category)"
    }

    private suspend fun deleteExercise(command: AgentCommand.DeleteExercise): String {
        val exercise = findExercise(repository.getAllExercises().first(), command.name)
            ?: return "Exercise '${command.name}' not found"
        repository.deleteExercise(exercise)
        return "Deleted exercise: ${exercise.name}"
    }

    private suspend fun startWorkout(command: AgentCommand.StartWorkout): String {
        val active = repository.getActiveSession()
        if (active != null) return "Resumed active workout: ${active.title}"
        val title = command.title.ifEmpty { "Workout Session" }
        repository.startNewSession(title)
        return "Started workout: $title"
    }

    private suspend fun logSet(command: AgentCommand.LogSet): String {
        if (command.reps <= 0 || command.weightKg < 0) return "Invalid weight or reps"
        val exercise = findExercise(repository.getAllExercises().first(), command.exercise)
            ?: return "Exercise '${command.exercise}' not found"

        val sessionId = repository.getActiveSession()?.id
            ?: repository.startNewSession("Workout Session")

        val existingSets = repository.getSetsForSession(sessionId).first()
            .filter { it.exerciseId == exercise.id }

        repository.logSet(
            WorkoutSet(
                workoutSessionId = sessionId,
                exerciseId = exercise.id,
                setNumber = existingSets.size + 1,
                weightKg = command.weightKg,
                reps = command.reps,
                isCompleted = true
            )
        )
        return "Logged ${exercise.name}: ${command.weightKg} kg x ${command.reps}"
    }

    private suspend fun finishWorkout(): String {
        val active = repository.getActiveSession() ?: return "There is no active workout"
        repository.finishSession(active)
        return "Finished workout: ${active.title}"
    }

    private fun setUserName(command: AgentCommand.SetUserName): String {
        if (command.name.isEmpty()) return "Name is missing"
        userProfileManager.userName = command.name
        return "Name changed to ${command.name}"
    }

    private fun findExercise(exercises: List<Exercise>, query: String): Exercise? {
        if (query.isEmpty()) return null
        return exercises.firstOrNull { it.name.equals(query, ignoreCase = true) }
            ?: exercises.firstOrNull { it.name.contains(query, ignoreCase = true) }
            ?: exercises.firstOrNull { query.contains(it.name, ignoreCase = true) }
    }

    /**
     * Live snapshot of the app data that is appended to the system prompt,
     * so the LLM can answer questions about the user's workouts and PRs.
     */
    suspend fun describeAppState(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        val exercises = repository.getAllExercises().first()
        val records = repository.getAllPersonalRecords().first()
        val sessions = repository.getAllSessionsWithSets().first()

        val exercisesText = if (exercises.isEmpty()) "none"
        else exercises.joinToString("; ") { "${it.name} (${it.category})" }

        val recordsText = if (records.isEmpty()) "none"
        else records.joinToString("; ") {
            "${it.exercise.name}: ${it.personalRecord.maxWeightKg} kg x ${it.personalRecord.maxReps}"
        }

        val active = sessions.firstOrNull { it.session.endTime == null }
        val activeText = if (active == null) "none"
        else "${active.session.title} (${active.sets.size} sets logged)"

        val recentText = sessions.filter { it.session.endTime != null }.take(5)
            .joinToString("; ") {
                "${it.session.title} on ${dateFormat.format(Date(it.session.startTime))} (${it.sets.size} sets)"
            }.ifEmpty { "none" }

        return """
            User name: ${userProfileManager.userName}
            Exercise library: $exercisesText
            Personal records: $recordsText
            Active workout: $activeText
            Last finished workouts: $recentText
        """.trimIndent()
    }
}
