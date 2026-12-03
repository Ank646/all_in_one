package de.znt.services.sms;

import de.znt.services.base.ServiceException;

/**
 * Exception thrown when Factory API operations fail.
 * Provides context about the operation that failed and the underlying cause.
 */
public class SmsException extends ServiceException {

    private final String operationName;
    private final String requestDetails;
    private final String httpResponse;

    public SmsException(String message) {
        super(message);
        this.operationName = null;
        this.requestDetails = null;
        this.httpResponse = null;
    }

    public SmsException(String message, Throwable cause) {
        super(message, cause);
        this.operationName = null;
        this.requestDetails = null;
        this.httpResponse = null;
    }

    public SmsException(String operationName, String requestDetails, String message) {
        super(buildMessage(operationName, requestDetails, message, null));
        this.operationName = operationName;
        this.requestDetails = requestDetails;
        this.httpResponse = null;
    }

    public SmsException(String operationName, String requestDetails, String message, Throwable cause) {
        super(buildMessage(operationName, requestDetails, message, null), cause);
        this.operationName = operationName;
        this.requestDetails = requestDetails;
        this.httpResponse = null;
    }

    public SmsException(String operationName, String requestDetails, String httpResponse, String message, Throwable cause) {
        super(buildMessage(operationName, requestDetails, message, httpResponse), cause);
        this.operationName = operationName;
        this.requestDetails = requestDetails;
        this.httpResponse = httpResponse;
    }

    private static String buildMessage(String operationName, String requestDetails, String message, String httpResponse) {
        StringBuilder sb = new StringBuilder();
        sb.append("Factory API operation failed");

        if (operationName != null) {
            sb.append(" [").append(operationName).append("]");
        }

        if (message != null) {
            sb.append(": ").append(message);
        }

        if (requestDetails != null) {
            sb.append(" | Request: ").append(requestDetails);
        }

        if (httpResponse != null) {
            sb.append(" | Response: ").append(truncate(httpResponse, 500));
        }

        return sb.toString();
    }

    private static String truncate(String str, int maxLength) {
        if (str == null || str.length() <= maxLength) {
            return str;
        }
        return str.substring(0, maxLength) + "...[truncated]";
    }

    public String getOperationName() {
        return operationName;
    }

    public String getRequestDetails() {
        return requestDetails;
    }

    public String getHttpResponse() {
        return httpResponse;
    }
}
