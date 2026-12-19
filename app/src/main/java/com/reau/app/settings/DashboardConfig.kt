package com.reau.app.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Companion dashboard cards that the rider can toggle and reorder on the Home / Bike screens. */
enum class DashboardCardId {
    AA_PREVIEW,
    CONNECTION_HEALTH,
    ACTIVE_TRIP,
    FUEL_RANGE,
}

data class DashboardCardItem(
    val id: DashboardCardId,
    val enabled: Boolean = true,
)

/** Stores the rider's customized dashboard card visibility, order, and instant-nav preferences locally. */
class DashboardConfigStore(private val prefs: SharedPreferences) {
    private val _cards = MutableStateFlow(load())
    val cards: StateFlow<List<DashboardCardItem>> = _cards.asStateFlow()

    private val _autoStartNav = MutableStateFlow(prefs.getBoolean(KEY_AUTO_START_NAV, false))
    val autoStartNav: StateFlow<Boolean> = _autoStartNav.asStateFlow()

    private val _allowBatterySaver = MutableStateFlow(prefs.getBoolean(KEY_ALLOW_BATTERY_SAVER, false))
    val allowBatterySaver: StateFlow<Boolean> = _allowBatterySaver.asStateFlow()

    private val _appDarkMode = MutableStateFlow(prefs.getBoolean(KEY_APP_DARK_MODE, true))
    val appDarkMode: StateFlow<Boolean> = _appDarkMode.asStateFlow()

    fun setAutoStartNav(enabled: Boolean) {
        _autoStartNav.value = enabled
        prefs.edit { putBoolean(KEY_AUTO_START_NAV, enabled) }
    }

    fun setAllowBatterySaver(allowed: Boolean) {
        _allowBatterySaver.value = allowed
        prefs.edit { putBoolean(KEY_ALLOW_BATTERY_SAVER, allowed) }
    }

    fun setAppDarkMode(dark: Boolean) {
        _appDarkMode.value = dark
        prefs.edit { putBoolean(KEY_APP_DARK_MODE, dark) }
    }

    private fun load(): List<DashboardCardItem> {
        val raw = prefs.getString(KEY_CARDS, null)
        if (raw.isNullOrBlank()) return DEFAULT_CARDS
        val parsed = raw.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            val id = DashboardCardId.entries.firstOrNull { it.name == parts.getOrNull(0) } ?: return@mapNotNull null
            val enabled = parts.getOrNull(1)?.toBooleanStrictOrNull() ?: true
            DashboardCardItem(id, enabled)
        }
        val missing = DashboardCardId.entries
            .filter { id -> parsed.none { it.id == id } }
            .map { DashboardCardItem(it, enabled = true) }
        return (parsed + missing).distinctBy { it.id }
    }

    fun toggle(id: DashboardCardId) {
        val updated = _cards.value.map {
            if (it.id == id) it.copy(enabled = !it.enabled) else it
        }
        save(updated)
    }

    fun moveUp(id: DashboardCardId) {
        val list = _cards.value.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx > 0) {
            val item = list.removeAt(idx)
            list.add(idx - 1, item)
            save(list)
        }
    }

    fun moveDown(id: DashboardCardId) {
        val list = _cards.value.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx >= 0 && idx < list.lastIndex) {
            val item = list.removeAt(idx)
            list.add(idx + 1, item)
            save(list)
        }
    }

    fun reset() {
        save(DEFAULT_CARDS)
    }

    private fun save(list: List<DashboardCardItem>) {
        _cards.value = list
        val encoded = list.joinToString(",") { "${it.id.name}:${it.enabled}" }
        prefs.edit { putString(KEY_CARDS, encoded) }
    }

    companion object {
        private const val PREFS_NAME = "reau_dashboard"
        private const val KEY_CARDS = "cards_v1"
        private const val KEY_AUTO_START_NAV = "auto_start_nav_v1"
        private const val KEY_ALLOW_BATTERY_SAVER = "allow_battery_saver_v1"
        private const val KEY_APP_DARK_MODE = "app_dark_mode_v1"
        val DEFAULT_CARDS = DashboardCardId.entries.map { DashboardCardItem(it, enabled = true) }

        @Volatile private var instance: DashboardConfigStore? = null

        fun open(context: Context): DashboardConfigStore = instance ?: synchronized(this) {
            instance ?: DashboardConfigStore(
                context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
            ).also { instance = it }
        }
    }
}
