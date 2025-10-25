package com.dam2.parcial2.data.prefs

import android.content.Context

class SesionPrefs(context: Context) {
    private val sp = context.getSharedPreferences("sesion", Context.MODE_PRIVATE)

    fun saveCreds(email: String, pwd: String) {
        sp.edit().putString("email", email).putString("pwd", pwd).apply()
    }
    fun getEmail(): String? = sp.getString("email", null)
    fun getPwd(): String? = sp.getString("pwd", null)
    fun clear() { sp.edit().clear().apply() }
}
