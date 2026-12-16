
package com.example.gymworkoutlogger.ui.history

import com.example.gymworkoutlogger.data.entity.Exercise
import com.example.gymworkoutlogger.data.entity.WorkoutSession
import com.example.gymworkoutlogger.data.entity.WorkoutSet
import com.example.gymworkoutlogger.data.relation.WorkoutSessionWithSets
import com.example.gymworkoutlogger.data.repository.GymRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: GymRepository

    private lateinit var exercisesFlow: MutableStateFlow<List<Exercise>>
    private lateinit var sessionsFlow: MutableStateFlow<List<WorkoutSessionWithSets>>

    private lateinit var viewModel: HistoryViewModel

    private val benchPress = Exercise(
        id = 1L,
        name = "Bench Press",
        category = "Chest"
    )

    private val squat = Exercise(
        id = 2L,
        name = "Squat",
        category = "Legs"
    )

    private val session1 = WorkoutSession(
        id = 1L,
        title = "Push Day",
        startTime = 1000L,
        endTime = 2000L,
        notes = "Chest and shoulders"
    )

    private val session2 = WorkoutSession(
        id = 2L,
        title = "Leg Day",
        startTime = 3000L,
        endTime = 4000L,
        notes = "Leg workout"
    )

    @Before
    fun setUp() {
        repository = mock()

        exercisesFlow = MutableStateFlow(
            listOf(benchPress, squat)
        )

        sessionsFlow = MutableStateFlow(
            listOf(
                WorkoutSessionWithSets(session1, emptyList()),
                WorkoutSessionWithSets(session2, emptyList())
            )
        )

        whenever(repository.getAllExercises())
            .thenReturn(exercisesFlow)

        whenever(repository.getAllSessionsWithSets())
            .thenReturn(sessionsFlow)

        viewModel = HistoryViewModel(repository)
    }

    @Test
    fun `initial search query should be empty`() {
        assertEquals("", viewModel.searchQuery.value)
    }

    @Test
    fun `initial date filter should be null`() {
        assertNull(viewModel.selectedDateFilter.value)
    }

    @Test
    fun `all exercises should be loaded from repository`() =
        runTest(mainDispatcherRule.testDispatcher) {

            backgroundScope.launch {
                viewModel.allExercises.collect {}
            }

            runCurrent()

            assertEquals(
                listOf(benchPress, squat),
                viewModel.allExercises.value
            )
        }

    @Test
    fun `filtered sessions should initially contain all sessions`() =
        runTest(mainDispatcherRule.testDispatcher) {

            backgroundScope.launch {
                viewModel.filteredSessions.collect {}
            }

            runCurrent()

            assertEquals(
                listOf(
                    WorkoutSessionWithSets(session1, emptyList()),
                    WorkoutSessionWithSets(session2, emptyList())
                ),
                viewModel.filteredSessions.value
            )
        }

    @Test
    fun `search should filter sessions by title`() =
        runTest(mainDispatcherRule.testDispatcher) {

            backgroundScope.launch {
                viewModel.filteredSessions.collect {}
            }

            viewModel.setSearchQuery("Push")

            runCurrent()

            assertEquals(
                listOf(WorkoutSessionWithSets(session1, emptyList())),
                viewModel.filteredSessions.value
            )
        }

    @Test
    fun `search should ignore letter case`() =
        runTest(mainDispatcherRule.testDispatcher) {

            backgroundScope.launch {
                viewModel.filteredSessions.collect {}
            }

            viewModel.setSearchQuery("push day")

            runCurrent()

            assertEquals(1, viewModel.filteredSessions.value.size)
            assertEquals(
                "Push Day",
                viewModel.filteredSessions.value[0].session.title
            )
        }

    @Test
    fun `search should also match session notes`() =
        runTest(mainDispatcherRule.testDispatcher) {

            backgroundScope.launch {
                viewModel.filteredSessions.collect {}
            }

            viewModel.setSearchQuery("shoulders")

            runCurrent()

            assertEquals(1, viewModel.filteredSessions.value.size)
            assertEquals(
                "Push Day",
                viewModel.filteredSessions.value[0].session.title
            )
        }

    @Test
    fun `search with no matching result should return empty list`() =
        runTest(mainDispatcherRule.testDispatcher) {

            backgroundScope.launch {
                viewModel.filteredSessions.collect {}
            }

            viewModel.setSearchQuery("Swimming")

            runCurrent()

            assertEquals(
                emptyList<WorkoutSessionWithSets>(),
                viewModel.filteredSessions.value
            )
        }

    @Test
    fun `date filter should return sessions on or after selected timestamp`() =
        runTest(mainDispatcherRule.testDispatcher) {

            backgroundScope.launch {
                viewModel.filteredSessions.collect {}
            }

            viewModel.setDateFilter(2000L)

            runCurrent()

            assertEquals(
                listOf(WorkoutSessionWithSets(session2, emptyList())),
                viewModel.filteredSessions.value
            )
        }

    @Test
    fun `clearing date filter should return all sessions`() =
        runTest(mainDispatcherRule.testDispatcher) {

            backgroundScope.launch {
                viewModel.filteredSessions.collect {}
            }

            viewModel.setDateFilter(2000L)
            runCurrent()

            viewModel.setDateFilter(null)
            runCurrent()

            assertEquals(2, viewModel.filteredSessions.value.size)
        }

    @Test
    fun `search and date filters should work together`() =
        runTest(mainDispatcherRule.testDispatcher) {

            backgroundScope.launch {
                viewModel.filteredSessions.collect {}
            }

            viewModel.setSearchQuery("workout")
            viewModel.setDateFilter(2000L)

            runCurrent()

            assertEquals(1, viewModel.filteredSessions.value.size)
            assertEquals(
                "Leg Day",
                viewModel.filteredSessions.value[0].session.title
            )
        }

    @Test
    fun `setSearchQuery should update search query state`() {
        viewModel.setSearchQuery("Leg")

        assertEquals("Leg", viewModel.searchQuery.value)
    }

    @Test
    fun `setDateFilter should update selected date state`() {
        viewModel.setDateFilter(5000L)

        assertEquals(5000L, viewModel.selectedDateFilter.value)
    }

    @Test
    fun `deleteSession should call repository deleteSession`() =
        runTest(mainDispatcherRule.testDispatcher) {

            viewModel.deleteSession(session1)

            runCurrent()

            verify(repository).deleteSession(session1)
        }

    @Test
    fun `getSessionWithSets should return session details from repository`() =
        runTest(mainDispatcherRule.testDispatcher) {

            val workoutSet = WorkoutSet(
                id = 1L,
                workoutSessionId = session1.id,
                exerciseId = benchPress.id,
                setNumber = 1,
                weightKg = 60.0,
                reps = 10
            )

            val sessionWithSets = WorkoutSessionWithSets(
                session = session1,
                sets = listOf(workoutSet)
            )

            whenever(repository.getSessionWithSets(session1.id))
                .thenReturn(flowOf(sessionWithSets))

            val result = viewModel.getSessionWithSets(session1.id)

            backgroundScope.launch {
                result.collect {}
            }

            runCurrent()

            assertEquals(sessionWithSets, result.value)
        }

    @Test
    fun `getSessionWithSets should return null when session does not exist`() =
        runTest(mainDispatcherRule.testDispatcher) {

            whenever(repository.getSessionWithSets(999L))
                .thenReturn(flowOf(null))

            val result = viewModel.getSessionWithSets(999L)

            backgroundScope.launch {
                result.collect {}
            }

            runCurrent()

            assertNull(result.value)
        }
}
