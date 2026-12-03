package de.znt.services.sms.operation;

import com.fasterxml.jackson.annotation.JsonAnySetter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Response from unlog operation.
 * Handles dynamic keys: lot.{index}, smscode.{index}, smserr.{index}
 * where index is 0-based and depends on the number of lots in the request.
 */
public class UnlogResponse extends SmsResponseBase {

    private String xnum;
    private String type;

    // Captures all dynamic keys
    private Map<String, String> dynamicProperties = new HashMap<>();

    // List of lot indices found (0, 1, 2, ...)
    private List<Integer> lotIndices = new ArrayList<>();

    public String getXnum() {
        return xnum;
    }

    public void setXnum(String xnum) {
        this.xnum = xnum;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    @JsonAnySetter
    public void setDynamicProperty(String key, String value) {
        dynamicProperties.put(key, value);

        // Extract and track lot indices
        Integer index = extractLotIndex(key);
        if (index != null && !lotIndices.contains(index)) {
            lotIndices.add(index);
        }
    }

    private Integer extractLotIndex(String key) {
        String prefix = null;
        if (key.startsWith("lot.")) {
            prefix = "lot.";
        } else if (key.startsWith("smscode.")) {
            prefix = "smscode.";
        } else if (key.startsWith("smserr.")) {
            prefix = "smserr.";
        }

        if (prefix != null) {
            try {
                return Integer.parseInt(key.substring(prefix.length()));
            } catch (NumberFormatException e) {
                // Ignore if not a valid number
            }
        }
        return null;
    }

    public Map<String, String> getDynamicProperties() {
        return dynamicProperties;
    }

    /**
     * Gets the list of lot indices found in the response.
     * @return list of indices (e.g., [0, 1, 2])
     */
    public List<Integer> getLotIndices() {
        return lotIndices;
    }

    /**
     * Gets the lot ID for a given index.
     * @param index 0-based index
     * @return the lot ID
     */
    public String getLot(int index) {
        return dynamicProperties.get("lot." + index);
    }

    /**
     * Gets the smscode for a given index.
     * @param index 0-based index
     * @return the smscode value
     */
    public String getSmscodeForLot(int index) {
        return dynamicProperties.get("smscode." + index);
    }

    /**
     * Gets the smserr for a given index.
     * @param index 0-based index
     * @return the smserr value
     */
    public String getSmserrForLot(int index) {
        return dynamicProperties.get("smserr." + index);
    }

    /**
     * Gets all lot results as a list of UnlogLotResult objects.
     * @return list of lot results
     */
    public List<UnlogLotResult> getLotResults() {
        List<UnlogLotResult> results = new ArrayList<>();
        for (Integer index : lotIndices) {
            UnlogLotResult result = new UnlogLotResult();
            result.setIndex(index);
            result.setLot(getLot(index));
            result.setSmscode(getSmscodeForLot(index));
            result.setSmserr(getSmserrForLot(index));
            results.add(result);
        }
        return results;
    }

    /**
     * Inner class to hold lot result data.
     */
    public static class UnlogLotResult {
        private int index;
        private String lot;
        private String smscode;
        private String smserr;

        public int getIndex() {
            return index;
        }

        public void setIndex(int index) {
            this.index = index;
        }

        public String getLot() {
            return lot;
        }

        public void setLot(String lot) {
            this.lot = lot;
        }

        public String getSmscode() {
            return smscode;
        }

        public void setSmscode(String smscode) {
            this.smscode = smscode;
        }

        public String getSmserr() {
            return smserr;
        }

        public void setSmserr(String smserr) {
            this.smserr = smserr;
        }

        @Override
        public String toString() {
            return "UnlogLotResult{" +
                    "index=" + index +
                    ", lot='" + lot + '\'' +
                    ", smscode='" + smscode + '\'' +
                    ", smserr='" + smserr + '\'' +
                    '}';
        }
    }
}
