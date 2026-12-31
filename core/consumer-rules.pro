# Retrofit
-keepattributes Signature
-keepattributes Exceptions
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# Gson / JSON serialization
-keep class com.example.capstoneandroidexpert.core.data.source.remote.response.** { *; }
-keep class com.example.capstoneandroidexpert.core.data.source.local.entity.** { *; }
-keep class com.example.capstoneandroidexpert.core.domain.model.** { *; }
-keepattributes SerializedName

# Room: kelas database hasil generate (MovieDatabase_Impl) dibuat lewat refleksi dengan
# konstruktor tanpa argumen, jadi konstruktornya harus dipertahankan
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Koin
-keep class org.koin.** { *; }
-keepnames class * implements org.koin.core.module.Module

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }

# SQLCipher (net.zetetic:sqlcipher-android): library memanggil class Java lewat JNI
-keep,includedescriptorclasses class net.zetetic.database.** { *; }
-keep,includedescriptorclasses interface net.zetetic.database.** { *; }
-keepclasseswithmembernames class net.zetetic.database.** {
    native <methods>;
}
-dontwarn net.zetetic.database.**
