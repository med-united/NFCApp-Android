package health.medunited.nfcapp_android.activities.util

import android.app.Activity
import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import com.google.android.material.textfield.TextInputLayout
import java.util.function.Consumer

class DigitsInput
    (context: Activity, resourceIds: List<Int>) {

    private val digits: ArrayList<EditText> = ArrayList()

    init {
        resourceIds.forEach(Consumer { id: Int ->
            digits.add(
                (context.findViewById<View>(id) as TextInputLayout).editText!!
            )
        })
        for (index in 0..<digits.size - 1) {
            val digit = digits[index]
            val nextDigit = digits[index + 1]
            digit.addTextChangedListener(object : IgnoringTextWatcher() {
                override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
                    if (s.length == 1) {
                        nextDigit.requestFocus()
                    }
                }
            })
        }
        digits[digits.size - 1].addTextChangedListener(object : IgnoringTextWatcher() {
            override fun afterTextChanged(s: Editable) {
                if (s.length == 1) {
                    // Hide the keyboard
                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.hideSoftInputFromWindow(digits[digits.size - 1].windowToken, 0)
                }
            }
        })
    }

    fun addTextChangedListener(textWatcher: TextWatcher?) {
        digits.forEach(Consumer { digit: EditText -> digit.addTextChangedListener(textWatcher) })
    }

    private fun getFocusedEditText(): EditText? {
        for (editText in digits) {
            if (editText.hasFocus()) {
                return editText
            }
        }
        return null
    }

    fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_DEL) {
            val focusedEditText = getFocusedEditText()
            if (focusedEditText != null) {
                val previousDigitIndex = digits.indexOf(focusedEditText) - 1
                if (previousDigitIndex >= 0) {
                    val previousDigitEditText = digits[previousDigitIndex]
                    previousDigitEditText.requestFocus()
                    previousDigitEditText.setText("")
                }
                return true
            }
        }
        return false
    }

    fun isComplete(): Boolean {
        return digits.stream()
            .map { digit: EditText -> !digit.text.toString().isBlank() }
            .reduce(true) { a: Boolean, b: Boolean -> a && b }
    }

    fun getText(): String {
        return digits.stream()
            .map { digit: EditText -> digit.text.toString() }
            .reduce("") { obj: String, str: String -> obj + str }
    }
}