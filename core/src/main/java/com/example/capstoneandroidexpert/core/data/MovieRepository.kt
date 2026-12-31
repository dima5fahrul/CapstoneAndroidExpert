package com.example.capstoneandroidexpert.core.data

import com.example.capstoneandroidexpert.core.data.source.local.LocalDataSource
import com.example.capstoneandroidexpert.core.data.source.remote.RemoteDataSource
import com.example.capstoneandroidexpert.core.data.source.remote.network.ApiResponse
import com.example.capstoneandroidexpert.core.domain.model.Movie
import com.example.capstoneandroidexpert.core.domain.repository.IMovieRepository
import com.example.capstoneandroidexpert.core.utils.AppExecutors
import com.example.capstoneandroidexpert.core.utils.DataMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class MovieRepository(
    private val remoteDataSource: RemoteDataSource,
    private val localDataSource: LocalDataSource,
    private val appExecutors: AppExecutors
) : IMovieRepository {

    override fun getAllMovie(): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        val cached = cachedMovies().first()
        if (cached.isEmpty()) {
            emit(Resource.Loading(cached))
            val failure = refreshCache()
            if (failure != null) {
                emit(Resource.Error(failure, cached))
                return@flow
            }
        }
        // Database menjadi satu-satunya sumber data yang diamati UI
        emitAll(cachedMovies().map { Resource.Success(it) })
    }.flowOn(Dispatchers.IO)

    private fun cachedMovies(): Flow<List<Movie>> =
        localDataSource.getAllMovie().map { DataMapper.mapEntitiesToDomain(it) }

    /**
     * Mengisi cache dari API. Mengembalikan pesan error jika gagal, atau null jika berhasil
     * (respons kosong dianggap berhasil dan tidak mengubah cache).
     */
    private suspend fun refreshCache(): String? =
        when (val response = remoteDataSource.getAllMovie().first()) {
            is ApiResponse.Success -> {
                localDataSource.insertMovie(DataMapper.mapResponsesToEntities(response.data))
                null
            }
            is ApiResponse.Empty -> null
            is ApiResponse.Error -> response.errorMessage
        }

    override fun getNowPlayingMovies(): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        when (val apiResponse = remoteDataSource.getNowPlayingMovies().first()) {
            is ApiResponse.Success -> emit(Resource.Success(DataMapper.mapResponsesToDomain(apiResponse.data)))
            is ApiResponse.Empty -> emit(Resource.Success(emptyList()))
            is ApiResponse.Error -> emit(Resource.Error(apiResponse.errorMessage))
        }
    }

    override fun getPopularMovies(): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        when (val apiResponse = remoteDataSource.getPopularMovies().first()) {
            is ApiResponse.Success -> emit(Resource.Success(DataMapper.mapResponsesToDomain(apiResponse.data)))
            is ApiResponse.Empty -> emit(Resource.Success(emptyList()))
            is ApiResponse.Error -> emit(Resource.Error(apiResponse.errorMessage))
        }
    }

    override fun getTopRatedMovies(): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        when (val apiResponse = remoteDataSource.getTopRatedMovies().first()) {
            is ApiResponse.Success -> emit(Resource.Success(DataMapper.mapResponsesToDomain(apiResponse.data)))
            is ApiResponse.Empty -> emit(Resource.Success(emptyList()))
            is ApiResponse.Error -> emit(Resource.Error(apiResponse.errorMessage))
        }
    }

    override fun getUpcomingMovies(): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        when (val apiResponse = remoteDataSource.getUpcomingMovies().first()) {
            is ApiResponse.Success -> emit(Resource.Success(DataMapper.mapResponsesToDomain(apiResponse.data)))
            is ApiResponse.Empty -> emit(Resource.Success(emptyList()))
            is ApiResponse.Error -> emit(Resource.Error(apiResponse.errorMessage))
        }
    }

    override fun searchMovies(query: String): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading())
        when (val apiResponse = remoteDataSource.searchMovies(query).first()) {
            is ApiResponse.Success -> emit(Resource.Success(DataMapper.mapResponsesToDomain(apiResponse.data)))
            is ApiResponse.Empty -> emit(Resource.Success(emptyList()))
            is ApiResponse.Error -> emit(Resource.Error(apiResponse.errorMessage))
        }
    }

    override fun getFavoriteMovie(): Flow<List<Movie>> {
        return localDataSource.getFavoriteMovie().map {
            DataMapper.mapFavoriteEntitiesToDomain(it)
        }
    }

    override fun isFavorite(movieId: Int): Flow<Boolean> = localDataSource.isFavorite(movieId)

    override fun setFavoriteMovie(movie: Movie, state: Boolean) {
        val favoriteEntity = DataMapper.mapDomainToFavoriteEntity(movie)
        appExecutors.diskIO().execute { localDataSource.setFavoriteMovie(favoriteEntity, state) }
    }
}
