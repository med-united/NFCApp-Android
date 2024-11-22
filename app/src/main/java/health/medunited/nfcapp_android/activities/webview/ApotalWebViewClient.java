package health.medunited.nfcapp_android.activities.webview;

import static java.util.Collections.emptyList;

import android.graphics.Bitmap;
import android.util.Base64;
import android.util.Log;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.Nullable;

import com.google.common.base.Charsets;
import com.google.common.io.CharStreams;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.List;

public class ApotalWebViewClient extends WebViewClient {

    public static final String APOTAL_PRODUCTION_HOST = "shop.apotal.de";
    public static final String APOTAL_TESTING_HOST = "apotal.platin.prokasshop.de";
    private static final String KRONSOFT_ENCRYPTOR_JS;
    private static final String ADD_TO_BASKET_JS_TEMPLATE;
    private static final String CUSTOM_CSS_JS;

    static {
        KRONSOFT_ENCRYPTOR_JS = loadClassPathRessourceAsString("health/medunited/nfcapp_android/activities/webview/kronsoft_encryptor.js");
        ADD_TO_BASKET_JS_TEMPLATE = loadClassPathRessourceAsString("health/medunited/nfcapp_android/activities/webview/addToBasket.js");
        String customCss = loadClassPathRessourceAsString("health/medunited/nfcapp_android/activities/webview/custom.css");
        String encoded = Base64.encodeToString(customCss.getBytes(), Base64.NO_WRAP);
        CUSTOM_CSS_JS = "var parent = document.getElementsByTagName('head').item(0);" +
                "var style = document.createElement('style');" +
                "style.type = 'text/css';" +
                // Tell the browser to BASE64-decode the string into your script !!!
                "style.innerHTML = window.atob('" + encoded + "');" +
                "parent.appendChild(style);";
    }

    private final boolean testingEnvironment = true;
    private boolean injectJavaScript = true;
    private List<String> prescriptionUrls = emptyList();

    private static String loadClassPathRessourceAsString(String path) {
        ClassLoader classLoader = ApotalWebViewClient.class.getClassLoader();
        InputStream inputStream = classLoader.getResourceAsStream(path);
        try {
            return CharStreams.toString(new InputStreamReader(inputStream, Charsets.UTF_8));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void injectJs(WebView view, String javaScript) {
        Log.v("JavaScript", javaScript);
        view.evaluateJavascript("(function() { " + javaScript + " return 'JavaScript executed successfully.';})();", value -> {
            Log.d("JavaScript", value);
        });
    }

    private static String getAddToBasketJs(String shopBaseUrl, List<String> prescriptionUrls) {
        var jsonEncoded = new StringBuffer();
        jsonEncoded.append("[");
        var index = 0;
        for (String prescriptionUrl : prescriptionUrls) {
            if (index > 0) {
                jsonEncoded.append(",");
            }
            jsonEncoded.append("'").append(prescriptionUrl).append("'");
            index++;
        }
        jsonEncoded.append("]");
        return ADD_TO_BASKET_JS_TEMPLATE
                .replace("%{shopBaseUrl}", shopBaseUrl)
                .replace("%{prescriptionUrls}", jsonEncoded.toString());
    }

    public String getBaseUrl() {
        return "https://" + (testingEnvironment ? APOTAL_TESTING_HOST : APOTAL_PRODUCTION_HOST);
    }

    public String getShoppingCartUrl() {
        return getBaseUrl() + "/view/showcart";
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        String host = request.getUrl().getHost();
        // This is your website, so don't override. Let your WebView load the
        // page.
        return !APOTAL_PRODUCTION_HOST.equals(host) && !APOTAL_TESTING_HOST.equals(host);
        // TODO Otherwise, the link isn't for a page on your site, so launch another
        // Activity that handles URLs.
        // Intent intent = new Intent(Intent.ACTION_VIEW, request.getUrl());
        // startActivity(intent);
    }

    @Nullable
    @Override
    public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
        Log.d("Apotal", "HEADERS:" + Arrays.toString(request.getRequestHeaders().keySet().toArray()));
        return super.shouldInterceptRequest(view, request);
    }

    @Override
    public void onPageStarted(WebView view, String url, Bitmap favicon) {
        super.onPageStarted(view, url, favicon);
        if (url != null && url.contains("/view/showcart") && injectJavaScript) {
            var shopBaseUrl = testingEnvironment ? "https://apotal.platin.prokasshop.de" : "https://apotal.de";
            injectJs(view, CUSTOM_CSS_JS + "\n" +
                    KRONSOFT_ENCRYPTOR_JS + "\n" +
                    getAddToBasketJs(shopBaseUrl, prescriptionUrls));
            injectJavaScript = false;
        } else if (url != null) {
            injectJs(view, CUSTOM_CSS_JS);
        }
    }

    @Override
    public void onPageFinished(WebView view, String url) {
        super.onPageFinished(view, url);
    }

    public void setPrescriptionUrls(List<String> prescriptionUrls) {
        this.prescriptionUrls = prescriptionUrls;
    }
}