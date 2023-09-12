package health.medunited.nfcapp_android.egk;

import android.util.Log;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.greenrobot.eventbus.Subscribe;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import javax.xml.bind.DatatypeConverter;

import de.gematik.ti.cardreader.provider.api.card.ICard;
import de.gematik.ti.cardreader.provider.api.card.ICardChannel;
import de.gematik.ti.cardreader.provider.api.command.AbstractApdu;
import de.gematik.ti.cardreader.provider.api.command.CommandApdu;
import de.gematik.ti.cardreader.provider.api.command.IResponseApdu;
import de.gematik.ti.cardreader.provider.api.command.ResponseApdu;
import de.gematik.ti.healthcard.control.common.pace.TrustedChannelPaceKeyExchange;
import de.gematik.ti.healthcardaccess.HealthCard;
import de.gematik.ti.healthcardaccess.exceptions.runtime.BasicChannelException;
import de.gematik.ti.healthcardaccess.operation.Subscriber;
import de.gematik.ti.openhealthcard.events.request.RequestPaceKeyEvent;
import de.gematik.ti.openhealthcard.events.response.entities.PaceKey;
import health.medunited.nfcapp_android.activities.CardInsertionActivity;
import health.medunited.nfcapp_android.artemis.MessageEnvelope;
import health.medunited.nfcapp_android.artemis.MqttClientManager;
import health.medunited.nfcapp_android.codec.Message;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class CardCommandHandler {

    private static final Logger log = Logger.getLogger(CardCommandHandler.class.getName());

    private static final String TAG = "PaceKey";

    private static HealthCard healthCard;

    private final String canNumber;

    private static CardInsertionActivity cardInsertionActivity;

    static Map<String, List<APDUTiming>> apduTimings = new HashMap<>();

    public CardCommandHandler(String canNumber, CardInsertionActivity cardInsertionActivity) {
        this.canNumber = canNumber;
        CardCommandHandler.cardInsertionActivity = cardInsertionActivity;
    }

    @Subscribe
    public void onPaceKeyEvent(RequestPaceKeyEvent event) {

        ICard card = event.getCard();
        try {
            healthCard = new HealthCard(card);

            cardInsertionActivity.setStatusText("Karte gefunden");

            new TrustedChannelPaceKeyExchange(healthCard, canNumber).negotiatePaceKey().subscribe(
                    new Subscriber<PaceKey>() {
                        @Override
                        public void onSuccess(final PaceKey paceKey) {
                            CardCommandHandler.cardInsertionActivity.runOnUiThread(() -> {
                                CardCommandHandler.cardInsertionActivity.setStatusText("Verschlüsselung aktiviert");
                            });
                            event.getResponseListener()
                                    .handlePaceKey(paceKey);
                            try {
                                MqttClientManager mqttClientManager = MqttClientManager.getInstance();
                                mqttClientManager.sendCardInsertedMessage(DeviceUtils.getDeviceId(cardInsertionActivity));
                            } catch (MqttException e) {
                                log.log(Level.SEVERE, "Error communicating with the server: ", e);
                                cardInsertionActivity.setStatusText("Kann Karte nicht an Server senden");
                            }
                            MessageEnvelope messageEnvelope = new MessageEnvelope();
                            List<String> commands = messageEnvelope.getAllCommands();
                            for (String command : commands) {
                                IResponseApdu response = CardCommandHandler.sendCommand(DatatypeConverter.parseHexBinary(command));
                                byte[] sicctResponse = constructSicctMessage(DatatypeConverter.parseHexBinary(command), response);
                                messageEnvelope.setResponseForCommand(command, DatatypeConverter.printHexBinary(sicctResponse));
                            }
                            messageEnvelope.printCommandResponseMap();
                        }

                        @Override
                        public void onError(final Throwable t) throws RuntimeException {
                            Log.e(TAG, "PaceKey negotiation failed! " + t.getMessage());
                            if (Objects.requireNonNull(t.getMessage()).contains("AUTHENTICATION_FAILURE")) {
                                CardCommandHandler.cardInsertionActivity.runOnUiThread(() -> {
                                    CardCommandHandler.cardInsertionActivity.setStatusText("Falsche PIN");
                                });
                            } else {
                                CardCommandHandler.cardInsertionActivity.runOnUiThread(() -> {
                                    CardCommandHandler.cardInsertionActivity.setStatusText("Verschlüsselung fehlgeschlagen");
                                });
                            }
                        }
                    });
        } catch (BasicChannelException bce) {
            Log.e(TAG, "Card can't be read", bce);
            CardCommandHandler.cardInsertionActivity.runOnUiThread(() -> {
                CardCommandHandler.cardInsertionActivity.setStatusText("Karte nicht lesbar");
            });
        }
    }

    public static IResponseApdu sendCommand(byte[] sicctWithApduMessage) {
        try {
            if (healthCard == null) {
                Log.w(TAG, "healthCard is null");
                cardInsertionActivity.runOnUiThread(() -> {
                    cardInsertionActivity.setStatusText("Karte wurde entfernt");
                });
                return new ResponseApdu(new byte[]{0x62, 0x00});
            }
            // Open a basic channel
            ICardChannel channel = healthCard.getCurrentCardChannel();

            CommandApdu command = unwrapCommandApdu(sicctWithApduMessage);

            byte CLA = (byte) command.getCla();
            byte INS = (byte) command.getIns();
            byte P1 = (byte) command.getP1();
            byte P2 = (byte) command.getP2();

            String apduPrefix = DatatypeConverter.printHexBinary(new byte[]{
                    CLA, INS, P1, P2
            });
            APDUTiming apduTiming = new APDUTiming(apduPrefix);

            apduTimings.computeIfAbsent(apduPrefix, key -> new ArrayList<>()).add(apduTiming);

            // Transmit the command and receive the response
            IResponseApdu response = channel.transmit(command);
            apduTiming.stop();

            return response;

        } catch (Exception e) {
            // Handle card connection or APDU transmission errors
            Log.e(TAG, "Could not communicate with card", e);
            cardInsertionActivity.runOnUiThread(() -> {
                cardInsertionActivity.setStatusText("Fehler bei Karte lesen");
            });
            return new ResponseApdu(new byte[]{0x62, 0x00});
        }
    }

    public static String outputTimings() {
        return apduTimings.entrySet().stream()
                .flatMap(e -> e.getValue().stream())
                .map(APDUTiming::toString).collect(Collectors.joining("\n"));
    }


    private static CommandApdu unwrapCommandApdu(byte[] sicctWithApduMessage) {
        Message message = new Message(sicctWithApduMessage);
        byte[] apduMessage = message.getBody();
        CommandApdu commandApdu;
        if (message.getAPDUData() != null && message.getAPDUData().length > 0) {
            Integer ne = (apduMessage[0] == (byte) 0x00 && apduMessage[1] == (byte) 0x88 && (apduMessage.length - 6) == message.getAPDULength()) ? (int) apduMessage[apduMessage.length - 1] : null;
            commandApdu = new CommandApdu(apduMessage[0] & 0xFF, apduMessage[1] & 0xFF, apduMessage[2] & 0xFF, apduMessage[3] & 0xFF, message.getAPDUData(), ne);
        } else {
            commandApdu = new CommandApdu(apduMessage[0] & 0xFF, apduMessage[1] & 0xFF, apduMessage[2] & 0xFF, apduMessage[3] & 0xFF, apduMessage.length == 5 ? message.getExpectedLength() : AbstractApdu.EXPECTED_LENGTH_WILDCARD_EXTENDED);
        }
        return commandApdu;
    }

    private static byte[] constructSicctMessage(byte[] commandBytes, IResponseApdu response) {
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
}

