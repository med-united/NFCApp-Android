package health.medunited.nfcapp_android.artemis;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MessageEnvelope {
    private final Map<String, String> commandResponseMap = new HashMap<>();

    public MessageEnvelope() {
        initializeCommandResponseMap();
    }

    private void initializeCommandResponseMap() {
        for (CommandMapping command : CommandMapping.values()) {
            commandResponseMap.put(command.getHexValue(), null);
        }
    }

    public void setResponseForCommand(String command, String response) {
        commandResponseMap.put(command, response);
    }

    public String getResponseForCommand(String command) {
        return commandResponseMap.get(command);
    }

    public void printCommandResponseMap() {
        commandResponseMap.forEach((command, response) -> {
            System.out.println("Command: " + command + ", Response: " + response);
        });
    }

    public List<String> getAllCommands() {
        return new ArrayList<>(commandResponseMap.keySet());
    }

    public enum CommandMapping {
        SELECT_ROOT("6B00020A2E000000000700A40404000000"),
        READ_EF_ATR("6B00020A2F000000000700B09D00000000"),
        READ_MF_EF_VERSION_2("6B00020A30000000000700B09100000000"),
        READ_EF_GDO("6B00020A31000000000700B08200000000"),
        SELECT_DF_ESIGN("6B00020A32000000000F00A4040C0AA000000167455349474E"),
        READ_EF_C_CH_AUT_R2048("6B00020A33000000000700B08100000000"),
        READ_EF_C_CH_ENC_R2048("6B00020A34000000000700B08200000000");

        private final String hexValue;

        CommandMapping(String hexValue) {
            this.hexValue = hexValue;
        }

        public String getHexValue() {
            return hexValue;
        }
    }

}

