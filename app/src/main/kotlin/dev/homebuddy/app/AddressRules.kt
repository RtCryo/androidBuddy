package dev.homebuddy.app

/** What happens with an address a page wants to open. */
enum class Target { APP, BROWSER, IGNORE }

/** The one place that decides which addresses the app shows and which pages may hear. */
class AddressRules(private val domain: String) {
    /** Products whose pages the app shows; finanzBuddy joins this list later. */
    private val products = listOf("calendar")

    /** Products that embed voice control. */
    private val microphoneProducts = listOf("calendar")

    private val shown = (products + "auth" + "voice").map { "$it.$domain" }.toSet()
    private val hearing = microphoneProducts.map { "$it.$domain" }.toSet()

    val start = "https://${products.first()}.$domain/"

    /** The origin whose pages say in which language the app's own screens are. */
    val languageOrigin = "https://calendar.$domain"

    fun decide(url: String): Target = when {
        host(url) in shown -> Target.APP
        url.startsWith("https://", ignoreCase = true) -> Target.BROWSER
        else -> Target.IGNORE
    }

    fun mayUseMicrophone(origin: String): Boolean = host(origin) in hearing

    /** The host of an `https` address on the standard port without user info, else null. */
    private fun host(url: String): String? {
        val authority = AUTHORITY.find(url)?.groupValues?.get(1)?.lowercase() ?: return null
        return if ('@' in authority) null else authority.removeSuffix(":443")
    }

    private companion object {
        val AUTHORITY = Regex("""^https://([^/?#\\]*)""", RegexOption.IGNORE_CASE)
    }
}
