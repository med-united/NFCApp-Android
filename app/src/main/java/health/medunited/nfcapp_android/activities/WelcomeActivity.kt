package health.medunited.nfcapp_android.activities

import android.app.AlertDialog
import android.content.*
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import com.google.android.material.button.MaterialButton
import health.medunited.nfcapp_android.BuildConfig
import health.medunited.nfcapp_android.NFCApp
import health.medunited.nfcapp_android.R
import health.medunited.nfcapp_android.artemis.ClientManager
import health.medunited.nfcapp_android.artemis.ClientManager.ClientProtocol
import health.medunited.nfcapp_android.service.AbstractService
import health.medunited.nfcapp_android.service.ConnectionService
import java.net.URISyntaxException
import java.util.*

class WelcomeActivity : AppCompatActivity() {

    private val connectionStatusReceiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (AbstractService.CONNECTION_STATUS_ACTION == intent?.action && BuildConfig.BUILD_TYPE == "debug") {
                val isConnected = intent.getBooleanExtra(AbstractService.CONNECTION_STATUS_EXTRA, false)
                if (isConnected) {
                    Toast.makeText(this@WelcomeActivity, "Verbindung erfolgreich", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@WelcomeActivity, "Verbindung fehlgeschlagen", Toast.LENGTH_SHORT).show()
                    showDialogToInsertBrokerUrl()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)

        // TODO layout.setMovementMethod(new ScrollingMovementMethod());
        if (BuildConfig.BUILD_TYPE === "debug") {
            showDialogToInsertBrokerUrl()
        } else {
            val deviceId = (application as NFCApp).getAndroidId()
            ClientManager.init(
                ClientProtocol.WEBSOCKET,
                "wss://cardlink-production.service-health.de:8444/websocket/3-09.2.158700.16.024",
                deviceId
            )
            val intent = Intent(this, ConnectionService::class.java)
            intent.setPackage(applicationContext.packageName)
            startService(intent)
        }
        setupNextActivityButton()
    }

    private fun showDialogToInsertBrokerUrl() {
        val dialogBuilder = AlertDialog.Builder(this)
        val inflater = this.layoutInflater
        val dialogView = inflater.inflate(R.layout.dialog_input_broker_url, null)
        dialogBuilder.setView(dialogView)

        val brokerSelector = dialogView.findViewById<Spinner>(R.id.broker_selector)
        val customBrokerUrl = dialogView.findViewById<EditText>(R.id.broker_url)

        brokerSelector.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View, position: Int, id: Long) {
                val selectedUrl = parent.getItemAtPosition(position).toString()
                if (selectedUrl == "use-custom-url") {
                    customBrokerUrl.visibility = View.VISIBLE
                } else {
                    customBrokerUrl.visibility = View.GONE
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                // Handle case where nothing is selected (if needed)
            }
        }
        val testEnvironment = dialogView.findViewById<SwitchCompat>(R.id.testing_environment)
        val confirmButton = dialogView.findViewById<MaterialButton>(R.id.button_confirm)

        val dialog = dialogBuilder.create()
        dialog.setCancelable(false)

        val protocol = dialogView.findViewById<Spinner>(R.id.protocol)

        confirmButton.setOnClickListener { v: View? ->
            var brokerComboSelect = brokerSelector.selectedItem.toString()
            if (brokerComboSelect == "use-text-input") {
                brokerComboSelect = customBrokerUrl.text.toString()
            }
            val item = protocol.selectedItem
            // possible values for protocol: websocket, mqtt
            val protocolString = item?.toString() ?: "websocket"

            val map: MutableMap<String, String> = HashMap()
            map["broker"] = brokerComboSelect
            map["protocol"] = protocolString

            (applicationContext as NFCApp).useTestEnvironment = testEnvironment.isChecked

            try {
                onBrockerDialogConfirm(map)
                dialog.dismiss()
            } catch (e: URISyntaxException) {
                Log.e(this.localClassName, e.toString())
            }
        }

        dialog.show()
    }

    @Throws(URISyntaxException::class)
    fun onBrockerDialogConfirm(userInput: Map<String, String>) {
        var brokerUrl = userInput["broker"]
        if (brokerUrl == "localhost") {
            brokerUrl = "ssl://localhost:8883"
        }
        val protocolString = userInput["protocol"]

        val deviceId = (application as NFCApp).getAndroidId()
        ClientManager.init(
            if (protocolString == "mqtt") ClientProtocol.MQTT else ClientProtocol.WEBSOCKET,
            brokerUrl,
            deviceId
        )
        val intent = Intent(this, ConnectionService::class.java)
        intent.setPackage(applicationContext.packageName)
        startService(intent)
    }

    override fun onResume() {
        super.onResume()
        val nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        if (nfcAdapter == null || !nfcAdapter.isEnabled) {
            showNfcNotEnabledDialog()
        }
        nfcAdapter?.disableReaderMode(this)
        val filter = IntentFilter(AbstractService.CONNECTION_STATUS_ACTION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(connectionStatusReceiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(connectionStatusReceiver, filter)
        }
    }

    private fun setupNextActivityButton() {
        val next = findViewById<Button>(R.id.continue_button)
        next?.setOnClickListener {
            val intent = Intent(this@WelcomeActivity, PhoneNumberInputActivity::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                intent.setPackage(applicationContext.packageName)
            }
            startActivity(intent)
        }
    }

    private fun showNfcNotEnabledDialog() {
        AlertDialog.Builder(this).apply {
            setMessage(
                "NFC ist auf diesem Gerät nicht aktiviert. Möchten Sie es aktivieren, um die App verwenden zu können?"
            )
            setPositiveButton("Ja") { dialog: DialogInterface?, which: Int ->
                startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
            }
            setNegativeButton("Nein") { dialog: DialogInterface?, which: Int ->
                finish() // Close the application
            }
            setCancelable(false)
            show()
        }
    }
}