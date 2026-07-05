# Week 1: minification is off in release builds. Rules will grow as the app does.
# Keep Moshi generated adapters — Retrofit/Moshi rely on reflection into them.
-keep class **JsonAdapter { *; }
-keepclassmembers class kotlin.Metadata { *; }
