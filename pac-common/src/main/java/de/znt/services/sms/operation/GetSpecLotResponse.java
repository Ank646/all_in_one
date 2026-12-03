package de.znt.services.sms.operation;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Response from spec lot query.
 * Contains lot and spec lot information with dynamic attributes.
 * Handles dynamic keys like attr.K1030, desc.K1030, parm.K1030.1
 */
public class GetSpecLotResponse extends SmsResponseBase {

    private String lot;
    private String speclot;

    // Captures all dynamic keys: attr.*, desc.*, parm.*
    private Map<String, String> dynamicProperties = new HashMap<>();

    private List<String> kparm = new ArrayList<>();

    public String getLot() {
        return lot;
    }

    public void setLot(String lot) {
        this.lot = lot;
    }

    public String getSpeclot() {
        return speclot;
    }

    public void setSpeclot(String speclot) {
        this.speclot = speclot;
    }

    @JsonAnySetter
    public void setDynamicProperty(String key, String value) {
        dynamicProperties.put(key, value);

        // Extract and track unique attribute keys
        String attrKey = extractKparm(key);
        if (attrKey != null && !kparm.contains(attrKey)) {
            kparm.add(attrKey);
        }
    }

    private String extractKparm(String key) {
        if (key.startsWith("attr.")) {
            return key.substring(5);
        } else if (key.startsWith("desc.")) {
            return key.substring(5);
        } else if (key.startsWith("parm.")) {
            // parm.K1030.1 -> extract K1030
            String remainder = key.substring(5);
            int dotIndex = remainder.indexOf('.');
            return dotIndex > 0 ? remainder.substring(0, dotIndex) : remainder;
        }
        return null;
    }

    public Map<String, String> getDynamicProperties() {
        return dynamicProperties;
    }

    public List<String> getKparm() {
        return kparm;
    }

    // Helper methods to access by prefix
    public String getAttribute(String key) {
        return dynamicProperties.get("attr." + key);
    }

    public String getDescription(String key) {
        return dynamicProperties.get("desc." + key);
    }

    /**
     * Gets a single parameter value by full key (e.g., "K1030.1").
     */
    public String getParameter(String key) {
        return dynamicProperties.get("parm." + key);
    }

    /**
     * Gets all parameter values for a given key (e.g., "K1030").
     * Handles dynamic count suffix: parm.K1030.1, parm.K1030.2, etc.
     * @param key the attribute key (e.g., "K1030")
     * @return list of parameter values in order
     */
    public List<String> getParameters(String key) {
        List<String> params = new ArrayList<>();
        String prefix = "parm." + key + ".";

        int index = 1;
        while (true) {
            String value = dynamicProperties.get(prefix + index);
            if (value == null) {
                break;
            }
            params.add(value);
            index++;
        }
        return params;
    }
}
