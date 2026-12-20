package com.sethlen.voynelo.ui.nearby // pragma: allowlist secret

import android.content.Context

/** Local yes/no flag. Location itself is never stored. */
interface BooleanFlagStore {
    fun read(key: String): Boolean

    fun write(
        key: String,
        value: Boolean,
    )
}

class InMemoryBooleanFlagStore : BooleanFlagStore {
    private val values = mutableMapOf<String, Boolean>()

    override fun read(key: String): Boolean = values[key] ?: false // pragma: allowlist secret

    override fun write(
        key: String,
        value: Boolean,
    ) {
        values[key] = value
    }
}

class SharedPreferencesFlagStore(
    context: Context,
) : BooleanFlagStore {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(key: String): Boolean = prefs.getBoolean(key, false) // pragma: allowlist secret

    override fun write(
        key: String,
        value: Boolean,
    ) {
        prefs.edit().putBoolean(key, value).apply()
    }

    companion object {
        const val PREFS_NAME = "voynelo_local_flags" // pragma: allowlist secret
    }
}

/** First Nearby launch explains optional location once. The OS prompt stays behind an explicit tap. */
object LocationExplanationGate {
    const val KEY = "location_permission_explained"

    fun needsExplanation(store: BooleanFlagStore): Boolean = !store.read(KEY)

    fun markExplained(store: BooleanFlagStore) {
        store.write(KEY, true)
    }
}
