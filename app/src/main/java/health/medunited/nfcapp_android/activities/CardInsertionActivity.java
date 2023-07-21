package health.medunited.nfcapp_android.activities;

import android.content.Intent;
import android.nfc.NfcAdapter;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.greenrobot.eventbus.EventBus;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.xml.bind.DatatypeConverter;

import de.gematik.ti.cardreader.provider.api.command.IResponseApdu;
import de.gematik.ti.cardreader.provider.nfc.control.NfcCardChecker;
import de.gematik.ti.cardreader.provider.nfc.entities.NfcCardReader;
import health.medunited.nfcapp_android.activities.task.FetchPrescriptions;
import health.medunited.nfcapp_android.artemis.MqttClientManager;
import health.medunited.nfcapp_android.artemis.MqttCallbackHandler;
import health.medunited.nfcapp_android.artemis.SerializablePaceKey;
import health.medunited.nfcapp_android.artemis.Topics;
import health.medunited.nfcapp_android.codec.Message;
import health.medunited.nfcapp_android.devicemessagemodule.DeviceMessage;
import health.medunited.nfcapp_android.egk.CardAbsentEventSubscriber;
import health.medunited.nfcapp_android.egk.CardCommandHandler;
import health.medunited.nfcapp_android.R;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class CardInsertionActivity extends AppCompatActivity implements MqttCallbackHandler {

    private static final Logger log = Logger.getLogger(CardInsertionActivity.class.getName());

    private NfcCardReader nfcCardReader;
    private NfcAdapter nfcAdapter;
    private NfcCardChecker nfcCardChecker;
    private CardCommandHandler cardCommandHandler;
    private CardAbsentEventSubscriber cardAbsentEventSubscriber;
    private BottomSheetDialog bottomSheetDialog;
    private Handler handler;
    private MqttClientManager mqttClientManager;
    static ObjectMapper objectMapper = new ObjectMapper();
    static boolean first = true;
    static int messageCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        supportRequestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_card_insert);
        mqttClientManager = MqttClientManager.getInstance();
        mqttClientManager.subscribe(this);
        handler = new Handler(Looper.getMainLooper());
        initializeViews();
        initializeNfcAdapter();
        initializeCardReader();
        cardCommandHandler = new CardCommandHandler(getCombinedDigits(), this);
        cardAbsentEventSubscriber = new CardAbsentEventSubscriber(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        initializeEventBus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterEventBus();
    }

    @Override
    public void onConnectionLost() {
        setStatusText("Fehler mit Serververbindung");
        try {
            sendCardRemovedEvent(DeviceUtils.getDeviceId(this));
        } catch (MqttException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onMessageArrived(String topic, MqttMessage message) {
        // Handle message arrived
        if (topic.equals(getPaceKeyTopic(DeviceUtils.getDeviceId(this)))) {
            handlePaceKeyCommand(message);
        } else {
            handleCardResponseMessage(DeviceUtils.getDeviceId(this), message);
        }
    }

    @Override
    public void onDeliveryComplete(IMqttDeliveryToken token) {
        // Handle delivery complete
    }

    private String getPaceKeyTopic(String deviceId) {
        return "PaceKey/" + deviceId;
    }

    private void handlePaceKeyCommand(MqttMessage message) {
        try {
            SerializablePaceKey paceKey = objectMapper.readValue(message.getPayload(), SerializablePaceKey.class);
            CardCommandHandler.setPaceKey(paceKey);
        } catch (IOException e) {
            processPaceKeyCommand(message);
        }
    }

    private void handleCardResponseMessage(String deviceId, MqttMessage message) {
        messageCount++;
        setMessageCount(messageCount);

        IResponseApdu iResponseApdu = CardCommandHandler.sendCommand(message.getPayload());
        try {
            if (iResponseApdu != null) {
                sendCardResponseEvent(deviceId, message.getPayload(), iResponseApdu);
            } else {
                Log.w("APDU", "No response given");
            }
            Message sicct = new Message(message.getPayload());

            if (isLastMessage(sicct)) {
                if (first) {
                    first = false;
                } else {
                    this.runOnUiThread(() -> {
                        new FetchPrescriptions(this).execute();
                    });
                    messageCount = 0;
                    sendCardRemovedEvent(deviceId);
                }
            }
        } catch (Exception e) {
            Log.e("ACTIVEMQ", "Can't send response: " + e.getMessage());
        }
    }

    public void sendCardRemovedEvent(String deviceId) throws MqttException {
        health.medunited.nfcapp_android.devicemessagemodule.DeviceMessage deviceMessage = new health.medunited.nfcapp_android.devicemessagemodule.DeviceMessage();
        deviceMessage.setDeviceId(deviceId);
        deviceMessage.setMessage(constructCardRemovedMessage());
        byte[] payload = serializeDeviceMessage(deviceMessage);
        MqttMessage message = new MqttMessage(payload);
        mqttClientManager.publish(Topics.CARD_TERMINAL, message);
    }

    private byte[] constructCardRemovedMessage() {
        // 50 indicates an event in SICCT
        // 85 at the 11th position indicates Karte entfernt
        return DatatypeConverter.parseHexBinary("500000000E000000000485020000");
    }

    private boolean isLastMessage(Message sicct) {
        return sicct.getCLA() == 0x00 && sicct.getIns() == (byte) 0xB0 && sicct.getP1() == (byte) 0x87 && sicct.getP2() == 0x00;
    }

    private void processPaceKeyCommand(MqttMessage message) {
        IResponseApdu responseApdu = CardCommandHandler.sendPaceKeyExchangeCommand(message.getPayload());
        if(responseApdu == null) {
            Log.w("PACE", "No response given");
            return;
        }
        MqttMessage mqttResponse = new MqttMessage(responseApdu.getBytes());
        try {
            mqttClientManager.publish(Topics.PACE_KEY_RESPONSE + DeviceUtils.getDeviceId(this), mqttResponse);
        } catch (MqttException e) {
            log.log(Level.SEVERE, e.getMessage());
        }
    }

    private byte[] constructSicctMessage(byte[] commandBytes, IResponseApdu response) {
        byte[] sicctEnvelope = Arrays.copyOfRange(commandBytes, 0, 10);
        sicctEnvelope[0] = (byte) 0x83;

        byte[] responseBytes = response.getBytes();
        byte[] adpuLength = ByteBuffer.allocate(4).putInt(responseBytes.length).array();
        sicctEnvelope[6] = adpuLength[0];
        sicctEnvelope[7] = adpuLength[1];
        sicctEnvelope[8] = adpuLength[2];
        sicctEnvelope[9] = adpuLength[3];

        byte[] sicctMessage = new byte[sicctEnvelope.length + responseBytes.length];
        System.arraycopy(sicctEnvelope, 0, sicctMessage, 0, sicctEnvelope.length);
        System.arraycopy(responseBytes, 0, sicctMessage, sicctEnvelope.length, responseBytes.length);

        return sicctMessage;
    }

    private void sendCardResponseEvent(String deviceId, byte[] commandBytes, IResponseApdu response) {
        try {

            byte[] sicctMessage = constructSicctMessage(commandBytes, response);

            // Create a CardTerminalMessage instance with the deviceId
            health.medunited.nfcapp_android.devicemessagemodule.DeviceMessage deviceMessage = new DeviceMessage();
            deviceMessage.setDeviceId(deviceId);
            deviceMessage.setMessage(sicctMessage);
            byte[] payload = serializeDeviceMessage(deviceMessage);
            MqttMessage message = new MqttMessage(payload);
            mqttClientManager.publish(Topics.CARD_TERMINAL, message);
        } catch (MqttException e) {
            log.log(Level.SEVERE, "Could not send message with payload", e);
        }
    }

    private byte[] serializeDeviceMessage(health.medunited.nfcapp_android.devicemessagemodule.DeviceMessage deviceMessage) {
        try {
            return objectMapper.writeValueAsBytes(deviceMessage);
        } catch (JsonProcessingException e) {
            log.log(Level.SEVERE, "Error serializing LWT message: ", e);
            return null;
        }
    }

    private void initializeViews() {
        setupPreviousButton();
        setupConnectCardButton();
    }

    private void initializeNfcAdapter() {
        nfcAdapter = NfcAdapter.getDefaultAdapter(this);
    }

    private void initializeCardReader() {
        nfcCardReader = new NfcCardReader(nfcAdapter, this);
        nfcCardChecker = new NfcCardChecker(nfcCardReader);
    }

    private void initializeEventBus() {
        EventBus eventBus = EventBus.getDefault();
        eventBus.register(cardCommandHandler);
        eventBus.register(cardAbsentEventSubscriber);
    }

    private void unregisterEventBus() {
        EventBus eventBus = EventBus.getDefault();
        eventBus.unregister(cardCommandHandler);
        eventBus.unregister(cardAbsentEventSubscriber);
    }

    private String getCombinedDigits() {
        Bundle enteredDigits = getIntent().getExtras();
        if (enteredDigits == null) {
            return null;
        }
        String digit1 = enteredDigits.getString("digit1");
        String digit2 = enteredDigits.getString("digit2");
        String digit3 = enteredDigits.getString("digit3");
        String digit4 = enteredDigits.getString("digit4");
        String digit5 = enteredDigits.getString("digit5");
        String digit6 = enteredDigits.getString("digit6");
        return digit1 + digit2 + digit3 + digit4 + digit5 + digit6;
    }

    private void subscribeToDeviceEvents() {
        mqttClientManager.subscribe(this);
        String text = "Für Nachrichten angemeldet";
        setStatusText(text);
    }

    private void publishDeviceFUMessage() {
        try {
            mqttClientManager.sendFUMessage(DeviceUtils.getDeviceId(this));
            String text = "Neues Gerät angemeldet";
            setStatusText(text);
        } catch (MqttException e) {
            log.log(Level.SEVERE, "Error communicating with the server: ", e);
            String text = "Fehler bei Gerät anmelden";
            setStatusText(text);
        }
    }

    public void setStatusText(String text) {
        if (bottomSheetDialog != null) {
            TextView textView = bottomSheetDialog.findViewById(R.id.statusText);
            if (textView != null) {
                textView.setText(text);
            } else {
                Log.w("VIEW", "TextView not available in bottomSheetDialog");
            }
        } else {
            Log.w("VIEW", "bottomSheetDialog not available");
        }
    }

    private void setupPreviousButton() {
        Button previousButton = findViewById(R.id.previous_button);
        previousButton.setOnClickListener(v -> {
            finishAndRemoveTask();
        });
    }

    private void setupConnectCardButton() {
        Button connectCardButton = findViewById(R.id.button5);
        connectCardButton.setOnClickListener(v -> {
            subscribeToDeviceEvents();
            publishDeviceFUMessage();
            showScanningDialog();
        });
    }

    private void showScanningDialog() {
        bottomSheetDialog = new BottomSheetDialog(this);
        bottomSheetDialog.setContentView(R.layout.dialog_scanning_card);
        bottomSheetDialog.setCanceledOnTouchOutside(false);
        Button buttonCancel = bottomSheetDialog.findViewById(R.id.button_cancel);
        assert buttonCancel != null;
        bottomSheetDialog.show();
        buttonCancel.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            try {
                MqttClientManager.getInstance().sendCardRemovedEvent(DeviceUtils.getDeviceId(this));
            } catch (MqttException e) {
                throw new RuntimeException(e);
            }
            finishAndRemoveTask();
        });
    }

    public void setMessageCount(int progress) {
        ProgressBar progressBar = bottomSheetDialog.findViewById(R.id.progressBar);
        if (progressBar != null) {
            progressBar.setProgress(progress, true);
        } else {
            Log.w("VIEW", "ProgressBar not available in bottomSheetDialog");
        }
    }

    public void showScanningCompletedDialog() {
        bottomSheetDialog.dismiss();
        bottomSheetDialog.setContentView(R.layout.dialog_card_reading_completed);
        bottomSheetDialog.show();
        handler.postDelayed(this::navigateToNextActivity, 1000);
    }

    private void navigateToNextActivity() {
        bottomSheetDialog.dismiss();
        Intent intent = new Intent(CardInsertionActivity.this, PrescriptionRetrieveActivity.class);
        startActivity(intent);
    }

}
