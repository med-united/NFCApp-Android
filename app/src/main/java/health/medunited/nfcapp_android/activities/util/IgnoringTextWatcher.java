package health.medunited.nfcapp_android.activities.util;

import android.text.Editable;
import android.text.TextWatcher;

public class IgnoringTextWatcher implements TextWatcher {

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        // do nothing by default
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
        // do nothing by default
    }

    @Override
    public void afterTextChanged(Editable s) {
        // do nothing by default
    }
}