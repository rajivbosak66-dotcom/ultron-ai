# OkHttp / org.json need their classes kept for reflection-based parsing
-keep class okhttp3.** { *; }
-keep class org.json.** { *; }
-dontwarn okhttp3.**
