package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

public class LotHoldRequest extends RestClientRequestBase {
    private static final Log _logger = LogFactory.getLog(LotHoldRequest.class);
    public static final String RESOURCE_PATH = "/lots";

    private String lotId;
    private String operator;
    private String comment;
    private String mreason;
    private String mfg;
    private String facility;
    private String sitecode;

    public LotHoldRequest(String lotId, String comment) {
        this.lotId = lotId;
        this.comment = comment;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotId + "/W17";
        setResourcePath(resourcePath);
    }

    public String getLotId() {
        return lotId;
    }

    public void setLotId(String lotId) {
        this.lotId = lotId;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getMreason() {
        return mreason;
    }

    public void setMreason(String mreason) {
        this.mreason = mreason;
    }

    public String getMfg() {
        return mfg;
    }

    public void setMfg(String mfg) {
        this.mfg = mfg;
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
        content.append("\"lot\":\"").append(lotId).append("\"");
        content.append(", \"comment\":\"").append(comment).append("\"");

        if (facility != null && !facility.isEmpty()) {
            content.append(", \"FACILITY\":\"").append(facility).append("\"");
        }

        if (operator != null && !operator.isEmpty()) {
            content.append(", \"oper\":\"").append(operator).append("\"");
        }

        if (mfg != null && !mfg.isEmpty()) {
            content.append(", \"mfg\":\"").append(mfg).append("\"");
        }

        if (mreason != null && !mreason.isEmpty()) {
            content.append(", \"mreason\":\"").append(mreason).append("\"");
        }

        if (sitecode != null && !sitecode.isEmpty()) {
            content.append(", \"SITECODE\":\"").append(sitecode).append("\"");
        }

        content.append("}");
        return content.toString();
    }
}
