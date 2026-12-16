
package com.example.gymworkoutlogger.ui.profile

import android.content.Context
import android.content.SharedPreferences
import com.example.gymworkoutlogger.data.entity.Exercise
import com.example.gymworkoutlogger.data.entity.PersonalRecord
import com.example.gymworkoutlogger.data.entity.WorkoutSession
import com.example.gymworkoutlogger.data.entity.WorkoutSet
import com.example.gymworkoutlogger.data.relation.PersonalRecordWithExercise
import com.example.gymworkoutlogger.data.relation.WorkoutSessionWithSets
import com.example.gymworkoutlogger.data.repository.GymRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var repository: GymRepository
    private lateinit var context: Context
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor

    private lateinit var viewModel: ProfileViewModel

    private val personalRecordsFlow =
        MutableStateFlow<List<PersonalRecordWithExercise>>(emptyList())

    private val sessionsFlow =
        MutableStateFlow<List<WorkoutSessionWithSets>>(emptyList())

    private val exercisesFlow =
        MutableStateFlow<List<Exercise>>(emptyList())

    @Before
    fun setUp() {

        Dispatchers.setMain(testDispatcher)

        repository = mock()
        context = mock()
        sharedPreferences = mock()
        editor = mock()

        whenever(
            context.getSharedPreferences(
                "user_profile_prefs",
                Context.MODE_PRIVATE
            )
        ).thenReturn(sharedPreferences)

        whenever(
            sharedPreferences.getString("key_user_name", "Athlete")
        ).thenReturn("Athlete")

        whenever(
            sharedPreferences.getString("key_profile_image_uri", null)
        ).thenReturn(null)

        whenever(sharedPreferences.edit()).thenReturn(editor)

        whenever(
            editor.putString(any(), anyOrNull())
        ).thenReturn(editor)

        whenever(repository.getAllPersonalRecords())
            .thenReturn(personalRecordsFlow)

        whenever(repository.getAllSessionsWithSets())
            .thenReturn(sessionsFlow)

        whenever(repository.getAllExercises())
            .thenReturn(exercisesFlow)

        viewModel = ProfileViewModel(repository, context)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun startCollecting(scope: CoroutineScope) {

        scope.launch {
            viewModel.personalRecords.collect {}
        }

        scope.launch {
            viewModel.activityStats.collect {}
        }
    }

    @Test
    fun userName_initialValue_returnsAthlete() {

        assertEquals("Athlete", viewModel.userName.value)
    }

    @Test
    fun userName_updateName_updatesStateFlow() {

        viewModel.updateUserName("Ahmed")

        assertEquals("Ahmed", viewModel.userName.value)
    }

    @Test
    fun userName_updateName_trimsWhitespace() {

        viewModel.updateUserName("  Ahmed  ")

        assertEquals("Ahmed", viewModel.userName.value)
    }

    @Test
    fun userName_updateNameWithEmptyString_doesNotUpdate() {

        viewModel.updateUserName("")

        assertEquals("Athlete", viewModel.userName.value)
    }

    @Test
    fun userName_updateNameWithWhitespace_doesNotUpdate() {

        viewModel.updateUserName("     ")

        assertEquals("Athlete", viewModel.userName.value)
    }

    @Test
    fun userName_updateName_savesToSharedPreferences() {

        viewModel.updateUserName("Ahmed")

        verify(editor).putString("key_user_name", "Ahmed")
        verify(editor).apply()
    }

    @Test
    fun profileImage_initialValue_returnsNull() {

        assertNull(viewModel.profileImageUri.value)
    }

    @Test
    fun profileImage_updateUri_updatesStateFlow() {

        val uri = "content://profile/image"

        viewModel.updateProfileImageUri(uri)

        assertEquals(uri, viewModel.profileImageUri.value)
    }

    @Test
    fun profileImage_updateUri_savesToSharedPreferences() {

        val uri = "content://profile/image"

        viewModel.updateProfileImageUri(uri)

        verify(editor).putString("key_profile_image_uri", uri)
        verify(editor).apply()
    }

    @Test
    fun profileImage_updateUriWithNull_clearsImage() {

        viewModel.updateProfileImageUri("content://profile/image")

        viewModel.updateProfileImageUri(null)

        assertNull(viewModel.profileImageUri.value)

        verify(editor).putString("key_profile_image_uri", null)
    }

    @Test
    fun personalRecords_initialValue_returnsEmptyList() {

        assertTrue(viewModel.personalRecords.value.isEmpty())
    }

    @Test
    fun personalRecords_repositoryEmitsData_updatesStateFlow() =
        runTest(testDispatcher) {

            startCollecting(backgroundScope)

            val exercise = Exercise(
                id = 1,
                name = "Bench Press",
                category = "Chest"
            )

            val record = PersonalRecordWithExercise(
                personalRecord = PersonalRecord(
                    id = 1,
                    exerciseId = 1,
                    maxWeightKg = 100.0,
                    maxReps = 5,
                    achievedTimestamp = 1000L
                ),
                exercise = exercise
            )

            personalRecordsFlow.value = listOf(record)

            runCurrent()

            assertEquals(1, viewModel.personalRecords.value.size)

            assertEquals(
                "Bench Press",
                viewModel.personalRecords.value.first().exercise.name
            )
        }


    @Test
    fun activityStats_initialValue_returnsZeroStats() {

        val stats = viewModel.activityStats.value

        assertEquals(0, stats.totalWorkouts)
        assertEquals(0, stats.totalSets)
        assertEquals(0, stats.totalVolumeKg)
        assertEquals(0, stats.activeDaysCount)

        assertEquals(
            "No exercise data available yet.",
            stats.topExercisesText
        )
    }

    @Test
    fun activityStats_noData_returnsDefaultStats() =
        runTest(testDispatcher) {

            startCollecting(backgroundScope)

            sessionsFlow.value = emptyList()
            exercisesFlow.value = emptyList()

            runCurrent()

            val stats = viewModel.activityStats.value

            assertEquals(0, stats.totalWorkouts)
            assertEquals(0, stats.totalSets)
            assertEquals(0, stats.totalVolumeKg)
            assertEquals(0, stats.activeDaysCount)

            assertEquals(
                "No exercise data available yet.",
                stats.topExercisesText
            )
        }

    @Test
    fun activityStats_completedSessions_calculatesCorrectStats() =
        runTest(testDispatcher) {

            startCollecting(backgroundScope)

            val exercise = Exercise(
                id = 1,
                name = "Bench Press",
                category = "Chest"
            )

            val session = WorkoutSession(
                id = 1,
                title = "Push Day",
                startTime = 1700000000000L,
                endTime = 1700003600000L
            )

            val sets = listOf(
                WorkoutSet(
                    id = 1,
                    workoutSessionId = 1,
                    exerciseId = 1,
                    setNumber = 1,
                    weightKg = 50.0,
                    reps = 10
                ),
                WorkoutSet(
                    id = 2,
                    workoutSessionId = 1,
                    exerciseId = 1,
                    setNumber = 2,
                    weightKg = 60.0,
                    reps = 10
                )
            )

            sessionsFlow.value = listOf(
                WorkoutSessionWithSets(session, sets)
            )

            exercisesFlow.value = listOf(exercise)

            runCurrent()

            val stats = viewModel.activityStats.value

            assertEquals(1, stats.totalWorkouts)
            assertEquals(2, stats.totalSets)
            assertEquals(1100, stats.totalVolumeKg)
            assertEquals(1, stats.activeDaysCount)

            assertEquals(
                "• Bench Press (2 sets)",
                stats.topExercisesText
            )
        }

    @Test
    fun activityStats_multipleSessions_calculatesTotalWorkouts() =
        runTest(testDispatcher) {

            startCollecting(backgroundScope)

            val session1 = WorkoutSession(
                id = 1,
                title = "Push",
                startTime = 1700000000000L,
                endTime = 1700003600000L
            )

            val session2 = WorkoutSession(
                id = 2,
                title = "Pull",
                startTime = 1700086400000L,
                endTime = 1700090000000L
            )

            sessionsFlow.value = listOf(
                WorkoutSessionWithSets(session1, emptyList()),
                WorkoutSessionWithSets(session2, emptyList())
            )

            runCurrent()

            val stats = viewModel.activityStats.value

            assertEquals(2, stats.totalWorkouts)
            assertEquals(0, stats.totalSets)
            assertEquals(0, stats.totalVolumeKg)
        }

    @Test
    fun activityStats_multipleExercises_returnsTopThreeExercises() =
        runTest(testDispatcher) {

            startCollecting(backgroundScope)

            val exercises = listOf(
                Exercise(id = 1, name = "Bench Press", category = "Chest"),
                Exercise(id = 2, name = "Squat", category = "Legs"),
                Exercise(id = 3, name = "Deadlift", category = "Back"),
                Exercise(id = 4, name = "Bicep Curl", category = "Arms")
            )

            val session = WorkoutSession(
                id = 1,
                title = "Full Body",
                startTime = 1700000000000L,
                endTime = 1700003600000L
            )

            val sets = listOf(
                WorkoutSet(id = 1, workoutSessionId = 1, exerciseId = 1, setNumber = 1, weightKg = 50.0, reps = 10),
                WorkoutSet(id = 2, workoutSessionId = 1, exerciseId = 1, setNumber = 2, weightKg = 50.0, reps = 10),
                WorkoutSet(id = 3, workoutSessionId = 1, exerciseId = 1, setNumber = 3, weightKg = 50.0, reps = 10),
                WorkoutSet(id = 4, workoutSessionId = 1, exerciseId = 2, setNumber = 1, weightKg = 80.0, reps = 8),
                WorkoutSet(id = 5, workoutSessionId = 1, exerciseId = 2, setNumber = 2, weightKg = 80.0, reps = 8),
                WorkoutSet(id = 6, workoutSessionId = 1, exerciseId = 3, setNumber = 1, weightKg = 100.0, reps = 5),
                WorkoutSet(id = 7, workoutSessionId = 1, exerciseId = 4, setNumber = 1, weightKg = 20.0, reps = 12)
            )

            sessionsFlow.value = listOf(
                WorkoutSessionWithSets(session, sets)
            )

            exercisesFlow.value = exercises

            runCurrent()

            val stats = viewModel.activityStats.value

            assertEquals(
                "• Bench Press (3 sets)\n• Squat (2 sets)\n• Deadlift (1 sets)",
                stats.topExercisesText
            )
        }

    @Test
    fun activityStats_sessionWithoutEndTimeAndWithoutSets_isIgnored() =
        runTest(testDispatcher) {

            startCollecting(backgroundScope)

            val session = WorkoutSession(
                id = 1,
                title = "Empty Session",
                startTime = 1700000000000L,
                endTime = null
            )

            sessionsFlow.value = listOf(
                WorkoutSessionWithSets(session, emptyList())
            )

            runCurrent()

            val stats = viewModel.activityStats.value

            assertEquals(0, stats.totalWorkouts)
            assertEquals(0, stats.totalSets)
        }
}
