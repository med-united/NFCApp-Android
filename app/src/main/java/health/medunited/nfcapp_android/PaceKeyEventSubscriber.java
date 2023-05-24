package health.medunited.nfcapp_android;

import android.util.Log;

import org.greenrobot.eventbus.Subscribe;

import java.util.logging.Logger;

import de.gematik.ti.cardreader.provider.api.card.CardException;
import de.gematik.ti.cardreader.provider.api.card.ICard;
import de.gematik.ti.cardreader.provider.api.card.ICardChannel;
import de.gematik.ti.cardreader.provider.api.command.CommandApdu;
import de.gematik.ti.cardreader.provider.api.command.IResponseApdu;
import de.gematik.ti.cardreader.provider.nfc.security.SecureMessaging;
import de.gematik.ti.healthcard.control.common.pace.TrustedChannelPaceKeyExchange;
import de.gematik.ti.healthcardaccess.HealthCard;
import de.gematik.ti.healthcardaccess.IHealthCard;
import de.gematik.ti.healthcardaccess.operation.Subscriber;
import de.gematik.ti.openhealthcard.events.request.RequestPaceKeyEvent;
import de.gematik.ti.openhealthcard.events.response.entities.PaceKey;

public class PaceKeyEventSubscriber {

    private static final Logger log = Logger.getLogger(PaceKeyEventSubscriber.class.getName());

    private static final String TAG = "PaceKey";

    @Subscribe
    public void onPaceKeyEvent(RequestPaceKeyEvent event) {

        ICard card = event.getCard();

        IHealthCard healthCard = new HealthCard(card);

        new TrustedChannelPaceKeyExchange(healthCard, "123123").negotiatePaceKey().subscribe(
                new Subscriber<PaceKey>() {
                    @Override
                    public void onSuccess(final PaceKey paceKey) {
                        System.out.println("YES");
                        event.getResponseListener()
                                .handlePaceKey(paceKey);
                        sendMessage(healthCard, paceKey);
                    }

                    @Override
                    public void onError(final Throwable t) throws RuntimeException {
                        Log.e(TAG, "PaceKey negotiation failed! " + t.getMessage());
                    }
                });
    }

    private void sendMessage(IHealthCard card, PaceKey paceKey) {
        try {

            // Create SecureMessaging instance with the PaceKey
            SecureMessaging secureMessaging = new SecureMessaging(paceKey);

            // Open a basic channel
            ICardChannel channel = card.getCurrentCardChannel();

            byte[] selectFiledata = new byte[]{(byte) -46, (byte) 118, (byte) 0, (byte) 1, (byte) 68, (byte) -128, (byte) 0};
            byte[] selectHcaData = new byte[]{(byte) -46, (byte) 118, (byte) 0, (byte) 0, (byte) 1, (byte) 2};
            CommandApdu selectFileCommand = new CommandApdu(0x00, 0xA4, 0x04, 12, selectFiledata);
            CommandApdu selectHcaCommand = new CommandApdu(0x00, 0xA4, 0x04, 12, selectHcaData);
            CommandApdu readBinaryCommand = new CommandApdu(0x00, 0xB0, 0x81,
                    0x00, 0xFF);

//            CommandApdu secure1 = secureMessaging.encrypt(selectFileCommand);
//            CommandApdu secure2 = secureMessaging.encrypt(selectHcaCommand);
            //CommandApdu secure3 = secureMessaging.encrypt(readBinaryCommand);

            IResponseApdu selectFileResponse = channel.transmit(selectFileCommand);
            IResponseApdu selectHcaResponse = channel.transmit(selectHcaCommand);
            IResponseApdu readBinaryResponse = channel.transmit(readBinaryCommand);

            System.out.println(selectFileResponse.getSW1() + " " + selectFileResponse.getSW2());
            System.out.println(selectHcaResponse.getSW1() + " " + selectHcaResponse.getSW2());
            System.out.println(readBinaryResponse.getSW1() + " " + readBinaryResponse.getSW2());

        } catch (CardException e) {
            // Handle card connection or APDU transmission errors
            e.printStackTrace();
        }
    }
}

