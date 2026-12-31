package com.example.capstoneandroidexpert.core.data.source.local

import com.example.capstoneandroidexpert.core.data.source.local.entity.FavoriteMovieEntity
import com.example.capstoneandroidexpert.core.data.source.local.entity.MovieEntity
import com.example.capstoneandroidexpert.core.data.source.local.room.MovieDao
import kotlinx.coroutines.flow.Flow

class LocalDataSource(private val movieDao: MovieDao) {
    fun getAllMovie(): Flow<List<MovieEntity>> = movieDao.getAllMovie()
    fun insertMovie(movieList: List<MovieEntity>) = movieDao.insertMovie(movieList)

    fun getFavoriteMovie(): Flow<List<FavoriteMovieEntity>> = movieDao.getFavoriteMovie()
    fun isFavorite(movieId: Int): Flow<Boolean> = movieDao.isFavorite(movieId)
    fun setFavoriteMovie(movie: FavoriteMovieEntity, newState: Boolean) {
        if (newState) movieDao.insertFavorite(movie) else movieDao.deleteFavorite(movie.movieId)
    }
}
