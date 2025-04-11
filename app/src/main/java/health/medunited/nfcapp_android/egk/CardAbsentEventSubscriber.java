package health.medunited.nfcapp_android.egk;

import androidx.annotation.Keep;

import org.greenrobot.eventbus.Subscribe;

import java.util.logging.Level;
import java.util.logging.Logger;

import de.gematik.ti.cardreader.provider.api.events.card.CardAbsentEvent;
import health.medunited.nfcapp_android.websocket.WebSocketClient;

public class CardAbsentEventSubscriber {

    private static final Logger log = Logger.getLogger(CardAbsentEventSubscriber.class.getName());

    private final CardActivityListener listener;
    private final String deviceId;

    public CardAbsentEventSubscriber(CardActivityListener listener, String deviceId) {
        this.listener = listener;
        this.deviceId = deviceId;
    }

    @Subscribe
    @Keep
    public void onCardAbsentEvent(CardAbsentEvent event) {
        listener.onError(CardActivityListener.ErrorMessage.ERROR_SEND_CARD);
        try {
            WebSocketClient clientManager = WebSocketClient.getInstance();
            clientManager.sendCardRemovedEvent(deviceId);
        } catch (Exception e) {
            log.log(Level.SEVERE, "Error communicating with the server", e);
        }

    }
}
