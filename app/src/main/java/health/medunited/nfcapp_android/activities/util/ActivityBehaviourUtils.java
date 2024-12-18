package health.medunited.nfcapp_android.activities.util;

import android.app.Activity;
import android.util.Log;
import android.widget.Button;

import health.medunited.nfcapp_android.R;

public class ActivityBehaviourUtils {

    // hide constructor to prevent creation of instances
    private ActivityBehaviourUtils() {
    }


    /**
     * Go back to previous activity, finish and remove this one.
     * Checks if 'back_button' is defined in layout.
     */
    public static void defaultBackButtonBehaviour(Activity activity) {
        Button backButton = activity.findViewById(R.id.back_button);
        if (backButton != null) {
            backButton.setOnClickListener(v -> {
                activity.finishAndRemoveTask();
            });
        } else {
            Log.w("Activity", "No 'back_button' defined. This is okay as long this was not intended.");
        }
    }
}
