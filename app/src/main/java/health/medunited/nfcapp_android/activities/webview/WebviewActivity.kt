package health.medunited.nfcapp_android.activities.webview

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import health.medunited.nfcapp_android.NFCApp
import health.medunited.nfcapp_android.R
import health.medunited.nfcapp_android.activities.util.ActivityBehaviourUtils.defaultBackButtonBehaviour
import health.medunited.nfcapp_android.databinding.ActivityWebshopBinding

const val EXTRA_PRESCRIPTION_URLS: String = "health.medunited.nfcapp_android.EXTRA_PRESCRIPTION_URLS"

class WebviewActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        this.enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val binding: ActivityWebshopBinding = ActivityWebshopBinding.inflate(layoutInflater)
        setContentView(binding.getRoot())

        val useTestEnvironment = (applicationContext as NFCApp).isTestEnvironment
        val prescriptionUrls = intent.getStringArrayListExtra(EXTRA_PRESCRIPTION_URLS)
        setupWebView(prescriptionUrls ?: emptyList(), useTestEnvironment)

        defaultBackButtonBehaviour(this)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView(prescriptionUrls: List<String>, testEnvironment: Boolean) {
        val webview = findViewById<WebView>(R.id.webview)
        webview.webChromeClient = WebChromeClient()

        val webSettings = webview.settings
        webSettings.javaScriptEnabled = true
        webview.addJavascriptInterface(ToastWebAppInterface(this), "Android")

        val apotalWebViewClient = ApotalWebViewClient(testEnvironment)
        apotalWebViewClient.setPrescriptionUrls(prescriptionUrls)
        webview.webViewClient = apotalWebViewClient

        webview.loadUrl(apotalWebViewClient.emptyCartUrl)
    }
}