package health.medunited.nfcapp_android.activities

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputLayout
import health.medunited.nfcapp_android.NFCApp
import health.medunited.nfcapp_android.R
import health.medunited.nfcapp_android.activities.util.IgnoringTextWatcher
import health.medunited.nfcapp_android.activities.util.defaultBackButtonBehaviour
import health.medunited.nfcapp_android.artemis.CallbackHandler
import health.medunited.nfcapp_android.artemis.CardTerminalMessage
import health.medunited.nfcapp_android.artemis.ClientManager
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.*

private const val DEMO_SMS_CODE: String = "231275"

class SmsCodeVerificationActivity : AppCompatActivity(), CallbackHandler {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sms_code)

        val confirmButton = findViewById<android.widget.Button>(R.id.button_confirm)
        confirmButton?.isEnabled = false

        val smsCodeInput = findViewById<TextInputLayout>(R.id.sms_code)?.editText
        val smsCode = (application as NFCApp).smsCode
        if (smsCode != null) {
            smsCodeInput?.setText(smsCode)
            confirmButton?.isEnabled = true
        }
        smsCodeInput?.addTextChangedListener(object : IgnoringTextWatcher() {
            override fun afterTextChanged(s: Editable) {
                // Enable button only when input length is 6
                confirmButton.isEnabled = s.length == 6
                smsCodeInput.setError(null)
            }
        })

        confirmButton.setOnClickListener {
            val smsCode = smsCodeInput?.text.toString()

            (application as NFCApp).smsCode = smsCode
            confirmButton.isEnabled = false

            if ((application as NFCApp).isDemoMode()) {
                if (smsCode.equals(DEMO_SMS_CODE)) {
                    this.nextActivity()
                } else {
                    this.onError()
                }
            } else {
                verifySmsCode(smsCode)
            }
        }

        defaultBackButtonBehaviour(this)

        ClientManager.getInstance().subscribe(this)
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


    override fun onMessageArrived(topic: String?, type: String, message: MqttMessage) {
        when (type) {
            "confirmSMSCodeResponse" ->
                // {"result":"SUCCESS"}
                runOnUiThread { this.nextActivity() }

            "genericErrorMessage" -> {
                val payload = String(message.payload)
                if (payload.contains("613|WARNING")) {
                    // {"error":"613|WARNING|Confirmation code doesn't match for +491734839077, cardSessionId 54a0d4f7-7ee4-4c95-ac72-a52d02467170. Expected 814172, got 817143","stacktrace":null}
                    runOnUiThread { this.onError() }
                } else if (payload.contains("610|WARNING")) {
                    // {"error":"610|WARNING|Operation ConfirmSMSCode not allowed in VerifiedState. If you previously started a card session by sending a confirm SMS code request, wait for the session to time out and retry the operation by passing a different session id if you want to use the same phone number.","stacktrace":null}
                    runOnUiThread { this.nextActivity() }
                }
            }
        }
    }

    private fun onError() {
        val smsCode = (findViewById<View>(R.id.sms_code) as TextInputLayout).editText
        smsCode?.error = "Falscher Code"
    }

    private fun nextActivity() {
        val intent = Intent(this, CanInputActivity::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            intent.setPackage(applicationContext.packageName)
        }
        ClientManager.getInstance().unsubscribe(this)
        startActivity(intent)
        finishAndRemoveTask()
    }

    override fun onConnectionLost() {
        // do nothing
    }

    override fun onDeliveryComplete(token: IMqttDeliveryToken?) {
        // do nothing
    }
}