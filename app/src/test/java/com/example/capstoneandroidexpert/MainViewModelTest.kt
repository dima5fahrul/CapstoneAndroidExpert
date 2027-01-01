package com.example.capstoneandroidexpert

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.SavedStateHandle
import com.example.capstoneandroidexpert.core.data.Resource
import com.example.capstoneandroidexpert.core.domain.model.Movie
import com.example.capstoneandroidexpert.core.domain.usecase.MovieUseCase
import com.example.capstoneandroidexpert.core.utils.SettingPreferences
import com.example.capstoneandroidexpert.presentation.home.MainViewModel
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val movieUseCase: MovieUseCase = mockk()
    private val preferences: SettingPreferences = mockk()

    private fun movie(id: Int, title: String) = Movie(
        movieId = id,
        title = title,
        overview = "Overview",
        posterPath = "poster",
        backdropPath = "backdrop",
        releaseDate = "2024-01-01",
        voteAverage = 8.0,
        isFavorite = false
    )

    private val allMovies = listOf(movie(1, "All Movie"))
    private val popularMovies = listOf(movie(2, "Popular Movie"))
    private val batmanMovies = listOf(movie(3, "The Batman"))

    @Before
    fun setUp() {
        // asLiveData() memakai Dispatchers.Main yang tidak tersedia di unit test JVM
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { movieUseCase.getAllMovie() } returns flowOf(Resource.Success(allMovies))
        every { movieUseCase.getPopularMovies() } returns flowOf(Resource.Success(popularMovies))
        every { movieUseCase.searchMovies("batman") } returns flowOf(Resource.Success(batmanMovies))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(savedState: Map<String, Any?> = emptyMap()) =
        MainViewModel(movieUseCase, preferences, SavedStateHandle(savedState))

    private fun MainViewModel.latestMovies(): List<Movie>? {
        var latest: List<Movie>? = null
        movies.observeForever { latest = it.data }
        return latest
    }

    @Test
    fun `starts with the All category when nothing was saved`() {
        val viewModel = createViewModel()

        assertEquals(allMovies, viewModel.latestMovies())
    }

    @Test
    fun `restores the search results after process death`() {
        val viewModel = createViewModel(
            mapOf("category" to "Search", "search_query" to "batman")
        )

        assertEquals(batmanMovies, viewModel.latestMovies())
        verify(exactly = 0) { movieUseCase.getAllMovie() }
    }

    @Test
    fun `restores the selected category after process death`() {
        val viewModel = createViewModel(mapOf("category" to "Popular"))

        assertEquals(popularMovies, viewModel.latestMovies())
        verify(exactly = 0) { movieUseCase.getAllMovie() }
    }

    @Test
    fun `setCategory switches the list and is kept in the saved state`() {
        val savedState = SavedStateHandle()
        val viewModel = MainViewModel(movieUseCase, preferences, savedState)
        var latest: List<Movie>? = null
        viewModel.movies.observeForever { latest = it.data }

        viewModel.setCategory("Popular")

        assertEquals(popularMovies, latest)
        assertEquals("Popular", savedState.get<String>("category"))
    }

    @Test
    fun `setSearchQuery switches to search and is kept in the saved state`() {
        val savedState = SavedStateHandle()
        val viewModel = MainViewModel(movieUseCase, preferences, savedState)
        var latest: List<Movie>? = null
        viewModel.movies.observeForever { latest = it.data }

        viewModel.setSearchQuery("batman")

        assertEquals(batmanMovies, latest)
        assertEquals("Search", savedState.get<String>("category"))
        assertEquals("batman", savedState.get<String>("search_query"))
    }

    @Test
    fun `clearSearch goes back to All and clears the saved query`() {
        val savedState = SavedStateHandle(mapOf("category" to "Search", "search_query" to "batman"))
        val viewModel = MainViewModel(movieUseCase, preferences, savedState)
        var latest: List<Movie>? = null
        viewModel.movies.observeForever { latest = it.data }

        viewModel.clearSearch()

        assertEquals(allMovies, latest)
        assertEquals("All", savedState.get<String>("category"))
        assertEquals("", savedState.get<String>("search_query"))
        verify(exactly = 0) { movieUseCase.searchMovies("") }
    }

    @Test
    fun `isSearching is true only while the Search category is active`() {
        val viewModel = createViewModel()
        assertEquals(false, viewModel.isSearching)

        viewModel.setSearchQuery("batman")
        assertEquals(true, viewModel.isSearching)

        viewModel.setCategory("Popular")
        assertEquals(false, viewModel.isSearching)
    }

    @Test
    fun `isSearching is restored together with the saved category`() {
        val viewModel = createViewModel(mapOf("category" to "Search", "search_query" to "batman"))

        assertEquals(true, viewModel.isSearching)
    }
}
