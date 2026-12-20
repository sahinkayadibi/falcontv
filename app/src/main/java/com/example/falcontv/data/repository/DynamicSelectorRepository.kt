package com.example.falcontv.data.repository

import android.content.Context
import android.content.SharedPreferences

class DynamicSelectorRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("dynamic_selectors", Context.MODE_PRIVATE)

    fun saveSelector(providerName: String, selectorKey: String, selectorValue: String) {
        prefs.edit().putString("${providerName}_$selectorKey", selectorValue).apply()
    }

    fun getSelector(providerName: String, selectorKey: String, fallback: String): String {
        return prefs.getString("${providerName}_$selectorKey", fallback) ?: fallback
    }

    fun saveMultiple(providerName: String, selectors: Map<String, String>) {
        val editor = prefs.edit()
        for ((k, v) in selectors) {
            editor.putString("${providerName}_$k", v)
        }
        editor.apply()
    }
}