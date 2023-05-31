package health.medunited.nfcapp_android;

import android.content.Context;
import android.provider.Settings;
import android.util.Log;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.greenrobot.eventbus.Subscribe;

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

public class CardEventSubscriber {

    private static final String TAG = "PaceKey";

    private final Context context;

    private static HealthCard healthCard;

    private final String canNumber;

    public CardEventSubscriber(Context context, String canNumber) {
        this.context = context;
        this.canNumber = canNumber;
    }

    @Subscribe
    public void onPaceKeyEvent(RequestPaceKeyEvent event) throws MqttException {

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
    }

    public static void sendSelectFile() {
        try {
            // Open a basic channel
            ICardChannel channel = healthCard.getCurrentCardChannel();

            byte[] selectFiledata = new byte[]{(byte) -46, (byte) 118, (byte) 0, (byte) 1, (byte) 68, (byte) -128, (byte) 0};

            CommandApdu selectFileCommand = new CommandApdu(0x00, 0xA4, 0x04, 12, selectFiledata);

            IResponseApdu selectFileResponse = channel.transmit(selectFileCommand);

            Log.d(TAG, "Select file response: " + selectFileResponse.getSW1() + " " + selectFileResponse.getSW2());

        } catch (CardException e) {
            // Handle card connection or APDU transmission errors
            e.printStackTrace();
        }
    }

    public static void sendSelectHca() {
        try {
            // Open a basic channel
            ICardChannel channel = healthCard.getCurrentCardChannel();

            byte[] selectHcaData = new byte[]{(byte) -46, (byte) 118, (byte) 0, (byte) 0, (byte) 1, (byte) 2};
            CommandApdu selectHcaCommand = new CommandApdu(0x00, 0xA4, 0x04, 12, selectHcaData);
            IResponseApdu selectHcaResponse = channel.transmit(selectHcaCommand);

            Log.d(TAG, "Select hca response: " + selectHcaResponse.getSW1() + " " + selectHcaResponse.getSW2());

        } catch (CardException e) {
            // Handle card connection or APDU transmission errors
            e.printStackTrace();
        }
    }

    public static void sendReadBinary() {
        try {
            // Open a basic channel
            ICardChannel channel = healthCard.getCurrentCardChannel();

            CommandApdu readBinaryCommand = new CommandApdu(0x00, 0xB0, 0x81,
                    0x00, 0xFF);
            IResponseApdu readBinaryResponse = channel.transmit(readBinaryCommand);

            Log.d(TAG, "Read binary response: " + readBinaryResponse.getSW1() + " " + readBinaryResponse.getSW2());

        } catch (CardException e) {
            // Handle card connection or APDU transmission errors
            e.printStackTrace();
        }
    }
}

