package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

public class GetLotInfoRequest extends RestClientRequestBase {

    private static final Log _logger = LogFactory.getLog(GetLotInfoRequest.class);
    public static final String RESOURCE_PATH = "/lots";

    private String lotId;
    private String facility;

    public GetLotInfoRequest(String lotId) {
        this.lotId = lotId;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public GetLotInfoRequest(String lotId, String facility) {
        this.lotId = lotId;
        this.facility = facility;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotId + "/lotinfo";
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

    @Override
    public String getContent() {
        return "{\"facility\":\"" + facility + "\"}";
    }
}
