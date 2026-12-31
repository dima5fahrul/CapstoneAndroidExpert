package com.example.capstoneandroidexpert.core.data.source.local.room

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.capstoneandroidexpert.core.data.source.local.entity.FavoriteMovieEntity
import com.example.capstoneandroidexpert.core.data.source.local.entity.MovieEntity

@Database(entities = [MovieEntity::class, FavoriteMovieEntity::class], version = 2, exportSchema = false)
abstract class MovieDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao
}
