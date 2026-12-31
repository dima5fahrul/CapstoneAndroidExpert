package com.example.capstoneandroidexpert

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.bumptech.glide.Glide
import com.example.capstoneandroidexpert.core.domain.model.Movie
import com.example.capstoneandroidexpert.databinding.ActivityDetailBinding
import org.koin.androidx.viewmodel.ext.android.viewModel

class DetailActivity : AppCompatActivity() {

    private val detailViewModel: DetailViewModel by viewModel()
    private lateinit var binding: ActivityDetailBinding
    private var isFavorite = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = ""

        binding.toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        val detailMovie = IntentCompat.getSerializableExtra(intent, MainActivity.EXTRA_DATA, Movie::class.java)
        if (detailMovie == null) {
            finish()
            return
        }
        showDetailMovie(detailMovie)
    }

    private fun showDetailMovie(detailMovie: Movie) {
        supportActionBar?.title = detailMovie.title
        binding.tvDetailTitle.text = detailMovie.title
        binding.tvDetailReleaseDate.text = detailMovie.releaseDate
        binding.tvDetailRating.text = getString(R.string.rating_format, detailMovie.voteAverage)
        binding.ratingBar.rating = (detailMovie.voteAverage / 2).toFloat()
        binding.tvDetailOverview.text = detailMovie.overview

        Glide.with(this)
            .load(detailMovie.posterPath)
            .into(binding.ivDetailPoster)

        Glide.with(this)
            .load(detailMovie.backdropPath)
            .into(binding.ivBackdrop)

        // Status favorit diamati dari database lewat ViewModel, bukan dibaca dari Intent
        detailViewModel.isFavorite(detailMovie.movieId).observe(this) { favorite ->
            isFavorite = favorite
            setStatusFavorite(favorite)
        }
        binding.fabFavorite.setOnClickListener {
            detailViewModel.setFavoriteMovie(detailMovie, !isFavorite)
        }
    }

    private fun setStatusFavorite(statusFavorite: Boolean) {
        val icon = if (statusFavorite) {
            com.example.capstoneandroidexpert.core.R.drawable.ic_favorite
        } else {
            com.example.capstoneandroidexpert.core.R.drawable.ic_favorite_border
        }
        binding.fabFavorite.setImageDrawable(ContextCompat.getDrawable(this, icon))
        binding.fabFavorite.contentDescription = getString(
            if (statusFavorite) R.string.remove_from_favorite else R.string.add_to_favorite
        )
    }
}
