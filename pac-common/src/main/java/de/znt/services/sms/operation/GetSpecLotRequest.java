package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

public class GetSpecLotRequest extends RestClientRequestBase {

    private static final Log _logger = LogFactory.getLog(GetSpecLotRequest.class);
    public static final String RESOURCE_PATH = "/lots";

    private String lotId;
    private String logpoint;
    private String operation;
    private String kof;

    public GetSpecLotRequest(String lotId, String logpoint, String operation) {
        this.lotId = lotId;
        this.logpoint = logpoint;
        this.operation = operation;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotId + "/speclot";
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

    public String getKof() {
        return kof;
    }

    public void setKof(String kof) {
        this.kof = kof;
    }

    @Override
    public String getContent() {
        StringBuilder content = new StringBuilder();
        content.append("{");
        content.append("\"logpt\":\"").append(logpoint).append("\"");
        content.append(", \"opn\":\"").append(operation).append("\"");
        content.append(", \"lot\":\"").append(lotId).append("\"");

        if (kof != null && !kof.isEmpty()) {
            content.append(", \"kof\":\"").append(kof).append("\"");
        }

        content.append("}");
        return content.toString();
    }
}
