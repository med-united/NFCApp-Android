package health.medunited.nfcapp_android.activities.webview

import android.util.Base64
import com.google.common.base.Charsets
import com.google.common.io.CharStreams
import java.io.IOException
import java.io.InputStreamReader

val RESSOURCES = WebViewRessources()

public class WebViewRessources {
    val addToBasketJsTemplate: String
    val customCssJS: String

    init {
        addToBasketJsTemplate =
            loadClassPathRessourceAsString("health/medunited/nfcapp_android/activities/webview/addToBasket.js")
        val customCss =
            loadClassPathRessourceAsString("health/medunited/nfcapp_android/activities/webview/custom.css")
        val encodedCSS = Base64.encodeToString(customCss.toByteArray(), Base64.NO_WRAP)
        customCssJS =
            loadClassPathRessourceAsString("health/medunited/nfcapp_android/activities/webview/customCss.js")
                .replace("%{encodedCSS}", encodedCSS)
    }

    private fun loadClassPathRessourceAsString(path: String): String {
        val classLoader = checkNotNull(WebViewClient::class.java.classLoader)
        val inputStream = classLoader.getResourceAsStream(path)
        try {
            return CharStreams.toString(InputStreamReader(inputStream, Charsets.UTF_8))
        } catch (e: IOException) {
            throw RuntimeException(e)
        }
    }
}