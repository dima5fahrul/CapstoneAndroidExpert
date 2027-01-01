# Hanya dipakai build debug. APK tes instrumented (AndroidJUnitRunner) memakai kelas library yang
# diambil dari APK aplikasi (Kotlin stdlib, coroutines, Room). Kalau R8 menghapus atau mengoptimalkan
# kelas itu, proses tes crash dengan NoClassDefFoundError atau NoSuchMethodError, jadi debug tidak
# di-shrink dan tidak dioptimalkan. isMinifyEnabled tetap aktif. Build release tidak memuat berkas ini.
-dontshrink
-dontoptimize
