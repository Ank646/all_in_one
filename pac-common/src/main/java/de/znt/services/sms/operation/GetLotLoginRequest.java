package de.znt.services.sms.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

public class GetLotLoginRequest extends RestClientRequestBase {

    private static final Log _logger = LogFactory.getLog(GetLotLoginRequest.class);
    public static final String RESOURCE_PATH = "/lots";

    private String lotId;
    private String logpoint;
    private String operation;

    //Optional params
    private String operator;
    private String shf;
    private String toolId;
    private String dt;
    private String pindex;

    public GetLotLoginRequest(String lotId, String logpoint, String operation) {
        this.lotId = lotId;
        this.logpoint = logpoint;
        this.operation = operation;
        setResourcePath(RESOURCE_PATH + "/" + lotId + "/login");
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath() {
        String resourcePath = RESOURCE_PATH + "/" + lotId + "/login";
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

    public String getToolId() {
        return toolId;
    }

    public void setToolId(String toolId) {
        this.toolId = toolId;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getShf() {
        return shf;
    }

    public void setShf(String shf) {
        this.shf = shf;
    }

    public String getDt() {
        return dt;
    }

    public void setDt(String dt) {
        this.dt = dt;
    }

    public String getPindex() {
        return pindex;
    }

    public void setPindex(String pindex) {
        this.pindex = pindex;
    }

    @Override
    public String toString()
    {
        return super.toString() + "{" +
                "lot='" + lotId + '\'' +
                ", logpt='" + logpoint + '\'' +
                ", opn=" + operation + '\'' +
                ", opr=" + operator + '\'' +
                ", eq=" + toolId +
                '}';
    }

    @Override
    public String getContent() {
        StringBuilder content = new StringBuilder();
        content.append("{");
        content.append("\"logpt\":\"").append(logpoint).append("\"");
        content.append(", \"opn\":\"").append(operation).append("\"");

        if (operator != null && !operator.isEmpty()) {
            content.append(", \"opr\":\"").append(operator).append("\"");
        }
        if (toolId != null && !toolId.isEmpty()) {
            content.append(", \"eq\":\"").append(toolId).append("\"");
        }
        if (shf != null && !shf.isEmpty()) {
            content.append(", \"shf\":\"").append(shf).append("\"");
        }
        if (dt != null && !dt.isEmpty()) {
            content.append(", \"dt\":\"").append(dt).append("\"");
        }
        if (pindex != null && !pindex.isEmpty()) {
            content.append(", \"pindex\":\"").append(pindex).append("\"");
        }

        content.append("}");
        return content.toString();
    }
}
