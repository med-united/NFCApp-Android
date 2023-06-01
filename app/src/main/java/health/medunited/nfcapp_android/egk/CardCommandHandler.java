package health.medunited.nfcapp_android.egk;

import android.content.Context;
import android.provider.Settings;
import android.util.Log;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.greenrobot.eventbus.Subscribe;

import java.util.logging.Level;
import java.util.logging.Logger;

import de.gematik.ti.cardreader.provider.api.card.CardException;
import de.gematik.ti.cardreader.provider.api.card.ICard;
import de.gematik.ti.cardreader.provider.api.card.ICardChannel;
import de.gematik.ti.cardreader.provider.api.command.CommandApdu;
import de.gematik.ti.cardreader.provider.api.command.IResponseApdu;
import de.gematik.ti.healthcard.control.common.pace.TrustedChannelPaceKeyExchange;
import de.gematik.ti.healthcardaccess.HealthCard;
import de.gematik.ti.healthcardaccess.operation.Subscriber;
import de.gematik.ti.openhealthcard.events.request.RequestPaceKeyEvent;
import de.gematik.ti.openhealthcard.events.response.entities.PaceKey;
import health.medunited.nfcapp_android.artemis.CardTerminalPublisher;
import health.medunited.nfcapp_android.codec.Message;

public class CardCommandHandler {

    private static final Logger log = Logger.getLogger(CardCommandHandler.class.getName());

    private static final String TAG = "PaceKey";

    private final Context context;

    private static HealthCard healthCard;

    private final String canNumber;

    public CardCommandHandler(Context context, String canNumber) {
        this.context = context;
        this.canNumber = canNumber;
    }

    @Subscribe
    public void onPaceKeyEvent(RequestPaceKeyEvent event) {
        try {
            CardTerminalPublisher.sendCardInsertedMessage(Settings.Secure.getString(
                    context.getContentResolver(), Settings.Secure.ANDROID_ID));

            ICard card = event.getCard();

            healthCard = new HealthCard(card);

            new TrustedChannelPaceKeyExchange(healthCard, canNumber).negotiatePaceKey().subscribe(
                    new Subscriber<PaceKey>() {
                        @Override
                        public void onSuccess(final PaceKey paceKey) {
                            event.getResponseListener()
                                    .handlePaceKey(paceKey);
                        }

                        @Override
                        public void onError(final Throwable t) throws RuntimeException {
                            Log.e(TAG, "PaceKey negotiation failed! " + t.getMessage());
                        }
                    });
        } catch (MqttException e) {
            log.log(Level.SEVERE, "Error communicating with the server: ", e);
        }

    }

    public static void sendCommand(byte[] sicctWithApduMessage) {
        try {
            // Open a basic channel
            ICardChannel channel = healthCard.getCurrentCardChannel();

            CommandApdu command = unwrapCommandApdu(sicctWithApduMessage);

            IResponseApdu response = channel.transmit(command);

            Log.d(TAG, "Command response: " + response.getSW1() + " " + response.getSW2());

        } catch (CardException e) {
            // Handle card connection or APDU transmission errors
            e.printStackTrace();
        }
    }

    private static CommandApdu unwrapCommandApdu(byte[] sicctWithApduMessage) {
        Message message = new Message(sicctWithApduMessage);
        byte[] apduMessage = message.getBody();
        // READ BINARY
        if (message.getP1() == (byte) 0x81) {
            return new CommandApdu(apduMessage[0] & 0xFF, apduMessage[1] & 0xFF, apduMessage[2] & 0xFF, apduMessage[3] & 0xFF, sicctWithApduMessage[4] & 0xFF);
        } else {
            // GET FILE ROOT OR GET HCA
            return new CommandApdu(apduMessage[0] & 0xFF, apduMessage[1] & 0xFF, apduMessage[2] & 0xFF, apduMessage[3] & 0xFF, message.getAPDUData());
        }
    }
}

