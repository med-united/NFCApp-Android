package health.medunited.nfcapp_android.activities

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.Editable
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputLayout
import health.medunited.nfcapp_android.R
import health.medunited.nfcapp_android.activities.util.IgnoringTextWatcher
import health.medunited.nfcapp_android.artemis.CardTerminalMessage
import health.medunited.nfcapp_android.artemis.ClientManager
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

import java.nio.charset.StandardCharsets
import java.util.Base64

import health.medunited.nfcapp_android.activities.util.ActivityBehaviourUtils.defaultBackButtonBehaviour

class SmsCodeVerificationActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_input_sms_code)

        // Disable confirm button initially
        val button_confirm = findViewById<android.widget.Button>(R.id.button_confirm)
        button_confirm?.isEnabled = false

        val smsCodeInput = findViewById<TextInputLayout>(R.id.sms_code)?.editText
        smsCodeInput?.addTextChangedListener(object : IgnoringTextWatcher() {
            override fun afterTextChanged(s: Editable?) {
                // Enable button only when input length is 6
                button_confirm.isEnabled = s?.length == 6
            }
        })

        button_confirm.setOnClickListener {
            val smsCode = smsCodeInput?.text.toString()
            // TODO How is this going to be validated? It is obviously not blocking the flow.
            verifySmsCode(smsCode)

            // Start the CanInsertionActivity
            val intent = Intent(this@SmsCodeVerificationActivity, CanInputActivity::class.java).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setPackage(applicationContext.packageName)
                }
            }
            startActivity(intent)
            finishAndRemoveTask()
        }

        defaultBackButtonBehaviour(this)
    }

    // TODO move this to CardLink SDK
    private fun verifySmsCode(smsCode: String) {
        try {
            val clientManager = ClientManager.getInstance()
            val smsCodeRequestMessage = CardTerminalMessage().apply {
                isApdu = false
            }
            val jsonObject = JSONObject().apply {
                put("type", "confirmSMSCode")
                put("payload", Base64.getEncoder().encodeToString("{\"smsCode\":\"$smsCode\"}".toByteArray()))
            }
            val jsonArray = JSONArray().apply {
                put(jsonObject)
                put(clientManager.cardSessionId)
            }
            smsCodeRequestMessage.message = jsonArray.toString().toByteArray(StandardCharsets.UTF_8)
            clientManager.publish(smsCodeRequestMessage)
        } catch (ex: JSONException) {
            throw RuntimeException(ex)
        }
    }
}