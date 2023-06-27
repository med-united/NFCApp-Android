package health.medunited.nfcapp_android.exception;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;

import java.util.logging.Level;
import java.util.logging.Logger;

import health.medunited.nfcapp_android.egk.CardAbsentEventSubscriber;

public class GlobalExceptionHandler implements Thread.UncaughtExceptionHandler {

    private static final Logger log = Logger.getLogger(GlobalExceptionHandler.class.getName());

    private Thread.UncaughtExceptionHandler defaultExceptionHandler;

    private Context context;

    public GlobalExceptionHandler(Context context) {
        this.context = context;
        defaultExceptionHandler = Thread.getDefaultUncaughtExceptionHandler();
    }

    @Override
    public void uncaughtException(Thread thread, Throwable throwable) {
        // Handle the exception here, for example, log the exception or perform any necessary actions
        log.log(Level.SEVERE, "Uncaught exception: " + throwable.getMessage());

        showExceptionDialog(throwable);

        // Let the default exception handler handle the exception
        if (defaultExceptionHandler != null) {
            defaultExceptionHandler.uncaughtException(thread, throwable);
        }
    }

    private void showExceptionDialog(Throwable throwable) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Error")
                .setMessage(throwable.getMessage())
                .setCancelable(true)
                .show();
    }
}
