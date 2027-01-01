package dev.homebuddy.app

import android.content.Context
import android.content.res.Configuration
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL
import java.security.cert.CertificateException
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLPeerUnverifiedException
import kotlin.concurrent.thread

/** Says why homeBuddy cannot be shown, lets the address be changed, and waits for it to answer. */
class FailureScreen(private val root: View, private val address: AddressStore, private val retry: () -> Unit) {
    enum class Reason(val text: Int) {
        UNREACHABLE(R.string.unreachable),
        CERTIFICATE(R.string.certificate),
        OLD_ENGINE(R.string.old_engine),
    }

    var reason: Reason? = null
        private set
    var port = 0
    var start = ""
    private var resumed = false

    /** Resources in the calendar's language, whatever the device's is. */
    private var texts: Context = root.context

    private val screen: View = root.findViewById(R.id.failure)
    private val message: TextView = root.findViewById(R.id.failure_reason)
    private val used: TextView = root.findViewById(R.id.failure_address)
    private val actions: View = root.findViewById(R.id.failure_actions)
    private val form: View = root.findViewById(R.id.address_form)
    private val input: EditText = root.findViewById(R.id.address_input)
    private val inputError: View = root.findViewById(R.id.address_error)

    private val probe = Runnable { probe() }

    init {
        root.findViewById<View>(R.id.try_again).setOnClickListener { retry() }
        root.findViewById<View>(R.id.change_address).setOnClickListener { openAddress() }
        root.findViewById<View>(R.id.address_cancel).setOnClickListener { closeAddress() }
        root.findViewById<View>(R.id.address_save).setOnClickListener { save() }
    }

    /** Sets every text of this screen, also those that the layout names. */
    fun speak(language: String) {
        val configuration = Configuration(root.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(language))
        texts = root.context.createConfigurationContext(configuration)
        for ((view, text) in LABELS) root.findViewById<TextView>(view).text = texts.getString(text)
        reason?.let(::describe)
    }

    private fun describe(why: Reason) {
        message.text = texts.getString(why.text)
        used.text = texts.getString(R.string.address_in_use, address.current())
    }

    fun show(why: Reason) {
        reason = why
        describe(why)
        // Without the engine's features there is nothing to try or to change.
        if (why == Reason.OLD_ENGINE) {
            used.visibility = View.GONE
            actions.visibility = View.GONE
        }
        screen.visibility = View.VISIBLE
        schedule()
    }

    fun hide() {
        reason = null
        closeAddress()
        screen.visibility = View.GONE
        root.removeCallbacks(probe)
    }

    fun resume() {
        resumed = true
        schedule()
    }

    fun pause() {
        resumed = false
        root.removeCallbacks(probe)
    }

    private fun schedule() {
        root.removeCallbacks(probe)
        if (resumed && reason != null && reason != Reason.OLD_ENGINE) root.postDelayed(probe, EVERY)
    }

    /** Asks for the start page with the same proxy and trust as the pages. Null means that it answers. */
    fun check(result: (Reason?) -> Unit) {
        val through = Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", port))
        thread(isDaemon = true) {
            val why = try {
                val connection = URL(start).openConnection(through) as HttpsURLConnection
                connection.connectTimeout = TIMEOUT
                connection.readTimeout = TIMEOUT
                // A new connection each time, so that the certificate is checked again.
                connection.setRequestProperty("Connection", "close")
                try {
                    if (unavailable(connection.responseCode)) Reason.UNREACHABLE else null
                } finally {
                    connection.disconnect()
                }
            } catch (e: IOException) {
                if (untrusted(e)) Reason.CERTIFICATE else Reason.UNREACHABLE
            }
            root.post { result(why) }
        }
    }

    private fun untrusted(error: Throwable) =
        error is SSLPeerUnverifiedException || generateSequence(error) { it.cause }.any { it is CertificateException }

    private fun probe() = check { why ->
        if (resumed && reason != null) {
            if (why == null) retry() else show(why)
        }
    }

    private fun openAddress() {
        input.setText(address.current())
        inputError.visibility = View.GONE
        form.visibility = View.VISIBLE
        actions.visibility = View.GONE
        input.requestFocus()
    }

    /** Returns whether there was an address form to close. */
    fun closeAddress(): Boolean {
        if (form.visibility != View.VISIBLE) return false
        root.context.getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(input.windowToken, 0)
        form.visibility = View.GONE
        actions.visibility = View.VISIBLE
        return true
    }

    private fun save() {
        val entered = HomeAddress.parse(input.text.toString())
        if (entered == null) {
            inputError.visibility = View.VISIBLE
            return
        }
        address.enter(entered)
        closeAddress()
        used.text = texts.getString(R.string.address_in_use, entered)
        retry()
    }

    companion object {
        private const val EVERY = 10_000L
        private const val TIMEOUT = 5_000

        private val LABELS = mapOf(
            R.id.try_again to R.string.try_again,
            R.id.change_address to R.string.change_address,
            R.id.address_label to R.string.address_label,
            R.id.address_error to R.string.address_invalid,
            R.id.address_cancel to R.string.cancel,
            R.id.address_save to R.string.save,
        )

        /** Traefik answers 404 while a service is stopped, and 502 or 503 while it starts. */
        fun unavailable(status: Int) = status == 404 || status >= 500
    }
}
