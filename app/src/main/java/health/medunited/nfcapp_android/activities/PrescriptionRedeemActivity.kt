package health.medunited.nfcapp_android.activities

import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import health.medunited.nfcapp_android.R
import health.medunited.nfcapp_android.activities.util.ActivityBehaviourUtils
import health.medunited.nfcapp_android.activities.webview.EXTRA_PRESCRIPTION_URLS
import health.medunited.nfcapp_android.activities.webview.WebviewActivity
import health.medunited.nfcapp_android.prescription.Prescription
import health.medunited.nfcapp_android.prescription.PrescriptionAdapter
import java.util.stream.Collectors

class PrescriptionRedeemActivity : AppCompatActivity(), PrescriptionAdapter.OnItemClickListener {

    private val selectedPrescriptions: MutableList<Prescription> = java.util.ArrayList()
    private var prescriptions: List<Prescription> = java.util.ArrayList()
    private var addToBasketButton: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_prescription_redeem)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("prescriptions", Array<Prescription>::class.java)?.let {
                prescriptions =
                    it.toList()
            }
        } else {
            intent.getSerializableExtra("prescriptions")?.let { prescriptions = (it as Array<Prescription>).toList() }
        }

        setupAddToBasketButton()
        showPrescriptions()

        if (prescriptions.isEmpty()) {
            val subtitle = findViewById<TextView>(R.id.subtitle)
            subtitle.text = "Keine Rezepte auf der Karte gefunden."
        }

        ActivityBehaviourUtils.defaultBackButtonBehaviour(this)
    }

    override fun onResume() {
        super.onResume()
        val nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        nfcAdapter.disableReaderMode(this)
    }

    private fun showPrescriptions() {
        // Set up RecyclerView and adapter
        val recyclerView = findViewById<RecyclerView>(R.id.prescriptions)
        val prescriptionAdapter = PrescriptionAdapter(prescriptions, this@PrescriptionRedeemActivity)
        recyclerView.adapter = prescriptionAdapter

        // Set the layout manager for RecyclerView
        recyclerView.layoutManager = LinearLayoutManager(this@PrescriptionRedeemActivity)
    }


    private fun setupAddToBasketButton() {
        addToBasketButton = findViewById(R.id.add_to_basket)
        addToBasketButton!!.setEnabled(!selectedPrescriptions.isEmpty())
        addToBasketButton!!.setOnClickListener { v: View? ->
            val intent = Intent(
                this@PrescriptionRedeemActivity,
                WebviewActivity::class.java
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                intent.setPackage(applicationContext.packageName)
            }
            val prescriptionUrls = selectedPrescriptions.stream()
                .map { obj: Prescription -> obj.taskUrl }
                .collect(Collectors.toCollection { ArrayList() })
            intent.putStringArrayListExtra(EXTRA_PRESCRIPTION_URLS, prescriptionUrls)
            startActivity(intent)
        }
    }

    override fun setSelect(prescription: Prescription, select: Boolean) {
        if (select) {
            if (!selectedPrescriptions.contains(prescription)) {
                selectedPrescriptions.add(prescription)
                addToBasketButton!!.isEnabled = true
            }
        } else {
            selectedPrescriptions.remove(prescription)
            addToBasketButton!!.isEnabled = !selectedPrescriptions.isEmpty()
        }
    }

    override fun isSelected(prescription: Prescription): Boolean {
        return selectedPrescriptions.contains(prescription)
    }
}