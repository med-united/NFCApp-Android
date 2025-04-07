package health.medunited.nfcapp_android.activities

import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import de.gematik.ti.cardreader.provider.nfc.control.NfcCardChecker
import de.gematik.ti.cardreader.provider.nfc.entities.NfcCardReader
import health.medunited.nfcapp_android.NFCApp
import health.medunited.nfcapp_android.R
import health.medunited.nfcapp_android.activities.util.defaultBackButtonBehaviour
import health.medunited.nfcapp_android.artemis.CallbackHandler
import health.medunited.nfcapp_android.artemis.CardTerminalMessage
import health.medunited.nfcapp_android.artemis.ClientManager
import health.medunited.nfcapp_android.egk.CardAbsentEventSubscriber
import health.medunited.nfcapp_android.egk.CardActivityListener
import health.medunited.nfcapp_android.egk.CardActivityListener.ErrorMessage
import health.medunited.nfcapp_android.egk.CardActivityListener.ProgressMessage
import health.medunited.nfcapp_android.egk.CardCommandHandler
import health.medunited.nfcapp_android.prescription.*
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.greenrobot.eventbus.EventBus
import java.util.function.Consumer
import javax.xml.bind.DatatypeConverter
import kotlin.math.max

class CardReadingActivity : AppCompatActivity(), CallbackHandler, CardActivityListener {

    private var messageCount: Int = 0
    private var nfcAdapter: NfcAdapter? = null
    private var cardCommandHandler: CardCommandHandler? = null
    private var cardAbsentEventSubscriber: CardAbsentEventSubscriber? = null
    private var deviceId: String = ""
    private var prescriptions: List<Prescription> = ArrayList()

    private fun sendCardMessage(deviceId: String, payload: ByteArray) {
        val cardTerminalMessage = CardTerminalMessage().apply {
            this.deviceId = deviceId
            message = payload
        }
        ClientManager.getInstance().publish(cardTerminalMessage)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_card)

        messageCount = 0

        initializeNfcAdapter()
        initializeCardReader()

        deviceId = (getApplication() as NFCApp).getAndroidId()
        val cardAccessNumber = (getApplication() as NFCApp).cardAccessNumber
        cardCommandHandler = CardCommandHandler(cardAccessNumber, deviceId, this)
        cardAbsentEventSubscriber = CardAbsentEventSubscriber(this, deviceId)

        defaultBackButtonBehaviour(this)

        subscribeToDeviceEvents()
        publishDeviceFUMessage()

        if ((application as NFCApp).isDemoMode()) {
            simulateCardEvents()
        }
    }

    private fun simulateCardEvents() {
        onMessageArrived(
            "Websocket", "eRezeptTokensFromAVS",
            MqttMessage(PrescriptionSamples.TOKENS_PAYLOAD)
        )
        onMessageArrived(
            "Websocket", "eRezeptBundlesFromAVS",
            MqttMessage(PrescriptionSamples.BUNDLES_PAYLOAD)
        )
    }

    override fun onResume() {
        super.onResume()
        initializeEventBus()
    }

    override fun onPause() {
        super.onPause()
        unregisterEventBus()
    }

    override fun onConnectionLost() {
        onError(ErrorMessage.ERROR_SERVER_CONNECTION)
        val cardRemoveMessage = DatatypeConverter.parseHexBinary("500000000E000000000485020000")
        this.sendCardMessage(deviceId, cardRemoveMessage)
    }

    override fun onMessageArrived(topic: String?, type: String, message: MqttMessage) {
        messageCount++
        setMessageCount(messageCount)

        val payload = message.payload

        when (type) {
            "eRezeptTokensFromAVS" -> {
                Log.v(this.localClassName, "Message:$type" + "Payload:" + String(payload))
                try {
                    prescriptions = PrescriptionTokensReader.readPrescriptionTokens(payload)
                } catch (e: PrescriptionReaderException) {
                    Log.e(this.localClassName, "Error reading prescription tokens", e)
                    onError(ErrorMessage.READ_PRESCRIPTIONS_FAILED)
                }
            }

            "eRezeptBundlesFromAVS" -> {
                Log.v(this.localClassName, "Message:$type" + "Payload:" + String(payload))
                try {
                    val medications = PrescriptionBundlesReader.readPrescriptionMedication(payload)

                    // merge token (tasks) with medication (bundles)
                    val tasks: MutableMap<String, Prescription> = HashMap()
                    prescriptions.forEach(
                        Consumer { prescription: Prescription ->
                            tasks[prescription.prescriptionId] = prescription
                        })
                    medications.forEach(
                        Consumer { prescription: Prescription ->
                            val task = tasks[prescription.prescriptionId]
                            if (task != null) {
                                prescription.accessCode = task.accessCode
                                prescription.expiryDate = task.expiryDate
                                prescription.acceptDate = task.acceptDate
                            }
                        })
                    prescriptions = medications
                    runOnUiThread { navigateToNextActivity() }
                } catch (e: PrescriptionReaderException) {
                    Log.e(this.localClassName, "Error reading prescription bundles", e)
                    onError(ErrorMessage.READ_PRESCRIPTIONS_FAILED)
                }
            }

            "receiveTasklistError" -> {
                Log.v(this.localClassName, "Message:$type" + "Payload:" + String(payload))
                // cases: "The certificate is not valid"
                // - using a production environment 'PU' eHC on reference environment 'RU'
                // cases: Infrastructure issues - Error on https://erp-ref.zentral.erp.splitdns.ti-dienste.de ...
                onError(ErrorMessage.RECEIVE_TASK_LIST_ERROR)
                ClientManager.getInstance().sendCardRemovedEvent(deviceId)
            }

            "genericErrorMessage" -> {
                Log.v(this.localClassName, "Message:$type" + "Payload:" + String(payload))
                // cases: 610|WARNING|Operation RegisterEGK not allowed in AnonymousState.
                // - If you
                // previously started a card session by sending a confirm SMS code request, wait for the session to time out and retry the operation by passing a different session id if you want to use the same phone number.
                onError(ErrorMessage.GENERIC_ERROR)
                ClientManager.getInstance().sendCardRemovedEvent(deviceId)
            }

            else -> {
                // sendAPDU
                Log.v(this.localClassName, "Message:$type")
                val iResponseApdu = CardCommandHandler.sendCommand(payload)
                this.sendCardMessage(deviceId, iResponseApdu.bytes)
            }
        }
    }

    override fun finishAndRemoveTask() {
        ClientManager.getInstance().sendCardRemovedEvent(deviceId)
        super.finishAndRemoveTask()
    }

    override fun onDeliveryComplete(token: IMqttDeliveryToken?) {
        // Handle delivery complete
    }

    private fun initializeNfcAdapter() {
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
    }

    private fun initializeCardReader() {
        val nfcCardReader = NfcCardReader(nfcAdapter, this)
        val nfcCardChecker = NfcCardChecker(nfcCardReader)
    }

    private fun initializeEventBus() {
        val eventBus = EventBus.getDefault()
        eventBus.register(cardCommandHandler)
        eventBus.register(cardAbsentEventSubscriber)
    }

    private fun unregisterEventBus() {
        val eventBus = EventBus.getDefault()
        eventBus.unregister(cardCommandHandler)
        eventBus.unregister(cardAbsentEventSubscriber)
    }

    private fun subscribeToDeviceEvents() {
        ClientManager.getInstance().subscribe(this)
        onProgress(ProgressMessage.SUBSCRIBED)
    }

    private fun publishDeviceFUMessage() {
        try {
            ClientManager.getInstance().sendFUMessage(deviceId)
            onProgress(ProgressMessage.DEVICE_REGISTERED)
        } catch (e: Exception) {
            Log.e(this.localClassName, "Error communicating with the server: ", e)
            onError(ErrorMessage.FAILED_TO_REGISTER_DEVICE)
        }
    }

    private fun setStatusText(text: String?) {
        val textView = findViewById<TextView>(R.id.statusText)
        textView.text = text
    }

    private fun setMessageCount(progress: Int) {
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        progressBar.visibility = View.VISIBLE
        progressBar.setProgress((progress * 100 / max(5.0, (progress + 2).toDouble())).toInt(), true)
    }

    private fun navigateToNextActivity() {
        val intent = Intent(this@CardReadingActivity, PrescriptionRedeemActivity::class.java)
        intent.putExtra("prescriptions", prescriptions.toTypedArray())
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            intent.setPackage(applicationContext.packageName)
        }
        ClientManager.getInstance().unsubscribe(this)
        startActivity(intent)
        finishAndRemoveTask()
    }

    override fun onError(message: ErrorMessage) {
        runOnUiThread {
            when (message) {
                ErrorMessage.WRONG_PIN -> setStatusText("Falsche Zugangsnummer. Bitte prüfen.")
                ErrorMessage.CARD_NOT_READABLE -> setStatusText("Karte nicht lesbar. Bitte andere Karte verwenden.")
                else -> setStatusText("Wiederholung notwendig.")
            }
            val textView = findViewById<TextView>(R.id.description)
            textView.visibility = View.GONE
            val buttonRepeat = checkNotNull(findViewById<Button>(R.id.button_repeat))
            buttonRepeat.visibility = View.VISIBLE
            buttonRepeat.setOnClickListener { v: View? -> finishAndRemoveTask() }
        }
    }

    override fun onProgress(message: ProgressMessage) {
        runOnUiThread {
            if (message == ProgressMessage.CARD_FOUND) {
                messageCount++
                setMessageCount(messageCount)
                setStatusText("Karte verbunden. E-Rezepte werden übertragen.")
                val textView = findViewById<TextView>(R.id.description)
                textView.text = "Bitte halten Sie Ihre Gesundheitskarte und Ihr Handy in Position."
            }
        }
    }
}