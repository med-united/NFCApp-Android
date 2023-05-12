package health.medunited.nfcapp_android;

import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.security.NoSuchAlgorithmException;

import javax.crypto.SecretKey;

import de.gematik.ti.cardreader.provider.api.card.CardException;
import de.gematik.ti.cardreader.provider.api.card.ICard;
import de.gematik.ti.cardreader.provider.api.card.ICardChannel;
import de.gematik.ti.cardreader.provider.api.command.CommandApdu;
import de.gematik.ti.cardreader.provider.api.command.ICommandApdu;
import de.gematik.ti.cardreader.provider.api.command.IResponseApdu;
import de.gematik.ti.cardreader.provider.nfc.security.SecureMessaging;
import de.gematik.ti.openhealthcard.events.request.RequestPaceKeyEvent;
import de.gematik.ti.openhealthcard.events.response.entities.PaceKey;
import health.medunited.nfcapp_android.security.PACEKeyGenerator;

public class PaceKeyEventSubscriber {

    @Subscribe
    public void onPaceKeyEvent(RequestPaceKeyEvent event) {
        // Get the card from the event
        ICard card = event.getCard();

        // Send commands to the card
        if (card != null) {
            // Connect to the NFC card
            try {

                // Generate PACE keys
                SecretKey[] paceKeys = PACEKeyGenerator.generatePACEKeys();

                // Create PaceKey object
                PaceKey paceKey = new PaceKey(paceKeys[0].getEncoded(), paceKeys[1].getEncoded());

                // Create SecureMessaging instance with the PaceKey
                SecureMessaging secureMessaging = new SecureMessaging(paceKey);

                // Open a basic channel
                ICardChannel channel = card.openBasicChannel();

                ICommandApdu command = new CommandApdu(0x00, 0xB0, 0x00,
                        0x00);
                CommandApdu securedCommandBytes = secureMessaging.encrypt(command);
                IResponseApdu response = channel.transmit(securedCommandBytes);

                System.out.println(response);

            } catch (CardException e) {
                // Handle card connection or APDU transmission errors
                e.printStackTrace();
            } catch (NoSuchAlgorithmException | IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    // Add other event handling methods as needed
}
