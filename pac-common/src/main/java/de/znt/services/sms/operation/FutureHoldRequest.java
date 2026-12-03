package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

public class FutureHoldRequest extends RestClientRequestBase {
    private static final Log _logger = LogFactory.getLog(DataUploadRequest.class);
    public static final String RESOURCE_PATH = "/lots";

    private String lotId;
    private String comment;
    private String notify;
    private String logpoint;
    private String operation;
    private String holdtype;
    private String holdvalue;
    private String oper;
    private String checkLotLp;

    public FutureHoldRequest(String lotId, String logpoint, String operation, String comment) {
        this.lotId = lotId;
        this.logpoint = logpoint;
        this.operation = operation;
        this.comment = comment;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotId + "/future_hold";
        setResourcePath(resourcePath);
    }

    @Override
    public String getContent() {
        StringBuilder content = new StringBuilder();
        content.append("{");
        content.append("\"comment\":\"").append(comment).append("\"");
        content.append(", \"notify\":\"").append(notify).append("\"");
        content.append(", \"opn\":\"").append(operation).append("\"");
        content.append(", \"logpt\":\"").append(logpoint).append("\"");
        content.append(", \"holdtype\":\"").append(holdtype).append("\"");
        content.append(", \"holdvalue\":\"").append(holdvalue).append("\"");
        content.append(", \"oper\":\"").append(oper).append("\"");
        content.append(", \"CHECK-LOT-LP\":\"").append(checkLotLp).append("\"");

        content.append("}");
        return content.toString();
    }

    public String getLotId() {
        return lotId;
    }

    public void setLotId(String lotId) {
        this.lotId = lotId;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getNotify() {
        return notify;
    }

    public void setNotify(String notify) {
        this.notify = notify;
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

    public String getHoldtype() {
        return holdtype;
    }

    public void setHoldtype(String holdtype) {
        this.holdtype = holdtype;
    }

    public String getHoldvalue() {
        return holdvalue;
    }

    public void setHoldvalue(String holdvalue) {
        this.holdvalue = holdvalue;
    }

    public String getCheckLotLp() {
        return checkLotLp;
    }

    public void setCheckLotLp(String checkLotLp) {
        this.checkLotLp = checkLotLp;
    }

    public String getOper() {
        return oper;
    }

    public void setOper(String oper) {
        this.oper = oper;
    }
}
