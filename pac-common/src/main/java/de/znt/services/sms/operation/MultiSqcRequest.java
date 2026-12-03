package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;
import java.util.List;

public class MultiSqcRequest extends RestClientRequestBase {
    private static final Log _logger = LogFactory.getLog(MultiSqcRequest.class);
    public static final String RESOURCE_PATH = "/lots";

    private List<String> lotIdList;
    private String logpoint;
    private String operation;
    private String facility;
    private String sitecode;

    public MultiSqcRequest(String operation, String logpoint, List<String> lotIdList) {
        this.operation = operation;
        this.logpoint = logpoint;
        this.lotIdList = lotIdList;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotIdList.get(0) + "/multisqc";
        setResourcePath(resourcePath);
    }

    public List<String> getLotIdList() {
        return lotIdList;
    }

    public void setLotIdList(List<String> lotIdList) {
        this.lotIdList = lotIdList;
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

    @Override
    public String getContent() {
        StringBuilder content = new StringBuilder();
        content.append("{");
        if (facility != null && !facility.isEmpty()) {
            content.append("\"FACILITY\":\"").append(facility).append("\"");
        }

        if (sitecode != null && !sitecode.isEmpty()) {
            content.append(", \"SITECODE\":\"").append(sitecode).append("\"");
        }
        for (int i = 1 ; i <= lotIdList.size() ; i++){
            content.append(", \"lot.").append(i).append("\":\"").append(lotIdList.get(i-1)).append("\"");
        }

        content.append(", \"logpt\":\"").append(logpoint).append("\"");
        content.append(", \"opn\":\"").append(operation).append("\"");

        content.append("}");
        return content.toString();
    }
}
