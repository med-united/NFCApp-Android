package health.medunited.nfcapp_android.activities.util

import android.text.Editable
import android.text.TextWatcher

open class IgnoringTextWatcher : TextWatcher {
    override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {
        // do nothing by default
    }

    override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
        // do nothing by default
    }

    override fun afterTextChanged(s: Editable) {
        // do nothing by default
    }
}