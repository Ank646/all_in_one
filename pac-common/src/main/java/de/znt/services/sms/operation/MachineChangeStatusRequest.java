package de.znt.services.sms.operation;

import com.fasterxml.jackson.annotation.JsonProperty;
import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

public class MachineChangeStatusRequest extends RestClientRequestBase {
    private static final Log _logger = LogFactory.getLog(MachineChangeStatusRequest.class);
    public static final String RESOURCE_PATH = "/machine";

    @JsonProperty("id")
    private String toolId;
    private String facility;
    private String sitecode;
    private String operator;
    private String state;
    private String type;

    public MachineChangeStatusRequest(String toolId) {
        this.toolId = toolId;
        setResourcePath(RESOURCE_PATH + "/" + toolId + "/change-status");
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public MachineChangeStatusRequest(String toolId, String type, String state) {
        this.toolId = toolId;
        this.type = type;
        this.state = state;
        setResourcePath(RESOURCE_PATH + "/" + toolId + "/change-status");
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public String getToolId() {
        return toolId;
    }

    public void setToolId(String toolId) {
        this.toolId = toolId;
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

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getType() {
        return type;
    }

    public void setType(String entityType) {
        this.type = entityType;
    }

    @Override
    public String getContent() {
        StringBuilder content = new StringBuilder();
        content.append("{");
        content.append("\"id\":\"").append(toolId).append("\"");
        content.append(", \"type\":\"").append(type).append("\"");
        content.append(", \"state\":\"").append(state).append("\"");

        if (operator != null && !operator.isEmpty()) {
            content.append(", \"opr\":\"").append(operator).append("\"");
        }

        if (facility != null && !facility.isEmpty()) {
            content.append(", \"FACILITY\":\"").append(facility).append("\"");
        }

        if (sitecode != null && !sitecode.isEmpty()) {
            content.append(", \"SITECODE\":\"").append(sitecode).append("\"");
        }

        content.append("}");
        return content.toString();
    }
}
