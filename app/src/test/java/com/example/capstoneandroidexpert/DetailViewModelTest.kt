package com.example.capstoneandroidexpert

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.capstoneandroidexpert.core.domain.model.Movie
import com.example.capstoneandroidexpert.core.domain.usecase.MovieUseCase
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
class DetailViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val movieUseCase: MovieUseCase = mockk()
    private lateinit var viewModel: DetailViewModel

    private val fakeMovie = Movie(
        movieId = 1,
        title = "Test Movie",
        overview = "Overview",
        posterPath = "https://image.tmdb.org/t/p/w500/poster.jpg",
        backdropPath = "https://image.tmdb.org/t/p/original/backdrop.jpg",
        releaseDate = "2024-01-01",
        voteAverage = 8.0,
        isFavorite = false
    )

    @Before
    fun setUp() {
        // asLiveData() memakai Dispatchers.Main yang tidak tersedia di unit test JVM
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = DetailViewModel(movieUseCase)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `setFavoriteMovie with true delegates to useCase`() {
        every { movieUseCase.setFavoriteMovie(fakeMovie, true) } returns Unit

        viewModel.setFavoriteMovie(fakeMovie, true)

        verify { movieUseCase.setFavoriteMovie(fakeMovie, true) }
    }

    @Test
    fun `setFavoriteMovie with false delegates to useCase`() {
        every { movieUseCase.setFavoriteMovie(fakeMovie, false) } returns Unit

        viewModel.setFavoriteMovie(fakeMovie, false)

        verify { movieUseCase.setFavoriteMovie(fakeMovie, false) }
    }

    @Test
    fun `isFavorite exposes the favorite status from the useCase`() {
        every { movieUseCase.isFavorite(1) } returns flowOf(true)

        var received: Boolean? = null
        val liveData = viewModel.isFavorite(1)
        liveData.observeForever { received = it }

        assertEquals(true, received)
    }
}
