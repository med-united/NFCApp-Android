package health.medunited.nfcapp_android.egk;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.greenrobot.eventbus.Subscribe;

import java.util.logging.Level;
import java.util.logging.Logger;

import de.gematik.ti.cardreader.provider.api.events.card.CardPresentEvent;
import health.medunited.nfcapp_android.activities.CardInsertionActivity;
import health.medunited.nfcapp_android.artemis.MQTTClient;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class CardPresentEventSubscriber {

    private static final Logger log = Logger.getLogger(CardAbsentEventSubscriber.class.getName());

    private final CardInsertionActivity context;

    private final String canNumber;

    public CardPresentEventSubscriber(CardInsertionActivity context, String canNumber) {
        this.context = context;
        this.canNumber = canNumber;
    }

    @Subscribe
    public void onCardPresentEvent(CardPresentEvent event) {
        context.setStatusText("Karte gefunden");
        try {
            MQTTClient mqttClient = MQTTClient.getInstance();
            mqttClient.sendCardInsertedMessage(DeviceUtils.getDeviceId(context), canNumber);
        } catch (MqttException e) {
            log.log(Level.SEVERE, "Error communicating with the server: ", e);
            context.setStatusText("Kann Karte nicht an Server senden");
        }

    }
}
