# Apex Coach Release R8 / ProGuard Rules

# Preserve source line numbers for clean Play Console crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Android components declared in AndroidManifest.xml
-keep class com.example.ApexCoachApplication { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.WorkoutAlarmActivity { *; }
-keep class com.example.system.WorkoutAlarmService { *; }
-keep class com.example.system.ApexOperationReceiver { *; }
-keep class com.example.system.ApexOperationWorker { *; }
-keep class com.example.system.ApexCoachWidgetProvider { *; }

# Keep Room database, entities, and DAOs intact
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.local.** { *; }

# Keep domain models & enums used in persistence/backup/billing
-keep class com.example.domain.** { *; }

# Google Play Billing Library v7 & Google Play In-App Review
-keep class com.android.billingclient.api.** { *; }
-keep class com.google.android.play.core.review.** { *; }
-dontwarn com.android.billingclient.**
-dontwarn com.google.android.play.core.**

# OkHttp / Kotlin Coroutines standard safe rules
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
