
package com.example.gymworkoutlogger.ui.exercise

import androidx.lifecycle.viewModelScope
import com.example.gymworkoutlogger.data.entity.Exercise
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.verify
import org.mockito.MockitoAnnotations

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ExerciseViewModelTest {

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

    private lateinit var viewModel: ExerciseViewModel

    private val exercisesFlow =
        MutableStateFlow<List<Exercise>>(emptyList())

    private val categoriesFlow =
        MutableStateFlow<List<String>>(emptyList())

    private val collectorScope = CoroutineScope(Dispatchers.Unconfined)

    private var mocks: AutoCloseable? = null

    @Before
    fun setUp() {
        mocks = MockitoAnnotations.openMocks(this)

        `when`(mockRepository.getAllExercises())
            .thenReturn(exercisesFlow)

        `when`(mockRepository.getAllCategories())
            .thenReturn(categoriesFlow)

        viewModel = ExerciseViewModel(mockRepository)

        collectorScope.launch {
            viewModel.filteredExercises.collect()
        }

        collectorScope.launch {
            viewModel.categories.collect()
        }
    }

    @After
    fun tearDown() {
        collectorScope.cancel()
        viewModel.viewModelScope.cancel()
        mocks?.close()
    }

    private fun createExercise(
        id: Long,
        name: String,
        category: String,
        notes: String
    ) = Exercise(
        id = id,
        name = name,
        category = category,
        notes = notes
    )

    @Test
    fun getSearchQuery() {
        assertEquals("", viewModel.searchQuery.value)
    }

    @Test
    fun setSearchQuery() {
        viewModel.setSearchQuery("Bench Press")

        assertEquals("Bench Press", viewModel.searchQuery.value)
    }

    @Test
    fun getSelectedCategory() {
        assertEquals(null, viewModel.selectedCategory.value)
    }

    @Test
    fun setSelectedCategory() {
        viewModel.setSelectedCategory("Chest")

        assertEquals("Chest", viewModel.selectedCategory.value)
    }

    @Test
    fun getCategories() {
        categoriesFlow.value = listOf("Chest", "Back", "Legs")

        assertEquals(
            listOf("Chest", "Back", "Legs"),
            viewModel.categories.value
        )
    }

    @Test
    fun getFilteredExercises() {
        val exercise1 = createExercise(
            1L, "Bench Press", "Chest", "Barbell exercise"
        )

        val exercise2 = createExercise(
            2L, "Squat", "Legs", "Leg exercise"
        )

        exercisesFlow.value = listOf(exercise1, exercise2)

        assertEquals(2, viewModel.filteredExercises.value.size)
    }

    @Test
    fun filterExercisesBySearchQuery() {
        val exercise1 = createExercise(
            1L, "Bench Press", "Chest", "Barbell exercise"
        )

        val exercise2 = createExercise(
            2L, "Squat", "Legs", "Leg exercise"
        )

        exercisesFlow.value = listOf(exercise1, exercise2)

        viewModel.setSearchQuery("Bench")

        assertEquals(1, viewModel.filteredExercises.value.size)
        assertEquals(
            "Bench Press",
            viewModel.filteredExercises.value[0].name
        )
    }

    @Test
    fun filterExercisesByNotes() {
        val exercise1 = createExercise(
            1L, "Bench Press", "Chest", "Barbell exercise"
        )

        val exercise2 = createExercise(
            2L, "Squat", "Legs", "Leg exercise"
        )

        exercisesFlow.value = listOf(exercise1, exercise2)

        viewModel.setSearchQuery("Barbell")

        assertEquals(1, viewModel.filteredExercises.value.size)
        assertEquals(
            "Bench Press",
            viewModel.filteredExercises.value[0].name
        )
    }

    @Test
    fun filterExercisesByCategory() {
        val exercise1 = createExercise(
            1L, "Bench Press", "Chest", "Barbell exercise"
        )

        val exercise2 = createExercise(
            2L, "Squat", "Legs", "Leg exercise"
        )

        exercisesFlow.value = listOf(exercise1, exercise2)

        viewModel.setSelectedCategory("Chest")

        assertEquals(1, viewModel.filteredExercises.value.size)
        assertEquals(
            "Bench Press",
            viewModel.filteredExercises.value[0].name
        )
    }

    @Test
    fun filterExercisesByAllCategory() {
        val exercise1 = createExercise(
            1L, "Bench Press", "Chest", "Barbell exercise"
        )

        val exercise2 = createExercise(
            2L, "Squat", "Legs", "Leg exercise"
        )

        exercisesFlow.value = listOf(exercise1, exercise2)

        viewModel.setSelectedCategory("All")

        assertEquals(2, viewModel.filteredExercises.value.size)
    }

    @Test
    fun filterExercisesBySearchAndCategory() {
        val exercise1 = createExercise(
            1L, "Bench Press", "Chest", "Barbell exercise"
        )

        val exercise2 = createExercise(
            2L, "Incline Bench Press", "Chest", "Dumbbell exercise"
        )

        val exercise3 = createExercise(
            3L, "Squat", "Legs", "Leg exercise"
        )

        exercisesFlow.value = listOf(exercise1, exercise2, exercise3)

        viewModel.setSearchQuery("Bench")
        viewModel.setSelectedCategory("Chest")

        assertEquals(2, viewModel.filteredExercises.value.size)
    }

    @Test
    fun saveExercise_insertNewExercise() = runBlocking {
        val exercise = createExercise(
            0L, "Bench Press", "Chest", "Barbell exercise"
        )

        viewModel.saveExercise(
            0L,
            "Bench Press",
            "Chest",
            "Barbell exercise"
        )

        verify(mockRepository).insertExercise(exercise)

        Unit
    }

    @Test
    fun saveExercise_updateExistingExercise() = runBlocking {
        val exercise = createExercise(
            1L, "Bench Press", "Chest", "Updated notes"
        )

        viewModel.saveExercise(
            1L,
            "Bench Press",
            "Chest",
            "Updated notes"
        )

        verify(mockRepository).updateExercise(exercise)
    }

    @Test
    fun deleteExercise() = runBlocking {
        val exercise = createExercise(
            1L, "Bench Press", "Chest", "Barbell exercise"
        )

        viewModel.deleteExercise(exercise)

        verify(mockRepository).deleteExercise(exercise)
    }
}
