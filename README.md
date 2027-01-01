# Capstone Android Expert (Movie App)

Aplikasi daftar film berbasis API [TMDB](https://www.themoviedb.org/documentation/api) dengan arsitektur
Clean Architecture dan multi-modul.

| Modul | Jenis | Isi |
|-------|-------|-----|
| `app` | application | `MainActivity`, `HomeFragment`, `DetailActivity`, ViewModel, modul DI |
| `core` | library | data (Retrofit, Room + SQLCipher), domain (model, use case, repository), adapter, utilitas keamanan |
| `favorite` | dynamic feature | daftar film favorit |
| `setting` | dynamic feature | pengaturan tema |

Teknologi: Kotlin, Koin, Retrofit + OkHttp, Room + SQLCipher, Kotlin Flow, Navigation Component, Glide.

## Cara menjalankan

1. Buat file `local.properties` di root proyek (file ini tidak ikut di repo/zip). Android Studio biasanya sudah
   membuatnya dengan `sdk.dir`. Tambahkan token TMDB:

   ```properties
   tmdb.api.token=ISI_DENGAN_API_READ_ACCESS_TOKEN_TMDB
   ```

   Token yang dipakai adalah **API Read Access Token** (v4 auth) dari akun TMDB:
   Settings > API > API Read Access Token.

2. Sync Gradle, lalu jalankan konfigurasi `app` (butuh JDK 21, `minSdk` 30).
3. Jika token belum diisi, layar utama menampilkan pesan
   "Token TMDB belum diisi. Isi tmdb.api.token di local.properties" dan tombol Try Again.

Menjalankan tes unit: `./gradlew testDebugUnitTest`. Build rilis (R8 aktif): `./gradlew assembleRelease`.

## Teknik keamanan dan lokasi class-nya

| Teknik | Lokasi |
|--------|--------|
| **Obfuscation dan shrinking (R8/ProGuard)** | `app/build.gradle.kts` dan `core/build.gradle.kts` (`isMinifyEnabled = true` untuk debug dan release, `isShrinkResources = true` di release app), `app/proguard-rules.pro`, `app/proguard-debug-rules.pro` (khusus debug, supaya tes instrumented tetap jalan), `core/proguard-rules.pro` (tahap R8 milik core), `core/consumer-rules.pro` (aturan untuk Retrofit, Gson, Room, Koin, dan SQLCipher) |
| **Enkripsi database (SQLCipher)** | `core/.../core/di/DatabaseModule.kt` (`SupportOpenHelperFactory(passphrase)` pada Room, library `net.zetetic:sqlcipher-android`, mendukung page size 16 KB) |
| **Pengelolaan passphrase database** | `core/.../core/utils/SecureKeyManager.kt`: passphrase acak 32 byte untuk SQLCipher, dibungkus (AES/GCM) dengan key AES-256 di AndroidKeyStore, hasilnya disimpan di SharedPreferences privat. Passphrase mentah tidak pernah disimpan |
| **Certificate pinning** | `core/.../core/di/NetworkModule.kt` (`CertificatePinner`) dan `app/src/main/res/xml/network_security_config.xml`. Pin: sertifikat perantara Amazon RSA 2048 M04 dan root Amazon Root CA 1 untuk `api.themoviedb.org` |
| **Token API tidak ditulis di kode** | `core/build.gradle.kts` membaca `tmdb.api.token` dari `local.properties` ke `BuildConfig.TMDB_API_TOKEN` |
| **Deteksi root** | `core/.../core/utils/RootDetectionUtil.kt` (RootBeer), dipanggil di `MainActivity` |
| **Log HTTP hanya saat debug** | `NetworkModule.kt` (level `BODY` hanya jika `BuildConfig.DEBUG`) |
| **Database tidak ikut backup** | `app/src/main/res/xml/backup_rules.xml` dan `data_extraction_rules.xml` |

## Kualitas kode

- **LeakCanary** terpasang pada build debug (`debugImplementation`).
- **Unit test**: `DataMapperTest`, `MovieRepositoryTest`, `MovieInteractorTest` (modul `core`) dan
  `DetailViewModelTest` (modul `app`).
- **CI** (GitHub Actions, `.github/workflows/ci.yml`): ktlint, unit test + JaCoCo, `assembleRelease`, dan
  pemindaian dependency OWASP (`dependencyCheckAggregate`). Secret `TMDB_API_TOKEN` dan `NVD_API_KEY` diisi di repository secrets. Pemindaian OWASP tidak lagi memakai `continue-on-error`: kegagalannya menggagalkan job, dan tanpa `NVD_API_KEY` langkahnya dilewati dengan peringatan.
