package de.znt.services.wish.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;
import java.util.LinkedHashMap;
import java.util.Map;

public class UploadG85WaferMapRequest
        extends RestClientRequestBase
{
    private static final Log _logger = LogFactory.getLog(UploadG85WaferMapRequest.class);
    public static final String RESOURCE_PATH = "/wafermap_g85";
    public static final String HEADER_CLIENT_ID = "X-ZUUL-TI-JWT-CLIENT-ID";

    private String waferId;

    private String g85Map;

    private String headerClientId;

    private Map<String, String> headers = new LinkedHashMap<>();

    public UploadG85WaferMapRequest(String waferId)
    {
        this.waferId = waferId;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_XML_TYPE);
    }

    public void generateResourcePath()
    {
        String resourcePath = RESOURCE_PATH  + generateParams();
        setResourcePath(resourcePath);
    }

    public String getHeaderClientId() {
        return headerClientId;
    }

    public void setHeaderClientId(String headerClientId) {
        this.headerClientId = headerClientId;
        headers.put(HEADER_CLIENT_ID,headerClientId);
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public String getWaferId()
    {
        return waferId;
    }

    public void setWaferId(String waferId)
    {
        this.waferId = waferId;
    }

    public String getG85Map()
    {
        return g85Map;
    }

    public void setG85Map(String g85Map)
    {
        this.g85Map = g85Map;
    }

    @Override
    protected String generateParams()
    {
        String prefix = "?";
        String params = prefix + "waferId=" + waferId;

        return params;
    }

    @Override
    public String getContent() {
        return g85Map;
    }
}
