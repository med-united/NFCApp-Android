package health.medunited.nfcapp_android.activities.webview

import android.graphics.Bitmap
import android.util.Log
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView

import android.webkit.WebViewClient as AndroidWebkitWebViewClient

private const val APOTAL_PRODUCTION_HOST: String = "shop.apotal.de"
private const val APOTAL_TESTING_HOST: String = "apotal.platin.prokasshop.de"

class WebViewClient(useTestingEnvironment: Boolean) : AndroidWebkitWebViewClient() {
    private val testingEnvironment: Boolean = useTestingEnvironment
    private var injectJavaScript = true
    private var prescriptionUrls = emptyList<String>()

    private fun injectJs(view: WebView, javaScript: String?) {
        Log.v("JavaScript", javaScript!!)
        view.evaluateJavascript(
            "(function() { $javaScript return 'JavaScript executed successfully.';})();"
        ) { value: String? -> Log.d("JavaScript", value!!) }
    }

    private fun getAddToBasketJs(shopBaseUrl: String, prescriptionUrls: List<String>): String {
        val jsonEncoded = StringBuilder()
        jsonEncoded.append("[")
        var index = 0
        for (prescriptionUrl in prescriptionUrls) {
            if (index > 0) {
                jsonEncoded.append(",")
            }
            jsonEncoded.append("'").append(prescriptionUrl).append("'")
            index++
        }
        jsonEncoded.append("]")
        return RESSOURCES.addToBasketJsTemplate
            .replace("%{shopBaseUrl}", shopBaseUrl)
            .replace("%{prescriptionUrls}", jsonEncoded.toString())
            .replace("%{shopReloadUrl}", getQuickCheckoutStepUrl())
    }

    fun getBaseUrl(): String {
        return "https://" + (if (testingEnvironment) APOTAL_TESTING_HOST else APOTAL_PRODUCTION_HOST)
    }

    fun getEmptyCartUrl(): String {
        return getBaseUrl() + "/emptycart"
    }

    fun getShoppingCartUrl(): String {
        return getBaseUrl() + "/view/showcart"
    }

    fun getQuickCheckoutStepUrl(): String {
        return getBaseUrl() + "/quickAnonSetCustomer"
    }

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest): Boolean {
        val host = request.url.host
        return APOTAL_PRODUCTION_HOST != host && APOTAL_TESTING_HOST != host
    }

    override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest): WebResourceResponse? {
        Log.d("Apotal", "HEADERS:" + request.requestHeaders.keys.toTypedArray().contentToString())
        return super.shouldInterceptRequest(view, request)
    }

    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (url != null && injectJavaScript) {
            // inject only once
            val shopBaseUrl = getBaseUrl()
            injectJs(
                view, """
                 $RESSOURCES.customCssJS
                 ${getAddToBasketJs(shopBaseUrl, prescriptionUrls)}
                 """.trimIndent()
            )
            injectJavaScript = false
        } else if (url != null) {
            injectJs(view, RESSOURCES.customCssJS)
        }
    }

    fun setPrescriptionUrls(prescriptionUrls: List<String>) {
        this.prescriptionUrls = prescriptionUrls
    }
}