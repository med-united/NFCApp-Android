package health.medunited.nfcapp_android.activities.util

import android.app.Activity
import android.util.Log
import android.view.View
import android.widget.Button

import health.medunited.nfcapp_android.R

/**
 * Go back to previous activity, finish and remove this one.
 * Checks if 'back_button' is defined in layout.
 */
fun defaultBackButtonBehaviour(activity: Activity) {
    val backButton = activity.findViewById<Button>(R.id.back_button)
    backButton?.setOnClickListener { v: View? ->
        activity.finishAndRemoveTask()
    }
        ?: Log.w("Activity", "No 'back_button' defined. This is okay as long this was not intended.")
}