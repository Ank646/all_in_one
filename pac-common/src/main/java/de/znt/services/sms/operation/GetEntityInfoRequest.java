package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

public class GetEntityInfoRequest extends RestClientRequestBase {

    private static final Log _logger = LogFactory.getLog(GetEntityInfoRequest.class);
    public static final String RESOURCE_PATH = "/lots";

    private String lotId;
    private String facility;
    private String sitecode;
    private String entityId;
    private String entityType;

    public GetEntityInfoRequest(String lotId) {
        this.lotId = lotId;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public GetEntityInfoRequest(String lotId, String entityId, String entityType) {
        this.lotId = lotId;
        this.entityId = entityId;
        this.entityType = entityType;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotId + "/entityinfo";
        setResourcePath(resourcePath);
    }

    public String getLotId() {
        return lotId;
    }

    public void setLotId(String lotId) {
        this.lotId = lotId;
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

    public String getEntityId() {
        return entityId;
    }

    public void setEntityId(String entityId) {
        this.entityId = entityId;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    @Override
    public String getContent() {
        StringBuilder content = new StringBuilder();
        content.append("{");
        content.append("\"id\":\"").append(entityId).append("\"");
        content.append(", \"type\":\"").append(entityType).append("\"");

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
