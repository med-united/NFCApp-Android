package health.medunited.nfcapp_android.egk;

import androidx.annotation.Keep;

import org.greenrobot.eventbus.Subscribe;

import java.util.logging.Level;
import java.util.logging.Logger;

import de.gematik.ti.cardreader.provider.api.events.card.CardAbsentEvent;
import health.medunited.nfcapp_android.activities.CardInsertionActivity;
import health.medunited.nfcapp_android.artemis.ClientManager;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class CardAbsentEventSubscriber {

    private static final Logger log = Logger.getLogger(CardAbsentEventSubscriber.class.getName());

    private final CardInsertionActivity context;

    public CardAbsentEventSubscriber(CardInsertionActivity context) {
        this.context = context;
    }

    @Subscribe
    @Keep
    public void onCardAbsentEvent(CardAbsentEvent event) {
        context.setStatusText("Kann Karte nicht an Server senden");
        try {
            ClientManager clientManager = ClientManager.getInstance();
            String deviceId = DeviceUtils.getDeviceId(context);
            clientManager.sendCardRemovedEvent(deviceId);
        } catch (Exception e) {
            log.log(Level.SEVERE, "Error communicating with the server", e);
        }

    }
}
