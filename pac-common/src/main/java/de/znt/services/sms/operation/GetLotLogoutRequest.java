package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;
import java.util.HashMap;
import java.util.Map;

public class GetLotLogoutRequest extends RestClientRequestBase {

    private static final Log _logger = LogFactory.getLog(GetLotLogoutRequest.class);
    public static final String RESOURCE_PATH = "/lots";

    private String lotId;
    private String logpoint;
    private String operation;
    private String operator;
    private String toolId;
    private String facility;
    private String sitecode;
    private String slused;
    private String slpassed;
    private HashMap<String, String> lossDataMap;

    public GetLotLogoutRequest(String lotId, String logpoint, String operation) {
        this.lotId = lotId;
        this.logpoint = logpoint;
        this.operation = operation;
        setResourcePath(RESOURCE_PATH + "/" + lotId + "/logout");
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotId + "/logout";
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

    public String getToolId() {
        return toolId;
    }

    public void setToolId(String toolId) {
        this.toolId = toolId;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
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

    public String getSlused() {
        return slused;
    }

    public void setSlused(String slused) {
        this.slused = slused;
    }

    public String getSlpassed() {
        return slpassed;
    }

    public void setSlpassed(String slpassed) {
        this.slpassed = slpassed;
    }

    public HashMap<String, String> getLossDataMap() {
        return lossDataMap;
    }

    public void setLossDataMap(HashMap<String, String> lossDataMap) {
        this.lossDataMap = lossDataMap;
    }

    @Override
    public String toString()
    {
        return super.toString() + "{" +
                "lot='" + lotId + '\'' +
                ", logpt='" + logpoint + '\'' +
                ", opn=" + operation + '\'' +
                ", opr=" + operator + '\'' +
                ", eq=" + toolId +
                '}';
    }

    @Override
    public String getContent() {
        StringBuilder content = new StringBuilder();
        content.append("{");
        content.append("\"lot\":\"").append(lotId).append("\"");
        content.append(", \"logpt\":\"").append(logpoint).append("\"");
        content.append(", \"opn\":\"").append(operation).append("\"");

        if (operator != null && !operator.isEmpty()) {
            content.append(", \"opr\":\"").append(operator).append("\"");
        }
        if (toolId != null && !toolId.isEmpty()) {
            content.append(", \"eq\":\"").append(toolId).append("\"");
        }

        if (facility != null && !facility.isEmpty()) {
            content.append(", \"FACILITY\":\"").append(facility).append("\"");
        }

        if (sitecode != null && !sitecode.isEmpty()) {
            content.append(", \"SITECODE\":\"").append(sitecode).append("\"");
        }

        if (slused != null && !slused.isEmpty()) {
            content.append(", \"slused\":\"").append(slused).append("\"");
        }

        if (slpassed != null && !slpassed.isEmpty()) {
            content.append(", \"slpassed\":\"").append(slpassed).append("\"");
        }

        if (lossDataMap != null && !lossDataMap.isEmpty()) {
            for (Map.Entry<String, String> entry : lossDataMap.entrySet()) {
                content.append(", \"").append(entry.getKey()).append("\":\"").append(entry.getValue()).append("\"");
            }
        }

        content.append("}");
        return content.toString();
    }
}
