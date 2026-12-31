package com.example.capstoneandroidexpert.core.data.source.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.capstoneandroidexpert.core.data.source.local.entity.FavoriteMovieEntity
import com.example.capstoneandroidexpert.core.data.source.local.entity.MovieEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieDao {
    @Query("SELECT * FROM movie")
    fun getAllMovie(): Flow<List<MovieEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertMovie(movie: List<MovieEntity>)

    @Query("SELECT * FROM favorite_movie")
    fun getFavoriteMovie(): Flow<List<FavoriteMovieEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_movie WHERE movieId = :movieId)")
    fun isFavorite(movieId: Int): Flow<Boolean>

    // Insert-or-replace: aman dipakai walau film belum pernah ada di tabel favorit
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertFavorite(movie: FavoriteMovieEntity)

    @Query("DELETE FROM favorite_movie WHERE movieId = :movieId")
    fun deleteFavorite(movieId: Int)
}
