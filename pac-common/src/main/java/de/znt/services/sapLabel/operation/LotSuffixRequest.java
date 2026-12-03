package de.znt.services.sapLabel.operation;

import de.znt.pac.TiConfig;
import de.znt.services.restclient.operation.RestClientRequestBase;
import jakarta.ws.rs.core.MediaType;

public class LotSuffixRequest extends RestClientRequestBase {
    public static final String RESOURCE_PATH = TiConfig.getSAPLabelResoursePath();

    public LotSuffixRequest()
    {
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }
}
