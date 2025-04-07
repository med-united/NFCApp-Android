package health.medunited.nfcapp_android

import android.annotation.SuppressLint
import android.app.Application
import android.os.Build
import android.provider.Settings
import android.util.Log
import health.medunited.nfcapp_android.exception.GlobalExceptionHandler
import org.greenrobot.eventbus.EventBus
import org.slf4j.impl.HandroidLoggerAdapter

private const val DEMO_PHONE_NUMBER: String = "+4917139200023"

class NFCApp : Application() {

    var cardAccessNumber: String? = null
    var phoneNumber: String? = null
    var smsCode: String? = null
    var useTestEnvironment = false

    /**
     * A 64-bit number (expressed as a hexadecimal string), unique to each combination of
     * app-signing key, user, and device.
     *
     * Initialized onCreate().
     */
    private lateinit var androidId: String

    @SuppressLint("HardwareIds")
    override fun onCreate() {
        super.onCreate()

        HandroidLoggerAdapter.DEBUG = BuildConfig.DEBUG
        HandroidLoggerAdapter.ANDROID_API_LEVEL = Build.VERSION.SDK_INT
        HandroidLoggerAdapter.APP_NAME = "NFCApp"

        Thread.setDefaultUncaughtExceptionHandler(GlobalExceptionHandler())

        val eventBusIndex = NFCAppEventBusIndex()
        EventBus.builder().addIndex(eventBusIndex).installDefaultEventBus()

        androidId = Settings.Secure.getString(this.contentResolver, Settings.Secure.ANDROID_ID)

        Log.d("App", "andoidId:$androidId")
    }

    fun isDemoMode(): Boolean {
        return phoneNumber?.equals(DEMO_PHONE_NUMBER) ?: false
    }

    fun getAndroidId(): String {
        return androidId
    }
}