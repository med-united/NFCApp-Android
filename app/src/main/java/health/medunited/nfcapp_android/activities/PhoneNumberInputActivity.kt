package health.medunited.nfcapp_android.activities

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.view.View
import android.widget.Button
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

class PhoneNumberInputActivity : AppCompatActivity(), CallbackHandler {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_phone_number)

        val phoneNumberInput = checkNotNull((findViewById<View>(R.id.phone_number) as TextInputLayout).editText)
        val phoneNumber = (application as NFCApp).phoneNumber
        if (phoneNumber != null) {
            phoneNumberInput.setText(phoneNumber)
        }

        val continueButton = findViewById<Button>(R.id.continue_button)
        continueButton.isEnabled = phoneNumberInput.length() > 0
        phoneNumberInput.addTextChangedListener(object : IgnoringTextWatcher() {
            override fun afterTextChanged(s: Editable) {
                continueButton.isEnabled = s.length > 0
            }
        })
        continueButton.setOnClickListener { v: View? ->
            // Get the entered digits
            val phoneNumberString = phoneNumberInput.text.toString()

            // save valid phone number for future runs
            (application as NFCApp).phoneNumber = phoneNumberString
            continueButton.isEnabled = false

            if ((application as NFCApp).isDemoMode()) {
                this.nextActivity()
            } else {
                requestSmsCode(phoneNumberString)
            }

        }

        defaultBackButtonBehaviour(this)

        ClientManager.getInstance().subscribe(this)
    }

    // TODO move this to CardLink SDK
    private fun requestSmsCode(phone_number_string: String) {
        try {
            val clientManager = ClientManager.getInstance()
            val smsCodeRequestMessage = CardTerminalMessage().apply {
                isApdu = false
                message = JSONArray().apply {
                    put(JSONObject().apply {
                        put("type", "requestSMSCode")
                        put("payload", Base64.getEncoder().encodeToString(JSONObject().apply {
                            put("senderId", "cardlink")
                            put("textTemplate", "Bitte geben Sie in der Apotal App folgenden Code ein: {0}")
                            put("phoneNumber", phone_number_string)
                            put(
                                "textReassignmentTemplate",
                                "Ihre Gesundheitskarte {0} wurde der Telefonnummer {1} neu zugeordnet. Wenn Sie diese Telefonnummer kennen, ist alles in Ordnung. Wenn Ihre Karte gestohlen wurde, lassen Sie diese bitte von Ihrer Versicherung sperren."
                            )
                        }.toString().toByteArray()))
                    })
                    put(clientManager.cardSessionId)
                }.toString().toByteArray(StandardCharsets.UTF_8)
            }
            clientManager.publish(smsCodeRequestMessage)
        } catch (ex: JSONException) {
            throw RuntimeException(ex)
        }
    }

    override fun onMessageArrived(topic: String?, type: String, message: MqttMessage) {
        when (type) {
            "requestSMSCodeResponse" -> {
                // {"smsStatus":"The SMS validation code was succesfully sent to +49xxxxxxxxxx, messageId = 007bbeb9-b18c-55dd-98e1-dedd42afde2c"}
                (application as NFCApp).smsCode = null
                runOnUiThread { this.nextActivity() }
            }

            "genericErrorMessage" -> {
                val payload = String(message.payload)
                if (payload.contains("610|WARNING")) {
                    // 610|WARNING|Operation RequestSMSCode not allowed in VerifiedState. If you previously started a card session by sending a confirm SMS code request, wait for the session to time out and retry the operation by passing a different session id if you want to use the same phone number.
                    runOnUiThread { this.nextActivity() }
                } else {
                    runOnUiThread { this.onError() }
                }
            }
        }
    }

    private fun onError() {
        val phoneNumber = (findViewById<View>(R.id.phone_number) as TextInputLayout).editText
        phoneNumber?.error = "SMS fehlgeschlagen"
    }

    private fun nextActivity() {
        val intent = Intent(this, SmsCodeVerificationActivity::class.java)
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