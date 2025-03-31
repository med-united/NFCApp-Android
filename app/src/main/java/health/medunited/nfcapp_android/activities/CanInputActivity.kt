package health.medunited.nfcapp_android.activities

import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.view.KeyEvent
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import health.medunited.nfcapp_android.NFCApp
import health.medunited.nfcapp_android.R
import health.medunited.nfcapp_android.activities.util.ActivityBehaviourUtils.defaultBackButtonBehaviour
import health.medunited.nfcapp_android.activities.util.DigitsInput
import health.medunited.nfcapp_android.activities.util.IgnoringTextWatcher

class CanInputActivity : AppCompatActivity() {
    private lateinit var continueButton: Button
    private lateinit var digitsInput: DigitsInput

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_can_insert)

        digitsInput = DigitsInput(
            this,
            listOf(R.id.digit1, R.id.digit2, R.id.digit3, R.id.digit4, R.id.digit5, R.id.digit6)
        )
        continueButton = findViewById(R.id.continue_button)
        digitsInput.addTextChangedListener(object : IgnoringTextWatcher() {
            override fun afterTextChanged(s: Editable?) {
                continueButton.isEnabled = digitsInput.isComplete()
            }
        })
        continueButton.isEnabled = false
        continueButton.setOnClickListener {
            val cardAccessNumber = digitsInput.text
            (application as NFCApp).cardAccessNumber = cardAccessNumber
            val intent = Intent(this@CanInputActivity, CardReadingActivity::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                intent.`package` = applicationContext.packageName
            }
            startActivity(intent)
        }

        defaultBackButtonBehaviour(this)
    }

    override fun onResume() {
        super.onResume()
        val nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        nfcAdapter.disableReaderMode(this)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        return if (digitsInput.onKeyDown(keyCode, event)) true else super.onKeyDown(keyCode, event)
    }
}