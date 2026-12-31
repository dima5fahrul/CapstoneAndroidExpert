# Keep line numbers for crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Aturan untuk modul core (model, entity, Retrofit, Room, Koin, SQLCipher) dibawa oleh
# core/consumer-rules.pro, jadi tidak ada aturan -keep untuk seluruh paket core di sini.
# Dengan begitu class yang tidak butuh refleksi tetap bisa di-obfuscate.

# Navigation safe args
-keep class * extends androidx.navigation.NavArgs { *; }

# Glide
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep class com.bumptech.glide.** { *; }
