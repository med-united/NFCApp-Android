package health.medunited.nfcapp_android.egk;

import androidx.annotation.NonNull;

public interface CardActivityListener {

    void onError(ErrorMessage message);

    void onProgress(ProgressMessage message);

    enum ErrorMessage {
        FAILED_TO_REGISTER_DEVICE("Fehler bei Gerät anmelden"),
        ERROR_READ_CARD("Fehler bei Karte lesen"),
        ERROR_SEND_CARD("Kann Karte nicht an Server senden"),
        ERROR_SERVER_CONNECTION(        "Fehler mit Serververbindung"),
        RECEIVE_TASK_LIST_ERROR("Störung beim Lesen der Daten vom Server."),
        READ_PRESCRIPTIONS_FAILED("Es ist ein Fehler beim Abrufen der Rezepte aufgetreten."),
        GENERIC_ERROR("Es ist ein Fehler aufgetreten. Bitte nochmals versuchen"),
        WRONG_PIN("Falsche PIN"),
        ERROR_ENCRYPTION("Verschlüsselung fehlgeschlagen"),
        CARD_NOT_READABLE("Karte nicht lesbar");

        private final String description;

        ErrorMessage(String description) {
            this.description = description;
        }

        @NonNull
        @Override
        public String toString() {
            return description;
        }
    }

    enum ProgressMessage {

        SUBSCRIBED("Für Nachrichten angemeldet"),
        DEVICE_REGISTERED("Neues Gerät angemeldet"),
        CARD_REMOVED("Karte wurde entfernt"),
        CARD_FOUND("Karte gefunden"),
        ENCRYPTION_ACTIVATED("Verschlüsselung aktiviert");

        private final String description;

        ProgressMessage(String description) {
            this.description = description;
        }

        @NonNull
        @Override
        public String toString() {
            return description;
        }
    }
}
