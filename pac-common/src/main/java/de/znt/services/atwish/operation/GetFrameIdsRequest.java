/*
 * Copyright (c) 2024, by znt Zentren fuer Neue Technologien GmbH.
 * All Rights Reserved.
 *
 * znt Zentren fuer Neue Technologien GmbH ("ZNT")
 * Lena-Christ-Str. 2
 * 82031 Gruenwald
 * GERMANY
 * +49 (89) 6418080
 *
 * This software is furnished under a license and may only be used,
 * copied, modified or distributed in accordance with the terms of such
 * license or as otherwise permitted by ZNT or an authorized third party.
 *
 * ZNT's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */

package de.znt.services.atwish.operation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.znt.services.restclient.operation.RestClientRequestBase;

import jakarta.ws.rs.core.MediaType;
import java.util.List;

public class GetFrameIdsRequest
    extends RestClientRequestBase
{
    private static final String RESOURCE_PATH = "/frameids";
    private List<String> waferIds;
    private String requestBody;

    public GetFrameIdsRequest()
    {
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public List<String> getWaferIds()
    {
        return waferIds;
    }

    public void setWaferIds(List<String> waferIds)
    {
        this.waferIds = waferIds;
    }

    public void generateResourcePath()
    {
        setResourcePath(RESOURCE_PATH);

        // Generate request body JSON from waferIds list
        if (waferIds != null && !waferIds.isEmpty())
        {
            ObjectMapper mapper = new ObjectMapper();
            try
            {
                requestBody = mapper.writeValueAsString(waferIds);
            }
            catch (JsonProcessingException e)
            {
                throw new RuntimeException("Failed to serialize wafer IDs", e);
            }
        }
    }

    public String getRequestBody()
    {
        return requestBody;
    }

    public void setRequestBody(String requestBody)
    {
        this.requestBody = requestBody;
    }
}
