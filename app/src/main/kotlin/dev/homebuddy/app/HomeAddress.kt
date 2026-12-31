package dev.homebuddy.app

/** The address of the homeBuddy computer in the home network. */
object HomeAddress {
    private val NUMBER = Regex("0|[1-9][0-9]{0,2}")

    /** The address when it is a private IPv4 address written as four numbers, else null. */
    fun parse(input: String): String? {
        val text = input.trim()
        val parts = text.split('.')
        if (parts.size != 4 || parts.any { !NUMBER.matches(it) || it.toInt() > 255 }) return null
        val (first, second) = parts.map { it.toInt() }
        val private = first == 10 || (first == 172 && second in 16..31) || (first == 192 && second == 168)
        return if (private) text else null
    }
}
