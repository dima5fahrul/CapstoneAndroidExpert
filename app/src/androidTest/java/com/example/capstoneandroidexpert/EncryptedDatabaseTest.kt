package com.example.capstoneandroidexpert

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.capstoneandroidexpert.core.data.source.local.entity.FavoriteMovieEntity
import com.example.capstoneandroidexpert.core.data.source.local.room.MovieDatabase
import com.example.capstoneandroidexpert.core.utils.SecureKeyManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Menguji lapisan database terenkripsi pada perangkat nyata/emulator:
 * pembuatan passphrase lewat AndroidKeyStore, pembukaan database SQLCipher, dan favorit.
 */
@RunWith(AndroidJUnit4::class)
class EncryptedDatabaseTest {

    private lateinit var context: Context
    private var database: MovieDatabase? = null

    private val movie = FavoriteMovieEntity(
        movieId = 42,
        title = "Test Movie",
        overview = "Overview",
        posterPath = "https://image.tmdb.org/t/p/w500/poster.jpg",
        backdropPath = "https://image.tmdb.org/t/p/original/backdrop.jpg",
        releaseDate = "2024-01-01",
        voteAverage = 8.5
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(SecureKeyManager.DATABASE_NAME)
    }

    @After
    fun tearDown() {
        database?.close()
        context.deleteDatabase(SecureKeyManager.DATABASE_NAME)
    }

    private fun openDatabase(): MovieDatabase {
        System.loadLibrary("sqlcipher")
        val passphrase = SecureKeyManager.getOrCreateDatabasePassphrase(context)
        val factory: SupportSQLiteOpenHelper.Factory = SupportOpenHelperFactory(passphrase)
        return Room.databaseBuilder(context, MovieDatabase::class.java, SecureKeyManager.DATABASE_NAME)
            .openHelperFactory(factory)
            .allowMainThreadQueries()
            .build()
            .also { database = it }
    }

    @Test
    fun passphraseIsNotNullAndStableAcrossCalls() {
        val first = SecureKeyManager.getOrCreateDatabasePassphrase(context)
        val second = SecureKeyManager.getOrCreateDatabasePassphrase(context)

        assertEquals(32, first.size)
        assertTrue(first.contentEquals(second))
        assertFalse(first.all { it == 0.toByte() })
    }

    @Test
    fun favoriteFromAnyCategoryIsSavedAndRemoved() = runBlocking {
        val dao = openDatabase().movieDao()

        // Film belum ada di tabel cache `movie` (mis. dari kategori Popular), tetap harus tersimpan
        assertFalse(dao.isFavorite(movie.movieId).first())
        dao.insertFavorite(movie)
        assertTrue(dao.isFavorite(movie.movieId).first())
        assertEquals(listOf(movie), dao.getFavoriteMovie().first())
        assertTrue(dao.getAllMovie().first().isEmpty())

        dao.deleteFavorite(movie.movieId)
        assertFalse(dao.isFavorite(movie.movieId).first())
        assertTrue(dao.getFavoriteMovie().first().isEmpty())
    }

    @Test
    fun dataSurvivesReopenWithSamePassphrase() = runBlocking {
        openDatabase().movieDao().insertFavorite(movie)
        database?.close()

        val reopened = openDatabase().movieDao()
        assertEquals(listOf(movie), reopened.getFavoriteMovie().first())
    }

    @Test
    fun databaseFileIsEncrypted() {
        openDatabase().movieDao().insertFavorite(movie)
        database?.close()

        val header = context.getDatabasePath(SecureKeyManager.DATABASE_NAME).inputStream().use { input ->
            ByteArray(15).also { input.read(it) }
        }
        assertNotEquals("SQLite format 3", String(header, Charsets.US_ASCII))
    }
}
