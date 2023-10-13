package com.elkanah.horizonpaynewvone.etlutil

import android.content.Context
import android.content.SharedPreferences

class SharedPreferencesManager(context: Context) {
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences("MySharedPreferences", Context.MODE_PRIVATE)
    private val editor: SharedPreferences.Editor = sharedPreferences.edit()

    // Save a string value with a specified key
    fun saveString(key: String, value: String) {
        editor.putString(key, value)
        editor.apply()
    }

    // Get a string value using the key, or a default value if the key doesn't exist
    fun getString(key: String, defaultValue: String = ""): String {
        return sharedPreferences.getString(key, defaultValue) ?: defaultValue
    }

    // Remove a value associated with a key
    fun removeKey(key: String) {
        editor.remove(key)
        editor.apply()
    }
}