package com.example.falcontv.plugin

import android.content.Context
import dalvik.system.DexClassLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

class Cs3PluginLoader(private val context: Context) {
    private val client = OkHttpClient()

    suspend fun downloadAndLoadPlugin(url: String, pluginName: String): Result<Class<*>> = withContext(Dispatchers.IO) {
        try {
            val pluginDir = File(context.filesDir, "plugins").apply { mkdirs() }
            val cs3File = File(pluginDir, "$pluginName.cs3")

            // 1. .cs3 dosyasını indir
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()

            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("Eklenti indirilemedi: ${response.code}"))
            }

            response.body?.byteStream()?.use { input ->
                FileOutputStream(cs3File).use { output ->
                    input.copyTo(output)
                }
            }

            // 2. zip (cs3) dosyasının içinden dex veya classları yükle
            // Not: .cs3 dosyaları aslında bir zip dosyasıdır ve içinde classes.dex barındırır.
            val optimizedDir = File(context.cacheDir, "plugin_dex").apply { mkdirs() }

            val classLoader = DexClassLoader(
                cs3File.absolutePath,
                optimizedDir.absolutePath,
                null,
                context.classLoader
            )

            // 3. Eklenti içindeki Ana Sınıfı (Provider/Plugin) bul.
            // Normalde bu bilgi plugin.json dosyasında yazar. Zip'i açıp okumamız gerekir.
            val zip = ZipFile(cs3File)
            val jsonEntry = zip.getEntry("plugin.json")
            if (jsonEntry == null) {
                return@withContext Result.failure(Exception("Geçersiz Eklenti: plugin.json bulunamadı!"))
            }

            val pluginJson = zip.getInputStream(jsonEntry).bufferedReader().readText()

            // Json içinden sınıf adını çıkarmak için basit bir String parse (Regex veya JSONObject kullanılabilir)
            val classMatch = "\"class\"\\s*:\\s*\"([^\"]+)\"".toRegex().find(pluginJson)
            val className = classMatch?.groupValues?.get(1) ?: return@withContext Result.failure(Exception("Ana sınıf bulunamadı."))

            // 4. Sınıfı JVM belleğine (RAM) yükle
            val pluginClass = classLoader.loadClass(className)

            Result.success(pluginClass)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }
}
