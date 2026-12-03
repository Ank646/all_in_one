package de.znt.services.sms.operation;

import de.znt.pac.TiConfig;
import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

public class GetEquipmentStatusRequest extends RestClientRequestBase {
    private static final Log _logger = LogFactory.getLog(GetEquipmentStatusRequest.class);
    public static final String RESOURCE_PATH = "/machine";

    public GetEquipmentStatusRequest() {
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + TiConfig.getPacService() + "/status";
        setResourcePath(resourcePath);
    }
}
