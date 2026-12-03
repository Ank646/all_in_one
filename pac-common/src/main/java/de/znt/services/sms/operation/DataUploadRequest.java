package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;
import java.util.HashMap;
import java.util.Map;

public class DataUploadRequest extends RestClientRequestBase {
    private static final Log _logger = LogFactory.getLog(DataUploadRequest.class);
    public static final String RESOURCE_PATH = "/lots";

    private String lotId;
    private String logpoint;
    private String operation;
    private String operator;
    private String eq;
    private String facility;
    private String sitecode;
    private HashMap<String, String> dataMap;

    public DataUploadRequest(String lotId, String logpoint, String operation, HashMap<String, String> dataMap) {
        this.lotId = lotId;
        this.logpoint = logpoint;
        this.operation = operation;
        this.dataMap = dataMap;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotId + "/data-upload";
        setResourcePath(resourcePath);
    }

    public String getLotId() {
        return lotId;
    }

    public void setLotId(String lotId) {
        this.lotId = lotId;
    }

    public String getLogpoint() {
        return logpoint;
    }

    public void setLogpoint(String logpoint) {
        this.logpoint = logpoint;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getEq() {
        return eq;
    }

    public void setEq(String eq) {
        this.eq = eq;
    }

    public String getFacility() {
        return facility;
    }

    public void setFacility(String facility) {
        this.facility = facility;
    }

    public String getSitecode() {
        return sitecode;
    }

    public void setSitecode(String sitecode) {
        this.sitecode = sitecode;
    }

    public HashMap<String, String> getDataMap() {
        return dataMap;
    }

    public void setDataMap(HashMap<String, String> dataMap) {
        this.dataMap = dataMap;
    }

    @Override
    public String getContent() {
        StringBuilder content = new StringBuilder();
        content.append("{");
        content.append("\"lot\":\"").append(lotId).append("\"");
        content.append(", \"opn\":\"").append(operation).append("\"");
        content.append(", \"logpt\":\"").append(logpoint).append("\"");

        if (operator != null && !operator.isEmpty()) {
            content.append(", \"opr\":\"").append(operator).append("\"");
        }

        if (eq != null && !eq.isEmpty()) {
            content.append(", \"eq\":\"").append(eq).append("\"");
        }

        if (facility != null && !facility.isEmpty()) {
            content.append(", \"FACILITY\":\"").append(facility).append("\"");
        }

        if (sitecode != null && !sitecode.isEmpty()) {
            content.append(", \"SITECODE\":\"").append(sitecode).append("\"");
        }

        if (dataMap != null && !dataMap.isEmpty()) {
            for (Map.Entry<String, String> entry : dataMap.entrySet()) {
                content.append(", \"").append(entry.getKey()).append("\":\"").append(entry.getValue()).append("\"");
            }
        }

        content.append("}");
        return content.toString();
    }
}
