package io.github.aprilfi.tickdone.data.sync

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ThemePrefs(val accentIndex: Int = 0, val darkMode: Int = 0)

class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(
        ThemePrefs(
            accentIndex = prefs.getInt(KEY_ACCENT, 0),
            darkMode = prefs.getInt(KEY_DARK, 0)
        )
    )
    val theme: StateFlow<ThemePrefs> = _theme.asStateFlow()

    fun setAccent(index: Int) {
        prefs.edit().putInt(KEY_ACCENT, index).apply()
        _theme.update { it.copy(accentIndex = index) }
    }

    fun setDarkMode(mode: Int) {
        prefs.edit().putInt(KEY_DARK, mode).apply()
        _theme.update { it.copy(darkMode = mode) }
    }

    var webdavUrl: String
        get() = prefs.getString(KEY_WD_URL, "") ?: ""
        set(value) { prefs.edit().putString(KEY_WD_URL, value).apply() }

    var webdavUser: String
        get() = prefs.getString(KEY_WD_USER, "") ?: ""
        set(value) { prefs.edit().putString(KEY_WD_USER, value).apply() }

    fun saveWebdavPassword(context: Context, password: String) {
        if (password.isEmpty()) {
            prefs.edit().remove(KEY_WD_PASS).apply()
        } else {
            CryptoStore.encrypt(context, password)?.let {
                prefs.edit().putString(KEY_WD_PASS, it).apply()
            }
        }
    }

    fun webdavPassword(context: Context): String? =
        prefs.getString(KEY_WD_PASS, null)?.let { CryptoStore.decrypt(context, it) }

    fun isWebdavConfigured(context: Context): Boolean =
        webdavUrl.isNotBlank() && webdavUser.isNotBlank() && webdavPassword(context) != null

    var lastSyncAt: Long
        get() = prefs.getLong(KEY_LAST_SYNC, 0L)
        set(value) { prefs.edit().putLong(KEY_LAST_SYNC, value).apply() }

    var syncIntervalMinutes: Int
        get() = prefs.getInt(KEY_INTERVAL, 0)
        set(value) { prefs.edit().putInt(KEY_INTERVAL, value).apply() }

    companion object {
        private const val KEY_ACCENT = "accent_index"
        private const val KEY_DARK = "dark_mode"
        private const val KEY_WD_URL = "webdav_url"
        private const val KEY_WD_USER = "webdav_user"
        private const val KEY_WD_PASS = "webdav_pass"
        private const val KEY_LAST_SYNC = "last_sync_at"
        private const val KEY_INTERVAL = "sync_interval"
    }
}
