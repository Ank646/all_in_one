package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;
import java.util.List;

public class UnlogRequest extends RestClientRequestBase {

    private static final Log _logger = LogFactory.getLog(UnlogRequest.class);
    public static final String RESOURCE_PATH = "/lots";

    private List<String> lotIdList;
    private String facility;
    private String sitecode;

    public UnlogRequest(List<String> lotIdList) {
        this.lotIdList = lotIdList;
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotIdList.get(0) + "/unlog";
        setResourcePath(resourcePath);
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

    public List<String> getLotIdList() {
        return lotIdList;
    }

    public void setLotIdList(List<String> lotIdList) {
        this.lotIdList = lotIdList;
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

        content.append("}");
        return content.toString();
    }
}
