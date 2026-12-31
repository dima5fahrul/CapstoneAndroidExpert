package com.example.capstoneandroidexpert.core.di

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.example.capstoneandroidexpert.core.data.source.local.room.MovieDatabase
import com.example.capstoneandroidexpert.core.utils.SecureKeyManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    factory { get<MovieDatabase>().movieDao() }
    single {
        // sqlcipher-android tidak memuat library native otomatis
        System.loadLibrary("sqlcipher")
        val passphrase = SecureKeyManager.getOrCreateDatabasePassphrase(androidContext())
        val factory: SupportSQLiteOpenHelper.Factory = SupportOpenHelperFactory(passphrase)
        Room.databaseBuilder(
            androidContext(),
            MovieDatabase::class.java,
            SecureKeyManager.DATABASE_NAME
        )
            .openHelperFactory(factory)
            .fallbackToDestructiveMigration()
            .build()
    }
}
