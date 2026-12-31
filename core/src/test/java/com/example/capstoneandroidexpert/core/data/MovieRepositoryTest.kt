package com.example.capstoneandroidexpert.core.data

import app.cash.turbine.test
import com.example.capstoneandroidexpert.core.data.source.local.LocalDataSource
import com.example.capstoneandroidexpert.core.data.source.local.entity.FavoriteMovieEntity
import com.example.capstoneandroidexpert.core.data.source.local.entity.MovieEntity
import com.example.capstoneandroidexpert.core.data.source.remote.RemoteDataSource
import com.example.capstoneandroidexpert.core.data.source.remote.network.ApiResponse
import com.example.capstoneandroidexpert.core.data.source.remote.response.MovieResponse
import com.example.capstoneandroidexpert.core.domain.model.Movie
import com.example.capstoneandroidexpert.core.utils.AppExecutors
import com.example.capstoneandroidexpert.core.utils.DataMapper
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.Executor

class MovieRepositoryTest {

    private val localDataSource: LocalDataSource = mockk()
    private val remoteDataSource: RemoteDataSource = mockk()
    private val appExecutors: AppExecutors = mockk()
    private lateinit var repository: MovieRepository

    private val fakeEntity = FavoriteMovieEntity(
        movieId = 1,
        title = "Test Movie",
        overview = "Overview",
        posterPath = "https://image.tmdb.org/t/p/w500/poster.jpg",
        backdropPath = "https://image.tmdb.org/t/p/original/backdrop.jpg",
        releaseDate = "2024-01-01",
        voteAverage = 8.5
    )

    private val expectedDomain = Movie(
        movieId = 1,
        title = "Test Movie",
        overview = "Overview",
        posterPath = "https://image.tmdb.org/t/p/w500/poster.jpg",
        backdropPath = "https://image.tmdb.org/t/p/original/backdrop.jpg",
        releaseDate = "2024-01-01",
        voteAverage = 8.5,
        isFavorite = true
    )

    private val cachedEntity = MovieEntity(
        movieId = 1,
        title = "Cached Movie",
        overview = "Overview",
        posterPath = "https://image.tmdb.org/t/p/w500/cached.jpg",
        backdropPath = "https://image.tmdb.org/t/p/original/cached.jpg",
        releaseDate = "2024-01-01",
        voteAverage = 7.5
    )

    private val movieResponse = MovieResponse(
        id = 2,
        title = "Remote Movie",
        overview = "Overview",
        posterPath = "/remote.jpg",
        backdropPath = "/remote-backdrop.jpg",
        releaseDate = "2024-02-02",
        voteAverage = 6.5
    )

    @Before
    fun setUp() {
        repository = MovieRepository(remoteDataSource, localDataSource, appExecutors)
    }

    @Test
    fun `getFavoriteMovie returns mapped domain list`() = runTest {
        every { localDataSource.getFavoriteMovie() } returns flowOf(listOf(fakeEntity))

        repository.getFavoriteMovie().test {
            val result = awaitItem()
            assertEquals(1, result.size)
            assertEquals(expectedDomain.movieId, result[0].movieId)
            assertEquals(expectedDomain.title, result[0].title)
            assertEquals(true, result[0].isFavorite)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `getFavoriteMovie returns empty list when no favorites`() = runTest {
        every { localDataSource.getFavoriteMovie() } returns flowOf(emptyList())

        repository.getFavoriteMovie().test {
            val result = awaitItem()
            assertEquals(0, result.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `setFavoriteMovie executes on disk IO executor`() {
        val directExecutor = Executor { it.run() }
        every { appExecutors.diskIO() } returns directExecutor
        every { localDataSource.setFavoriteMovie(any(), any()) } returns Unit

        repository.setFavoriteMovie(expectedDomain, true)

        verify { appExecutors.diskIO() }
        verify { localDataSource.setFavoriteMovie(fakeEntity, true) }
    }

    @Test
    fun `setFavoriteMovie with false removes the movie from favorites`() {
        val directExecutor = Executor { it.run() }
        every { appExecutors.diskIO() } returns directExecutor
        every { localDataSource.setFavoriteMovie(any(), any()) } returns Unit

        repository.setFavoriteMovie(expectedDomain, false)

        verify { localDataSource.setFavoriteMovie(fakeEntity, false) }
    }

    @Test
    fun `isFavorite delegates to local data source`() = runTest {
        every { localDataSource.isFavorite(1) } returns flowOf(true)

        repository.isFavorite(1).test {
            assertEquals(true, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `getAllMovie serves the cache without calling the API when the cache has data`() = runTest {
        every { localDataSource.getAllMovie() } returns flowOf(listOf(cachedEntity))

        repository.getAllMovie().test {
            assertTrue(awaitItem() is Resource.Loading)
            val success = awaitItem()
            assertTrue(success is Resource.Success)
            assertEquals(listOf(1), success.data?.map { it.movieId })
            awaitComplete()
        }

        verify(exactly = 0) { remoteDataSource.getAllMovie() }
    }

    @Test
    fun `getAllMovie fetches from the API and saves it when the cache is empty`() = runTest {
        every { localDataSource.getAllMovie() } returnsMany
            listOf(flowOf(emptyList()), flowOf(listOf(cachedEntity)))
        every { remoteDataSource.getAllMovie() } returns flowOf(ApiResponse.Success(listOf(movieResponse)))
        every { localDataSource.insertMovie(any()) } returns Unit

        repository.getAllMovie().test {
            assertTrue(awaitItem() is Resource.Loading)
            val loadingWithCache = awaitItem()
            assertTrue(loadingWithCache is Resource.Loading)
            assertEquals(emptyList<Movie>(), loadingWithCache.data)
            val success = awaitItem()
            assertTrue(success is Resource.Success)
            assertEquals(listOf(1), success.data?.map { it.movieId })
            awaitComplete()
        }

        verify { localDataSource.insertMovie(DataMapper.mapResponsesToEntities(listOf(movieResponse))) }
    }

    @Test
    fun `getAllMovie shows an empty list and saves nothing when the API returns no data`() = runTest {
        every { localDataSource.getAllMovie() } returnsMany
            listOf(flowOf(emptyList()), flowOf(emptyList()))
        every { remoteDataSource.getAllMovie() } returns flowOf(ApiResponse.Empty)

        repository.getAllMovie().test {
            assertTrue(awaitItem() is Resource.Loading)
            assertTrue(awaitItem() is Resource.Loading)
            val success = awaitItem()
            assertTrue(success is Resource.Success)
            assertEquals(emptyList<Movie>(), success.data)
            awaitComplete()
        }

        verify(exactly = 0) { localDataSource.insertMovie(any()) }
    }

    @Test
    fun `getAllMovie reports the error and stops when the API fails and the cache is empty`() = runTest {
        every { localDataSource.getAllMovie() } returns flowOf(emptyList())
        every { remoteDataSource.getAllMovie() } returns flowOf(ApiResponse.Error("boom"))

        repository.getAllMovie().test {
            assertTrue(awaitItem() is Resource.Loading)
            assertTrue(awaitItem() is Resource.Loading)
            val error = awaitItem()
            assertTrue(error is Resource.Error)
            assertEquals("boom", error.message)
            assertEquals(emptyList<Movie>(), error.data)
            awaitComplete()
        }

        verify(exactly = 0) { localDataSource.insertMovie(any()) }
        verify(exactly = 1) { localDataSource.getAllMovie() }
    }
}
