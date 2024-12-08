package health.medunited.nfcapp_android.activities.webview;

import android.content.Context;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

public class ToastWebAppInterface {
    Context mContext;

    /**
     * Instantiate the interface and set the context.
     */
    ToastWebAppInterface(Context c) {
        mContext = c;
    }

    /**
     * Show a toast from the web page.
     */
    @JavascriptInterface
    public void showToast(String toast) {
        // Toast.makeText(mContext, toast, Toast.LENGTH_SHORT).show();
        Log.d("JavaScript", toast);
    }
}