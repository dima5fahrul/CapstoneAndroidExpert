# Tahap R8 milik modul core berjalan terhadap kode core saja tanpa tahu kelas mana yang dipakai
# modul app. Tanpa aturan ini kelas yang dipakai app ikut terhapus atau diganti nama, lalu R8
# modul app gagal dengan "Missing class". Shrinking dan obfuscation sebenarnya dikerjakan R8
# modul app yang memproses kode core bersama kode app. Aturan -keep yang spesifik untuk
# model, entity, Retrofit, Room, Koin, dan SQLCipher ada di consumer-rules.pro.
-keep class com.example.capstoneandroidexpert.core.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions,SourceFile,LineNumberTable
