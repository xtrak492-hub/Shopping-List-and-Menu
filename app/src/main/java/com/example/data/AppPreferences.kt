package com.example.data

import android.content.Context

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("shopping_menu_prefs", Context.MODE_PRIVATE)

    fun hasChosenMode(): Boolean = prefs.getBoolean(KEY_HAS_CHOSEN_MODE, false)

    fun isOnlineMode(): Boolean = prefs.getBoolean(KEY_IS_ONLINE_MODE, false)

    fun setMode(online: Boolean) {
        prefs.edit()
            .putBoolean(KEY_HAS_CHOSEN_MODE, true)
            .putBoolean(KEY_IS_ONLINE_MODE, online)
            .apply()
    }

    companion object {
        private const val KEY_HAS_CHOSEN_MODE = "has_chosen_mode"
        private const val KEY_IS_ONLINE_MODE = "is_online_mode"
    }
}
