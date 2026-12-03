package de.znt.services.sms.operation;

import com.fasterxml.jackson.annotation.JsonAnySetter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Response from resolve kparm query.
 * Handles dynamic keys: parmcode.{KPARM}, parmerr.{KPARM}, parm.{KPARM}.{count}
 */
public class ResolveKparmResponse extends SmsResponseBase {

    private String item;
    private String type;
    private String logpt;
    private String opn;

    // Captures all dynamic keys
    private Map<String, String> dynamicProperties = new HashMap<>();

    // List of unique KPARM keys found (e.g., K1030, K1045)
    private List<String> kparmKeys = new ArrayList<>();

    public String getItem() {
        return item;
    }

    public void setItem(String item) {
        this.item = item;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getLogpt() {
        return logpt;
    }

    public void setLogpt(String logpt) {
        this.logpt = logpt;
    }

    public String getOpn() {
        return opn;
    }

    public void setOpn(String opn) {
        this.opn = opn;
    }

    @JsonAnySetter
    public void setDynamicProperty(String key, String value) {
        dynamicProperties.put(key, value);

        // Extract and track unique KPARM keys
        String kparmKey = extractKparmKey(key);
        if (kparmKey != null && !kparmKeys.contains(kparmKey)) {
            kparmKeys.add(kparmKey);
        }
    }

    private String extractKparmKey(String key) {
        if (key.startsWith("parmcode.")) {
            return key.substring(9);  // "parmcode.K1030" -> "K1030"
        } else if (key.startsWith("parmerr.")) {
            return key.substring(8);  // "parmerr.K1030" -> "K1030"
        } else if (key.startsWith("parm.")) {
            // "parm.K1030.1" -> "K1030"
            String remainder = key.substring(5);
            int dotIndex = remainder.indexOf('.');
            return dotIndex > 0 ? remainder.substring(0, dotIndex) : remainder;
        }
        return null;
    }

    public Map<String, String> getDynamicProperties() {
        return dynamicProperties;
    }

    /**
     * Gets the list of unique KPARM keys found in the response.
     * @return list of KPARM keys (e.g., ["K1030", "K1045"])
     */
    public List<String> getKparmKeys() {
        return kparmKeys;
    }

    // Helper methods to access by KPARM key

    /**
     * Gets the parmcode for a KPARM key.
     * @param key the KPARM key (e.g., "K1030")
     * @return the parmcode value
     */
    public String getParmcode(String key) {
        return dynamicProperties.get("parmcode." + key);
    }

    /**
     * Gets the parmerr for a KPARM key.
     * @param key the KPARM key (e.g., "K1030")
     * @return the parmerr value
     */
    public String getParmerr(String key) {
        return dynamicProperties.get("parmerr." + key);
    }

    /**
     * Gets a single parm value by full key (e.g., "K1030.1").
     * @param key the full key including index
     * @return the parm value
     */
    public String getParm(String key) {
        return dynamicProperties.get("parm." + key);
    }

    /**
     * Gets all parm values for a KPARM key.
     * Handles dynamic count: parm.K1030.1, parm.K1030.2, etc.
     * @param key the KPARM key (e.g., "K1030")
     * @return list of parm values in order
     */
    public List<String> getParms(String key) {
        List<String> parms = new ArrayList<>();
        String prefix = "parm." + key + ".";

        int index = 1;
        while (true) {
            String value = dynamicProperties.get(prefix + index);
            if (value == null) {
                break;
            }
            parms.add(value);
            index++;
        }
        return parms;
    }
}
