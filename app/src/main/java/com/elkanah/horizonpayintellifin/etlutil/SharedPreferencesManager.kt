package com.elkanah.horizonpayintellifin.etlutil

import android.content.Context
import android.content.SharedPreferences
import com.elkanah.horizonpayintellifin.models.WPConvars

class SharedPreferencesManager(context: Context) {
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences("MySharedPreferences", Context.MODE_PRIVATE)
    private val sharedPreferencesSocket: SharedPreferences = context.getSharedPreferences(WPConvars.socket_information, Context.MODE_PRIVATE)
    private val editor: SharedPreferences.Editor = sharedPreferences.edit()
    private val editorSocket: SharedPreferences.Editor = sharedPreferencesSocket.edit()

    // Save a string value with a specified key
    fun saveString(key: String, value: String) {
        editor.putString(key, value)
        editor.apply()
    }
    fun saveStringSocket(key: String, value: String) {
        editorSocket.putString(key, value)
        editorSocket.apply()
    }

    fun saveBoolean(key: String, value: Boolean) {
        editorSocket.putBoolean(key, value)
        editorSocket.apply()
    }

    // Get a string value using the key, or a default value if the key doesn't exist
    fun getString(key: String, defaultValue: String = ""): String {
        return sharedPreferences.getString(key, defaultValue) ?: defaultValue
    }

    fun getStringSocket(key: String, defaultValue: String = ""): String {
        return sharedPreferencesSocket.getString(key, defaultValue) ?: defaultValue
    }

    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean {
        return sharedPreferencesSocket.getBoolean(key, defaultValue) ?: defaultValue
    }

    // Remove a value associated with a key
    fun removeKey(key: String) {
        editor.remove(key)
        editor.apply()
    }
    fun removeKeySocket(key: String) {
        editorSocket.remove(key)
        editorSocket.apply()
    }

}