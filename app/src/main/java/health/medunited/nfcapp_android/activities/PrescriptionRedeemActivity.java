package health.medunited.nfcapp_android.activities;

import android.app.Activity;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;

import health.medunited.nfcapp_android.prescription.Prescription;
import health.medunited.nfcapp_android.prescription.PrescriptionAdapter;
import health.medunited.nfcapp_android.R;

public class PrescriptionRedeemActivity extends AppCompatActivity {

    private static final Logger log = Logger.getLogger(PrescriptionRedeemActivity.class.getName());

    private List<Prescription> prescriptions = new ArrayList<>();
    private PrescriptionAdapter prescriptionAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prescription_redeem);

        // Get the LinearLayout to add TextViews dynamically
        LinearLayout linearLayout = findViewById(R.id.linearLayout);

        // Add prescription data to the list
        //TODO: this is just a test
        prescriptions.add(new Prescription("Prescription ID 1", "https://fullUrl1", "Authored On 1"));
        prescriptions.add(new Prescription("Prescription ID 2", "https://fullUrl2", "Authored On 2"));

        // Set up RecyclerView and adapter
        RecyclerView recyclerView = findViewById(R.id.prescriptionRecyclerView);
        prescriptionAdapter = new PrescriptionAdapter(prescriptions);
        recyclerView.setAdapter(prescriptionAdapter);

        // Set the layout manager for RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Get the ConstraintLayout containing the header text
        //LinearLayout layoutBelowHeader = findViewById(R.id.layoutBelowHeader);

        //TODO: get the prescriptions from the xml
//        try {
//            getPrescriptionsFromXml(this, linearLayout, layoutBelowHeader);
//        } catch (XmlPullParserException | IOException e) {
//            throw new RuntimeException(e);
//        }
    }

    private void getPrescriptionsFromXml(Activity activity, LinearLayout linearLayout, LinearLayout layoutBelowHeader)
            throws XmlPullParserException, IOException {
        Resources res = activity.getResources();
        XmlResourceParser xpp = res.getXml(R.xml.task_with_pnw);
        xpp.next();
        int eventType = xpp.getEventType();
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && Objects.equals(xpp.getName(), "fullUrl")) {
                String fullUrl = xpp.getAttributeValue(null, "value");
                // Extract the last string after the '/' character
                String[] parts = fullUrl.split("/");
                String lastString = parts[parts.length - 1];
                // Create a new TextView and set the extracted string as its text
                TextView textView = new TextView(activity);
                textView.setText(lastString);
                // Add the TextView to the LinearLayout
                layoutBelowHeader.addView(textView);}
            eventType = xpp.next();
        }
    }
}
