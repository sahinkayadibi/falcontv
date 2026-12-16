# Keep Gson serialized models (UserAccount, AppSettings, WatchProgress, SyncSnapshot, TMDb, etc.)
-keep class com.example.falcontv.data.model.** { *; }
-keep class com.example.falcontv.data.sync.** { *; }
-keep class com.example.falcontv.data.tmdb.** { *; }
-keep class com.example.falcontv.data.update.** { *; }

# Keep WorkManager workers invoked via reflection
-keep class com.example.falcontv.data.update.UpdateCheckWorker { *; }

# Keep WebView @JavascriptInterface callbacks
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Avoid R8 package-private IllegalAccessError across kotlin.text.* stdlib facade superclasses
-keep class kotlin.text.** { *; }
