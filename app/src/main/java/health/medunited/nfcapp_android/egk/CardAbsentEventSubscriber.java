package health.medunited.nfcapp_android.egk;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.greenrobot.eventbus.Subscribe;

import de.gematik.ti.cardreader.provider.api.events.card.CardAbsentEvent;

public class CardAbsentEventSubscriber {

    @Subscribe
    public void onCardAbsentEvent(CardAbsentEvent event) {
        System.out.println("CARD REMOVED");
    }
}
