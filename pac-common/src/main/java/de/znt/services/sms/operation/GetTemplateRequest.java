package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

public class GetTemplateRequest extends RestClientRequestBase {

    private static final Log _logger = LogFactory.getLog(GetTemplateRequest.class);
    public static final String RESOURCE_PATH = "/template";

    private String lotId;
    private String templateId;
    private String templateRev;
    private String facility;
    private String sitecode;

    public GetTemplateRequest(String lotId, String templateId) {
        this.lotId = lotId;
        this.templateId = templateId;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH;
        setResourcePath(resourcePath);
    }

    public String getLotId() {
        return lotId;
    }

    public void setLotId(String lotId) {
        this.lotId = lotId;
    }

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public String getTemplateRev() {
        return templateRev;
    }

    public void setTemplateRev(String templateRev) {
        this.templateRev = templateRev;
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
        content.append("\"id\":\"").append(templateId).append("\"");

        if (templateRev != null && !templateRev.isEmpty()) {
            content.append(", \"rev\":\"").append(templateRev).append("\"");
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
