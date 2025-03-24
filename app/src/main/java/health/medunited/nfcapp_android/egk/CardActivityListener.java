package health.medunited.nfcapp_android.egk;

import androidx.annotation.NonNull;

public interface CardActivityListener {

    void onError(ErrorMessage message);

    void onProgress(ProgressMessage message);

    enum ErrorMessage {
        ERROR_READ_CARD("Fehler bei Karte lesen"),
        ERROR_SEND_CARD("Kann Karte nicht an Server senden"),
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
