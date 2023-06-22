package health.medunited.nfcapp_android.egk;

import android.util.Log;

import org.greenrobot.eventbus.Subscribe;

import java.util.Arrays;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.gematik.ti.cardreader.provider.api.card.CardException;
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
import health.medunited.nfcapp_android.codec.Message;

public class CardCommandHandler {

    private static final Logger log = Logger.getLogger(CardCommandHandler.class.getName());

    private static final String TAG = "PaceKey";

    private static HealthCard healthCard;

    private final String canNumber;

    private static CardInsertionActivity cardInsertionActivity;

    public CardCommandHandler(String canNumber, CardInsertionActivity cardInsertionActivity) {
        this.canNumber = canNumber;
        CardCommandHandler.cardInsertionActivity = cardInsertionActivity;
    }

    @Subscribe
    public void onPaceKeyEvent(RequestPaceKeyEvent event) {

        ICard card = event.getCard();
        try {
            healthCard = new HealthCard(card);

            new TrustedChannelPaceKeyExchange(healthCard, canNumber).negotiatePaceKey().subscribe(
                    new Subscriber<PaceKey>() {
                        @Override
                        public void onSuccess(final PaceKey paceKey) {
                            CardCommandHandler.cardInsertionActivity.runOnUiThread(() -> {
                                CardCommandHandler.cardInsertionActivity.setStatusText("Verschlüsselung aktiviert");
                            });
                            event.getResponseListener()
                                    .handlePaceKey(paceKey);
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

    public static IResponseApdu sendPaceKeyExchangeCommand(byte[] command) {
        ICardChannel channel = healthCard.getCurrentCardChannel();

        byte cla = command[0];
        byte ins = command[1];
        byte p1 = command[2];
        byte p2 = command[3];

        byte[] data = null;
        Integer ne = null;

        if (Arrays.equals(command, new byte[]{0, -92, 4, 4, 0})) {
            ne = 0;
        } else if (Arrays.equals(command, new byte[]{0, -92, 2, 12, 2, 1, 28})) {
            data = new byte[]{command[5], command[6]};
        } else if (Arrays.equals(command, new byte[]{0, -80, 0, 0, 0})) {
            ne = 0;
        } else if (Arrays.equals(command, new byte[]{0, 34, -63, -92, 15, -128, 10, 4, 0, 127, 0, 7, 2, 2, 4, 2, 2, -125, 1, 2})) {
            int dataLength = command.length - 4;
            data = Arrays.copyOfRange(command, 5, 4 + dataLength);
        } else if (Arrays.equals(command, new byte[]{16, -122, 0, 0, 2, 124, 0, 0})) {
            data = new byte[]{command[5], command[6]};
            ne = 0;
        } else if (command[0] == 16) {
            int dataLength = command.length - 5;
            data = Arrays.copyOfRange(command, 5, 4 + dataLength);
            ne = 0;
        } else if (command.length == 18) {
            int dataLength = command.length - 5;
            data = Arrays.copyOfRange(command, 5, 4 + dataLength);
            ne = 0;
        }

        CommandApdu commandApdu = new CommandApdu(cla & 0xFF, ins & 0xFF, p1 & 0xFF, p2 & 0xFF, data, ne);

        try {
            return channel.transmit(commandApdu);
        } catch (CardException e) {
            log.log(Level.SEVERE, e.getMessage());
        }
        return null;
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

            IResponseApdu response = channel.transmit(command);

            Log.d(TAG, "Command response: " + response.getSW1() + " " + response.getSW2());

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
}

