package health.medunited.nfcapp_android.activities.util;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class DigitsInput {
    private final List<EditText> digits;

    public DigitsInput(AppCompatActivity context, List<Integer> resourceIds) {
        digits = new ArrayList<>();
        resourceIds.forEach(id -> digits.add(
                ((TextInputLayout) context.findViewById(id)).getEditText()));

        for (int index = 0; index < digits.size() - 1; index++) {
            EditText digit = digits.get(index);
            EditText nextDigit = digits.get(index + 1);
            digit.addTextChangedListener(new IgnoringTextWatcher() {
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (s.length() == 1) {
                        nextDigit.requestFocus();
                    }
                }
            });
        }

        digits.get(digits.size() - 1).addTextChangedListener(new IgnoringTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() == 1) {
                    // Hide the keyboard
                    InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
                    imm.hideSoftInputFromWindow(digits.get(digits.size() - 1).getWindowToken(), 0);
                }
            }
        });
    }


    public void addTextChangedListener(TextWatcher textWatcher) {
        digits.forEach(digit -> digit.addTextChangedListener(textWatcher));
    }

    private EditText getFocusedEditText() {
        for (EditText editText : digits) {
            if (editText.hasFocus()) {
                return editText;
            }
        }
        return null;
    }

    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DEL) {
            EditText focusedEditText = getFocusedEditText();
            if (focusedEditText != null) {
                int previousDigitIndex = digits.indexOf(focusedEditText) - 1;
                if (previousDigitIndex >= 0) {
                    EditText previousDigitEditText = digits.get(previousDigitIndex);
                    previousDigitEditText.requestFocus();
                    previousDigitEditText.setText("");
                }
                return true;
            }
        }
        return false;
    }

    public boolean isComplete() {
        return digits.stream()
                .map(digit -> !digit.getText().toString().isBlank())
                .reduce(true, (a, b) -> a && b);
    }

    public String getText() {
        return digits.stream()
                .map(digit -> digit.getText().toString())
                .reduce("", String::concat);
    }
}
