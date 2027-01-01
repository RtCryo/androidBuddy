package dev.homebuddy.app

/** The languages of the app's own screens. The calendar's pages say which one. */
object Language {
    const val DEFAULT = "en"

    /** The language of a page's `<html lang>`, English for any other value. */
    fun of(value: String?): String = if (value == "de") "de" else DEFAULT
}
