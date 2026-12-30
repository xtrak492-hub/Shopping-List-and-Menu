package com.example.data

import android.content.Context

enum class ShoppingViewMode(val key: String) {
    LIST("list"),
    TILE("tile"),
    GRID("grid");

    companion object {
        fun fromKey(key: String?): ShoppingViewMode =
            entries.firstOrNull { it.key == key } ?: GRID
    }
}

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

    fun getShoppingViewMode(): ShoppingViewMode =
        ShoppingViewMode.fromKey(prefs.getString(KEY_VIEW_MODE, ShoppingViewMode.GRID.key))

    fun setShoppingViewMode(mode: ShoppingViewMode) {
        prefs.edit()
            .putString(KEY_VIEW_MODE, mode.key)
            .apply()
    }

    fun isVoiceReplyEnabled(): Boolean = prefs.getBoolean(KEY_VOICE_REPLY, false)

    fun setVoiceReplyEnabled(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_VOICE_REPLY, enabled)
            .apply()
    }

    companion object {
        private const val KEY_HAS_CHOSEN_MODE = "has_chosen_mode"
        private const val KEY_IS_ONLINE_MODE = "is_online_mode"
        private const val KEY_VIEW_MODE = "shopping_view_mode"
        private const val KEY_VOICE_REPLY = "voice_reply_enabled"
    }
}
