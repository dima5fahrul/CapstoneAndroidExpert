package com.example.capstoneandroidexpert.core.di

import com.example.capstoneandroidexpert.core.BuildConfig
import com.example.capstoneandroidexpert.core.data.source.remote.network.ApiService
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

val networkModule = module {
    single {
        // Pin dipasang pada sertifikat perantara dan root CA, bukan sertifikat daun, karena
        // sertifikat daun diganti secara berkala. Root CA berfungsi sebagai pin cadangan.
        // Kedua pin harus sama dengan res/xml/network_security_config.xml di modul app.
        val certificatePinner = CertificatePinner.Builder()
            .add("api.themoviedb.org", "sha256/G9LNNAql897egYsabashkzUCTEJkWBzgoEtk8X/678c=") // Amazon RSA 2048 M04
            .add("api.themoviedb.org", "sha256/++MBgDH5WGvL9Bcn5Be30cRcL0f5O+NyoXuWtQdX1aI=") // Amazon Root CA 1
            .build()

        // Log HTTP hanya untuk build debug agar data tidak bocor lewat logcat di rilis
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        OkHttpClient.Builder()
            .certificatePinner(certificatePinner)
            .addInterceptor(loggingInterceptor)
            .addInterceptor { chain ->
                if (BuildConfig.TMDB_API_TOKEN.isBlank()) {
                    // Pesan ini tampil di layar error agar jelas apa yang perlu dilakukan
                    throw IOException("Token TMDB belum diisi. Isi tmdb.api.token di local.properties (lihat README).")
                }
                val request = chain.request().newBuilder()
                    .addHeader("Authorization", "Bearer ${BuildConfig.TMDB_API_TOKEN}")
                    .addHeader("accept", "application/json")
                    .build()
                chain.proceed(request)
            }
            .connectTimeout(120, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }
    single {
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.themoviedb.org/3/")
            .addConverterFactory(GsonConverterFactory.create())
            .client(get())
            .build()
        retrofit.create(ApiService::class.java)
    }
}
