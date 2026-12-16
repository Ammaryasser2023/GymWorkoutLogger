
package com.example.gymworkoutlogger.ui.dashboard

import androidx.lifecycle.viewModelScope
import com.example.gymworkoutlogger.data.entity.WorkoutSession
import com.example.gymworkoutlogger.data.relation.PersonalRecordWithExercise
import com.example.gymworkoutlogger.data.relation.WorkoutSessionWithSets
import com.example.gymworkoutlogger.data.repository.GymRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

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
    lateinit var mockPersonalRecord: PersonalRecordWithExercise

    private lateinit var viewModel: DashboardViewModel

    private val sessionsFlow =
        MutableStateFlow<List<WorkoutSessionWithSets>>(emptyList())

    private val recordsFlow =
        MutableStateFlow<List<PersonalRecordWithExercise>>(emptyList())

    private val collectorScope = CoroutineScope(Dispatchers.Unconfined)

    private var mocks: AutoCloseable? = null

    @Before
    fun setUp(): Unit = runBlocking {
        mocks = MockitoAnnotations.openMocks(this@DashboardViewModelTest)

        `when`(mockRepository.getAllSessionsWithSets())
            .thenReturn(sessionsFlow)

        `when`(mockRepository.getAllPersonalRecords())
            .thenReturn(recordsFlow)

        `when`(mockRepository.getActiveSession())
            .thenReturn(null)

        viewModel = DashboardViewModel(mockRepository)

        collectorScope.launch {
            viewModel.recentSessions.collect()
        }

        collectorScope.launch {
            viewModel.personalRecords.collect()
        }
    }

    @After
    fun tearDown() {
        collectorScope.cancel()
        viewModel.viewModelScope.cancel()
        mocks?.close()
    }

    @Test
    fun getRecentSessions() {
        assertTrue(viewModel.recentSessions.value.isEmpty())

        sessionsFlow.value = listOf(mockSessionWithSets)

        assertEquals(1, viewModel.recentSessions.value.size)
        assertSame(mockSessionWithSets, viewModel.recentSessions.value[0])
    }

    @Test
    fun getPersonalRecords() {
        assertTrue(viewModel.personalRecords.value.isEmpty())

        recordsFlow.value = listOf(mockPersonalRecord)

        assertEquals(1, viewModel.personalRecords.value.size)
        assertSame(mockPersonalRecord, viewModel.personalRecords.value[0])
    }

    @Test
    fun getActiveSession() {
        assertNull(viewModel.activeSession.value)
    }

    @Test
    fun checkActiveSession(): Unit = runBlocking {
        `when`(mockRepository.getActiveSession())
            .thenReturn(mockSession)

        viewModel.checkActiveSession()

        assertNotNull(viewModel.activeSession.value)
        assertSame(mockSession, viewModel.activeSession.value)

        verify(mockRepository, times(2)).getActiveSession()
    }

    @Test
    fun checkActiveSession_noSession(): Unit = runBlocking {
        viewModel.checkActiveSession()

        assertNull(viewModel.activeSession.value)

        verify(mockRepository, times(2)).getActiveSession()
    }

    @Test
    fun startNewSession(): Unit = runBlocking {
        var receivedSessionId = -1L

        `when`(mockRepository.startNewSession("Push Workout"))
            .thenReturn(42L)

        `when`(mockRepository.getActiveSession())
            .thenReturn(mockSession)

        viewModel.startNewSession("Push Workout") { sessionId ->
            receivedSessionId = sessionId
        }

        assertEquals(42L, receivedSessionId)
        assertSame(mockSession, viewModel.activeSession.value)

        verify(mockRepository).startNewSession("Push Workout")
    }
}
