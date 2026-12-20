package com.example.falcontv.data.scraper

import com.google.ai.client.generativeai.GenerativeModel
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup

class SelfHealingService(private val apiKey: String) {

    private val gson = Gson()

    suspend fun healSelectors(
        htmlContent: String,
        brokenSelectors: Map<String, String>
    ): Map<String, String>? = withContext(Dispatchers.IO) {
        try {
            // Clean HTML to save tokens
            val doc = Jsoup.parse(htmlContent)
            doc.select("script, style, svg, noscript, link, meta").remove()
            val cleanHtml = doc.body().html()

            // Shorten HTML if it's too large
            val finalHtml = if (cleanHtml.length > 50000) {
                cleanHtml.substring(0, 50000)
            } else cleanHtml

            val prompt = """
                You are an expert web scraper and AI assistant. The following HTML is from a movie/series streaming site.
                The current CSS selectors to extract data have broken.
                
                Current broken selectors (JSON):
                ${gson.toJson(brokenSelectors)}
                
                Please analyze the HTML and provide the corrected CSS selectors.
                Return ONLY a valid JSON object with the exact same keys as provided. Do not use Markdown formatting, do not use ```json wrappers, just output raw JSON text.
                
                HTML:
                $finalHtml
            """.trimIndent()

            val generativeModel = GenerativeModel(
                modelName = "gemini-2.5-flash",
                apiKey = apiKey
            )

            val response = generativeModel.generateContent(prompt)
            val jsonText = response.text?.replace("```json", "", ignoreCase = true)?.replace("```", "")?.trim()

            if (jsonText != null) {
                val type = object : com.google.gson.reflect.TypeToken<Map<String, String>>() {}.type
                return@withContext gson.fromJson<Map<String, String>>(jsonText, type)
            }
            null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}