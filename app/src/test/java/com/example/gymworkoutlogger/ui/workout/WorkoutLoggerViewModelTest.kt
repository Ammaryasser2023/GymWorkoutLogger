package com.example.gymworkoutlogger.ui.workout

import androidx.lifecycle.viewModelScope
import org.mockito.ArgumentCaptor
import org.mockito.kotlin.argThat
import com.example.gymworkoutlogger.data.entity.Exercise
import com.example.gymworkoutlogger.data.entity.WorkoutSession
import com.example.gymworkoutlogger.data.entity.WorkoutSet
import com.example.gymworkoutlogger.data.relation.WorkoutSessionWithSets
import com.example.gymworkoutlogger.data.repository.GymRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.*
import org.junit.After
import org.junit.AfterClass
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.Mockito.`when`
import org.mockito.Mockito.inOrder
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations
import org.mockito.Spy
import org.mockito.listeners.MockCreationListener
import org.mockito.mock.MockCreationSettings

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutLoggerViewModelTest {

    companion object {
        @BeforeClass
        @JvmStatic
        fun setUpClass() {
            Dispatchers.setMain(UnconfinedTestDispatcher())
        }

        @AfterClass
        @JvmStatic
        fun tearDownClass() {
            Dispatchers.resetMain()
        }
    }

    @Mock
    lateinit var mockRepository: GymRepository

    @Mock
    lateinit var mockSession: WorkoutSession

    @Mock
    lateinit var mockSessionWithSets: WorkoutSessionWithSets

    @Mock
    lateinit var mockExercise: Exercise

    @Spy
    var spySets: ArrayList<WorkoutSet> = ArrayList()

    @InjectMocks
    lateinit var viewModel: WorkoutLoggerViewModel

    private val sessionsFlow =
        MutableStateFlow<List<WorkoutSessionWithSets>>(emptyList())

    private val exercisesFlow =
        MutableStateFlow<List<Exercise>>(emptyList())

    private val collectorScope = CoroutineScope(Dispatchers.Unconfined)
    private var mocks: AutoCloseable? = null

    private val set1 = WorkoutSet(
        workoutSessionId = 1L,
        exerciseId = 10L,
        setNumber = 1,
        weightKg = 80.0,
        reps = 6,
        isCompleted = false
    )

    @Before
    fun setUp() {
        val listener = object : MockCreationListener {
            override fun onMockCreated(mock: Any, settings: MockCreationSettings<*>) {
                if (mock is GymRepository) {
                    `when`(mock.getAllSessionsWithSets()).thenReturn(sessionsFlow)
                    `when`(mock.getAllExercises()).thenReturn(exercisesFlow)
                }
            }
        }

        Mockito.framework().addListener(listener)
        try {
            mocks = MockitoAnnotations.openMocks(this)
        } finally {
            Mockito.framework().removeListener(listener)
        }

        spySets.add(set1)

        `when`(mockSession.id).thenReturn(1L)
        `when`(mockSession.startTime).thenReturn(System.currentTimeMillis() - 10_000)
        `when`(mockSessionWithSets.session).thenReturn(mockSession)
        `when`(mockSessionWithSets.sets).thenReturn(spySets)
        `when`(mockExercise.id).thenReturn(10L)

        sessionsFlow.value = listOf(mockSessionWithSets)
        exercisesFlow.value = listOf(mockExercise)

        collectorScope.launch {
            viewModel.currentSessionWithSets.collect()
        }

        collectorScope.launch {
            viewModel.activeExercisesGrouped.collect()
        }
    }

    @After
    fun tearDown() {
        collectorScope.cancel()
        viewModel.viewModelScope.cancel()
        mocks?.close()
    }

    @Test
    fun getCurrentSessionId() {
        assertEquals(-1L, viewModel.currentSessionId.value)

        viewModel.loadOrStartSession(1L)

        assertEquals(1L, viewModel.currentSessionId.value)
        assertNotEquals(-1L, viewModel.currentSessionId.value)
    }

    @Test
    fun getElapsedSeconds() {
        viewModel.loadOrStartSession(1L)
        viewModel.loadOrStartSession(1L)

        val seconds = viewModel.elapsedSeconds.value
        assertThat(seconds, allOf(greaterThan(9L), lessThan(16L)))
        assertThat(seconds, anyOf(equalTo(10L), greaterThan(10L)))
    }

    @Test
    fun getCurrentSessionWithSets() {
        assertNull(viewModel.currentSessionWithSets.value)
        assertThat(viewModel.currentSessionWithSets.value, nullValue())

        viewModel.loadOrStartSession(1L)

        assertNotNull(viewModel.currentSessionWithSets.value)
        assertThat(viewModel.currentSessionWithSets.value, notNullValue())
        assertSame(mockSessionWithSets, viewModel.currentSessionWithSets.value)
    }

    @Test
    fun getActiveExercisesGrouped() {
        viewModel.loadOrStartSession(1L)

        val result = viewModel.activeExercisesGrouped.value
        assertThat(result.size, `is`(1))
        assertThat(result[0].exercise, equalTo(mockExercise))
        assertThat(result.size, not(0))
        assertThat(result[0].sets, hasItem(set1))
        assertNotSame(spySets, result[0].sets)
        assertArrayEquals(arrayOf(set1), result[0].sets.toTypedArray())
    }

    @Test
    fun loadOrStartSession(): Unit = runBlocking {
        var name = ""

        `when`(mockRepository.getActiveSession()).thenReturn(null)
        `when`(mockRepository.startNewSession(Mockito.anyString())).thenAnswer {
            name = it.getArgument(0)
            42L
        }

        viewModel.loadOrStartSession(-1L)

        assertEquals(42L, viewModel.currentSessionId.value)
        assertThat(name, containsString("Workout"))
        assertThat(name, startsWith("Push"))
        assertThat(name, endsWith("Session"))

        val order = inOrder(mockRepository)
        order.verify(mockRepository).getActiveSession()
        order.verify(mockRepository).startNewSession("Push Workout Session")
        Unit
    }

    @Test
    fun addExerciseToWorkout(): Unit = runBlocking {
        viewModel.loadOrStartSession(1L)

        viewModel.addExerciseToWorkout(mockExercise)

        verify(spySets).add(set1)
        assertEquals(1, spySets.size)

        verify(mockRepository, times(1)).logSet(
            argThat { set ->
                set.workoutSessionId == 1L &&
                        set.exerciseId == 10L &&
                        set.setNumber == 2 &&
                        set.weightKg == 60.0 &&
                        set.reps == 10 &&
                        !set.isCompleted &&
                        set.timestamp > 0
            }
        )

        Unit
    }

    @Test
    fun addSetToExercise(): Unit = runBlocking {
        viewModel.loadOrStartSession(1L)

        viewModel.addSetToExercise(10L)

        verify(mockRepository, times(1)).logSet(
            argThat { set ->
                set.workoutSessionId == 1L &&
                        set.exerciseId == 10L &&
                        set.setNumber == 2 &&
                        set.weightKg == 80.0 &&
                        set.reps == 6 &&
                        !set.isCompleted &&
                        set.timestamp > 0
            }
        )
        Unit
    }

    @Test
    fun updateSet(): Unit = runBlocking {
        viewModel.updateSet(set1)

        verify(mockRepository, times(1)).updateSet(set1)
        Unit
    }

    @Test
    fun deleteSet(): Unit = runBlocking {
        viewModel.deleteSet(set1)

        verify(mockRepository, times(1)).deleteSet(set1)
        Unit
    }

    @Test
    fun finishSession(): Unit = runBlocking {
        viewModel.loadOrStartSession(1L)
        var finished = false

        viewModel.finishSession {
            finished = true
        }

        assertTrue(finished)
        verify(mockRepository, times(1)).finishSession(mockSession)
        Unit
    }

    @Test
    fun finishSession_noSession(): Unit = runBlocking {
        var finished = false

        viewModel.finishSession {
            finished = true
        }

        assertFalse(finished)
        verify(mockRepository, never()).finishSession(mockSession)
        Unit
    }

    @Test
    fun cancelSession(): Unit = runBlocking {
        viewModel.loadOrStartSession(1L)
        var cancelled = false

        viewModel.cancelSession {
            cancelled = true
        }

        assertTrue(cancelled)
        verify(mockRepository, times(1)).deleteSession(mockSession)
        Unit
    }

    @Test
    fun cancelSession_noSession(): Unit = runBlocking {
        var cancelled = false

        viewModel.cancelSession {
            cancelled = true
        }

        assertFalse(cancelled)
        verify(mockRepository, never()).deleteSession(mockSession)
        Unit
    }
}