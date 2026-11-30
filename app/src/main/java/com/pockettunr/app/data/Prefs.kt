package com.pockettunr.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

object Prefs {
    private lateinit var sp: SharedPreferences

    var name by mutableStateOf("")
    var jamendoId by mutableStateOf("")
    var quality by mutableStateOf("high") // "high" or "low"
    var country by mutableStateOf("US")

    val mp3Format get() = if (quality == "low") "mp31" else "mp32"

    fun init(c: Context) {
        sp = c.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        name = sp.getString("name", "") ?: ""
        jamendoId = sp.getString("jamendo", "") ?: ""
        quality = sp.getString("quality", "high") ?: "high"
        country = sp.getString("country", null) ?: Locale.getDefault().country.ifEmpty { "US" }
    }

    fun save() {
        sp.edit().putString("name", name).putString("jamendo", jamendoId.trim())
            .putString("quality", quality).putString("country", country.trim().uppercase().ifEmpty { "US" })
            .apply()
    }
}
