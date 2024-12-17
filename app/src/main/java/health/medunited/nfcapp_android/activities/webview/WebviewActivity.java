package health.medunited.nfcapp_android.activities.webview;

import static java.util.Collections.emptyList;

import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import health.medunited.nfcapp_android.NFCApp;
import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.databinding.ActivityWebshopBinding;

/**
 * An example full-screen activity that shows and hides the system UI (i.e.
 * status bar and navigation/system bar) with user interaction.
 */
public class WebviewActivity extends AppCompatActivity {
    public static final String EXTRA_PRESCRIPTION_URLS = "health.medunited.nfcapp_android.EXTRA_PRESCRIPTION_URLS";
    private ActivityWebshopBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityWebshopBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean useTestEnvironment = ((NFCApp) getApplicationContext()).isUseTestEnvironment();
        ArrayList<String> prescriptionUrls = getIntent().getStringArrayListExtra(EXTRA_PRESCRIPTION_URLS);
        setupWebView(prescriptionUrls != null ? prescriptionUrls : emptyList(), useTestEnvironment);
    }

    private void setupWebView(List<String> prescriptionUrls, boolean useTestEnvironment) {
        WebView webview = findViewById(R.id.webview);
        ApotalWebViewClient apotalWebViewClient = new ApotalWebViewClient(useTestEnvironment);
        apotalWebViewClient.setPrescriptionUrls(prescriptionUrls);
        webview.setWebViewClient(apotalWebViewClient);
        WebSettings webSettings = webview.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webview.setWebChromeClient(new WebChromeClient());
        webview.addJavascriptInterface(new ToastWebAppInterface(this), "Android");
        webview.loadUrl(apotalWebViewClient.getShoppingCartUrl());
    }
}