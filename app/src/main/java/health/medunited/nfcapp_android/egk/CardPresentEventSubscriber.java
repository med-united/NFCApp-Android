package health.medunited.nfcapp_android.egk;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.greenrobot.eventbus.Subscribe;

import de.gematik.ti.cardreader.provider.api.events.card.CardPresentEvent;

public class CardPresentEventSubscriber {

    @Subscribe
    public void onCardPresentEvent(CardPresentEvent event) {
        System.out.println("NEW CARD");
    }
}
