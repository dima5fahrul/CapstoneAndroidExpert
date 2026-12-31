package com.example.capstoneandroidexpert.presentation.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import com.example.capstoneandroidexpert.core.domain.usecase.MovieUseCase
import com.example.capstoneandroidexpert.core.utils.SettingPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest

class MainViewModel(
    private val movieUseCase: MovieUseCase,
    private val pref: SettingPreferences,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    fun getThemeSettings() = pref.getThemeSetting().asLiveData()

    // Kategori dan kata kunci disimpan di SavedStateHandle supaya daftar film tetap sesuai
    // dengan kotak cari dan chip yang dipulihkan framework setelah proses dimatikan sistem.
    private val currentCategory = savedStateHandle.getStateFlow(KEY_CATEGORY, CATEGORY_ALL)
    private val searchQuery = savedStateHandle.getStateFlow(KEY_SEARCH_QUERY, "")
    private val retryTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val movies = combine(currentCategory, retryTrigger) { category, _ -> category }.flatMapLatest { category ->
        when (category) {
            "Now Playing" -> movieUseCase.getNowPlayingMovies()
            "Popular" -> movieUseCase.getPopularMovies()
            "Top Rated" -> movieUseCase.getTopRatedMovies()
            "Upcoming" -> movieUseCase.getUpcomingMovies()
            CATEGORY_SEARCH -> searchQuery.flatMapLatest { query ->
                movieUseCase.searchMovies(query)
            }
            else -> movieUseCase.getAllMovie()
        }
    }.asLiveData()

    /** True bila daftar film sedang menampilkan hasil pencarian. */
    val isSearching: Boolean
        get() = currentCategory.value == CATEGORY_SEARCH

    /** Memuat ulang kategori yang sedang aktif, dipakai tombol Try Again saat jaringan gagal. */
    fun retry() {
        retryTrigger.value += 1
    }

    fun setCategory(category: String) {
        savedStateHandle[KEY_CATEGORY] = category
    }

    fun setSearchQuery(query: String) {
        savedStateHandle[KEY_SEARCH_QUERY] = query
        savedStateHandle[KEY_CATEGORY] = CATEGORY_SEARCH
    }

    fun clearSearch() {
        // Pindah kategori lebih dulu agar pencarian dengan kata kunci kosong tidak sempat dijalankan.
        savedStateHandle[KEY_CATEGORY] = CATEGORY_ALL
        savedStateHandle[KEY_SEARCH_QUERY] = ""
    }

    private companion object {
        const val KEY_CATEGORY = "category"
        const val KEY_SEARCH_QUERY = "search_query"
        const val CATEGORY_ALL = "All"
        const val CATEGORY_SEARCH = "Search"
    }
}
