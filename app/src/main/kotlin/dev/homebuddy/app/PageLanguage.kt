package dev.homebuddy.app

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/** Hears from the calendar's pages in which language they are shown, at load and at every change. */
object PageLanguage {
    private const val NAME = "homebuddyLanguage"

    /** Sends `<html lang>` once the page has set it, which its scripts do before this event. */
    private const val SCRIPT = """
        if (window === window.top) addEventListener('DOMContentLoaded', () => {
            const report = () => $NAME.postMessage(document.documentElement.lang)
            new MutationObserver(report).observe(document.documentElement, { attributeFilter: ['lang'] })
            report()
        })
    """

    /** The web engine gives both to pages of this origin only. An older engine leaves the app as it is. */
    @SuppressLint("RequiresFeature") // Checked below; lint does not follow the early returns.
    fun listen(view: WebView, origin: String, heard: (String) -> Unit) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
        WebViewCompat.addWebMessageListener(view, NAME, setOf(origin)) { _, message, _, isMainFrame, _ ->
            if (isMainFrame) heard(Language.of(message.data))
        }
        WebViewCompat.addDocumentStartJavaScript(view, SCRIPT, setOf(origin))
    }
}
