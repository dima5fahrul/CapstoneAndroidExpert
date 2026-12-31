package com.example.capstoneandroidexpert

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import com.example.capstoneandroidexpert.core.domain.model.Movie
import com.example.capstoneandroidexpert.core.domain.usecase.MovieUseCase

class DetailViewModel(private val movieUseCase: MovieUseCase) : ViewModel() {

    /** Status favorit dibaca dari database, jadi tetap benar setelah rotasi layar. */
    fun isFavorite(movieId: Int): LiveData<Boolean> = movieUseCase.isFavorite(movieId).asLiveData()

    fun setFavoriteMovie(movie: Movie, newStatus: Boolean) =
        movieUseCase.setFavoriteMovie(movie, newStatus)
}
