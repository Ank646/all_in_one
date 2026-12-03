package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;
import java.util.ArrayList;
import java.util.List;

/**
 * Request for resolving kparm values.
 * Supports dynamic kparm.{count} keys.
 */
public class ResolveKparmRequest extends RestClientRequestBase {
    private static final Log _logger = LogFactory.getLog(ResolveKparmRequest.class);
    public static final String RESOURCE_PATH = "/lots";

    private String lotId;
    private String item;
    private String type;
    private String logpt;
    private String opn;

    // List of kparm values (will be serialized as kparm.1, kparm.2, etc.)
    private List<String> kparmList = new ArrayList<>();

    public ResolveKparmRequest() {
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public ResolveKparmRequest(String lotId, String item, String type) {
        this.lotId = lotId;
        this.item = item;
        this.type = type;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public ResolveKparmRequest(String lotId, String item, String type, String kparm) {
        this.lotId = lotId;
        this.item = item;
        this.type = type;
        addKparm(kparm);
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotId + "/resolvekparm";
        setResourcePath(resourcePath);
    }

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

    public String getLotId() {
        return lotId;
    }

    public void setLotId(String lotId) {
        this.lotId = lotId;
    }

    /**
     * Adds a kparm value to the list.
     * @param kparm the kparm value (e.g., "1030")
     */
    public void addKparm(String kparm) {
        kparmList.add(kparm);
    }

    /**
     * Sets all kparm values from a list.
     * @param kparms list of kparm values
     */
    public void setKparmList(List<String> kparms) {
        this.kparmList = new ArrayList<>(kparms);
    }

    /**
     * Gets the list of kparm values.
     * @return list of kparm values
     */
    public List<String> getKparmList() {
        return kparmList;
    }

    @Override
    public String getContent() {
        StringBuilder content = new StringBuilder();
        content.append("{");
        content.append("\"item\":\"").append(item).append("\"");
        content.append(", \"type\":\"").append(type).append("\"");

        if (logpt != null && !logpt.isEmpty()) {
            content.append(", \"logpt\":\"").append(logpt).append("\"");
        }

        if (opn != null && !opn.isEmpty()) {
            content.append(", \"opn\":\"").append(opn).append("\"");
        }

        // Add dynamic kparm.{count} keys (strip "K" prefix if present)
        for (int i = 0; i < kparmList.size(); i++) {
            String kparm = kparmList.get(i);
            // Strip "K" prefix if present (e.g., "K1030" -> "1030")
            if (kparm.startsWith("K")) {
                kparm = kparm.substring(1);
            }
            content.append(", \"kparm.").append(i + 1).append("\":\"").append(kparm).append("\"");
        }

        content.append("}");
        return content.toString();
    }

    @Override
    public String toString() {
        return "ResolveKparmRequest{" +
                "item='" + item + '\'' +
                ", type='" + type + '\'' +
                ", logpt='" + logpt + '\'' +
                ", opn='" + opn + '\'' +
                ", kparmList=" + kparmList +
                '}';
    }
}
