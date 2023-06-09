package health.medunited.nfcapp_android.egk;

import android.content.Context;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.greenrobot.eventbus.Subscribe;

import java.util.logging.Level;
import java.util.logging.Logger;

import de.gematik.ti.cardreader.provider.api.events.card.CardAbsentEvent;
import health.medunited.nfcapp_android.artemis.MQTTClient;
import health.medunited.nfcapp_android.util.DeviceUtils;

public class CardAbsentEventSubscriber {

    private static final Logger log = Logger.getLogger(CardAbsentEventSubscriber.class.getName());

    private final Context context;

    public CardAbsentEventSubscriber(Context context) {
        this.context = context;
    }

    @Subscribe
    public void onCardAbsentEvent(CardAbsentEvent event) {
        try {
            MQTTClient mqttClient = MQTTClient.getInstance();
            mqttClient.sendCardRemovedEvent(DeviceUtils.getDeviceId(context));
        } catch (MqttException e) {
            log.log(Level.SEVERE, "Error communicating with the server: ", e);
        }

    }
}
