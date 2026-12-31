package dev.homebuddy.app

import android.content.Context

/** The address given at build time, until one is entered on the device. */
class AddressStore(context: Context) {
    private val preferences = context.getSharedPreferences("connection", Context.MODE_PRIVATE)

    fun current(): String = preferences.getString(KEY, null) ?: BuildConfig.ADDRESS

    fun enter(address: String) = preferences.edit().putString(KEY, address).apply()

    private companion object {
        const val KEY = "address"
    }
}
