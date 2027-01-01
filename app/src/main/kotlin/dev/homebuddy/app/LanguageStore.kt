package dev.homebuddy.app

import android.content.Context

/** The language the calendar was last shown in, so that it is known while homeBuddy is away. */
class LanguageStore(context: Context) {
    private val preferences = context.getSharedPreferences("language", Context.MODE_PRIVATE)

    fun current(): String = Language.of(preferences.getString(KEY, null))

    fun choose(language: String) = preferences.edit().putString(KEY, language).apply()

    private companion object {
        const val KEY = "language"
    }
}
