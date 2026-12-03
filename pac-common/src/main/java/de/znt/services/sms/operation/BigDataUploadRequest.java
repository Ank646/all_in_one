package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

public class BigDataUploadRequest extends RestClientRequestBase {
    private static final Log _logger = LogFactory.getLog(BigDataUploadRequest.class);
    public static final String RESOURCE_PATH = "/lots";

    private String lotId;
    private String logpoint;
    private String operation;
    private String operator;
    private String eq;
    private String facility;
    private String sitecode;
    private String dataFilePath;

    public BigDataUploadRequest(String lotId, String logpoint, String operation, String dataFilePath) {
        this.lotId = lotId;
        this.logpoint = logpoint;
        this.operation = operation;
        this.dataFilePath = dataFilePath;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotId + "/bigdataupload";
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

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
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

    public String getDataFilePath() {
        return dataFilePath;
    }

    public void setDataFilePath(String dataFilePath) {
        this.dataFilePath = dataFilePath;
    }

    public String getSitecode() {
        return sitecode;
    }

    public void setSitecode(String sitecode) {
        this.sitecode = sitecode;
    }

    @Override
    public String getContent() {
        StringBuilder content = new StringBuilder();
        content.append("{");
        content.append("\"logpt\":\"").append(logpoint).append("\"");
        content.append(", \"opn\":\"").append(operation).append("\"");
        content.append(", \"file\":\"").append(dataFilePath).append("\"");

        if (lotId != null && !lotId.isEmpty()) {
            content.append(", \"lot\":\"").append(lotId).append("\"");
        }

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
