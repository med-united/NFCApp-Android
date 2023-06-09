package health.medunited.nfcapp_android.egk;

import android.content.Context;
import android.provider.Settings;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.greenrobot.eventbus.Subscribe;

import java.util.logging.Level;
import java.util.logging.Logger;

import de.gematik.ti.cardreader.provider.api.events.card.CardPresentEvent;
import health.medunited.nfcapp_android.activities.CardInsertionActivity;
import health.medunited.nfcapp_android.artemis.CardTerminalPublisher;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class CardPresentEventSubscriber {

    private static final Logger log = Logger.getLogger(CardAbsentEventSubscriber.class.getName());

    private final CardInsertionActivity context;

    public CardPresentEventSubscriber(CardInsertionActivity context) {
        this.context = context;
    }

    @Subscribe
    public void onCardPresentEvent(CardPresentEvent event) {
        context.setStatusText("Karte gefunden");
        try {
            CardTerminalPublisher.sendCardInsertedMessage(DeviceUtils.getDeviceId(context));
        } catch (MqttException e) {
            log.log(Level.SEVERE, "Error communicating with the server: ", e);
            context.setStatusText("Kann Karte nicht an Server senden");
        }

    }
}
