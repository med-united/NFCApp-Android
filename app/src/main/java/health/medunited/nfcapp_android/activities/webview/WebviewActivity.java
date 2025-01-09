package health.medunited.nfcapp_android.activities.webview;

import static java.util.Collections.emptyList;
import static health.medunited.nfcapp_android.activities.util.ActivityBehaviourUtils.defaultBackButtonBehaviour;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.Window;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;

import androidx.activity.EdgeToEdge;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        supportRequestWindowFeature(Window.FEATURE_NO_TITLE);
        ActivityWebshopBinding binding = ActivityWebshopBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean useTestEnvironment = ((NFCApp) getApplicationContext()).isTestEnvironment();
        boolean useQuickCheckout = ((NFCApp) getApplicationContext()).isQuickCheckout();
        ArrayList<String> prescriptionUrls = getIntent().getStringArrayListExtra(EXTRA_PRESCRIPTION_URLS);
        setupWebView(prescriptionUrls != null ? prescriptionUrls : emptyList(), useTestEnvironment, useQuickCheckout);

        defaultBackButtonBehaviour(this);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView(List<String> prescriptionUrls, boolean testEnvironment, boolean quickCheckout) {
        WebView webview = findViewById(R.id.webview);
        webview.setWebChromeClient(new WebChromeClient());

        WebSettings webSettings = webview.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webview.addJavascriptInterface(new ToastWebAppInterface(this), "Android");

        ApotalWebViewClient apotalWebViewClient = new ApotalWebViewClient(testEnvironment, quickCheckout);
        apotalWebViewClient.setPrescriptionUrls(prescriptionUrls);
        webview.setWebViewClient(apotalWebViewClient);

        webview.loadUrl(apotalWebViewClient.getEmptyCartUrl());
    }
}