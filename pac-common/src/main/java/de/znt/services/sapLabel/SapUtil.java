package de.znt.services.sapLabel;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.znt.pac.TiConfig;
import org.apache.commons.logging.Log;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

public class SapUtil {

    public static LinkedHashMap<String, String> buildSAPHeaders(Log logger) {
        LinkedHashMap<String, String> headers = new LinkedHashMap<>();
        String username = TiConfig.getSAPLabelUsername();
        String password = TiConfig.getSAPLabelPassword();

        if (username != null && !username.isEmpty() && password != null && !password.isEmpty()) {
            String credentials = username + ":" + password;
            String encodedCredentials = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
            headers.put("Authorization", "Basic " + encodedCredentials);
            if (logger != null) {
                logger.debug("SAP Basic Authentication configured");
            }
        } else {
            if (logger != null) {
                logger.warn("SAP username or password not configured");
            }
        }

        headers.put("X-REQUESTED-WITH", "X");
        headers.put("X-CSRF-Token", "Fetch");
        headers.put("Accept", "application/json");
        headers.put("cookie", "sap-usercontext=sap-client=930");

        return headers;
    }

    public static String extractSAPErrorMessage(Throwable throwable, Log logger) {
        if (throwable == null) {
            return "Unknown error";
        }

        // Traverse the cause chain to find the RestException with JSON
        Throwable cause = throwable;
        String jsonErrorMessage = null;

        while (cause != null) {
            String causeMessage = cause.getMessage();
            if (causeMessage != null && causeMessage.contains("{") && causeMessage.contains("error")) {
                jsonErrorMessage = causeMessage;
                break;
            }
            cause = cause.getCause();
        }

        if (jsonErrorMessage == null) {
            jsonErrorMessage = throwable.getMessage();
        }

        if (jsonErrorMessage == null || jsonErrorMessage.isEmpty()) {
            return "Unknown error";
        }

        try {
            // Try to extract JSON from the message if it contains both text and JSON
            String jsonPart = jsonErrorMessage;
            int jsonStartIndex = jsonErrorMessage.indexOf('{');
            if (jsonStartIndex > 0) {
                jsonPart = jsonErrorMessage.substring(jsonStartIndex);
            }

            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> errorResponse = mapper.readValue(jsonPart, Map.class);

            if (errorResponse.containsKey("error")) {
                Map<String, Object> errorObj = (Map<String, Object>) errorResponse.get("error");

                if (errorObj.containsKey("message")) {
                    Map<String, Object> messageObj = (Map<String, Object>) errorObj.get("message");
                    if (messageObj.containsKey("value")) {
                        return messageObj.get("value").toString();
                    }
                }

                if (errorObj.containsKey("code")) {
                    return "Code: " + errorObj.get("code").toString();
                }
            }

            return jsonErrorMessage;
        }
        catch (Exception e) {
            if (logger != null) {
                logger.warn("Failed to parse SAP error response as JSON, returning raw message", e);
            }
            return jsonErrorMessage;
        }
    }
}
