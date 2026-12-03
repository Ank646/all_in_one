/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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

package de.znt.services.sfcbridge.operation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import de.znt.services.restclient.operation.RestClientRequestBase;

import jakarta.ws.rs.core.MediaType;
import java.util.LinkedHashMap;
import java.util.Map;

public class GetDALFCheckRequest
    extends RestClientRequestBase
{
    private static final String RESOURCE_PATH = "/validate/ValidateDALF2D";

    private String lot;
    private String eq;
    private String stripId;

    public GetDALFCheckRequest()
    {
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public String getLot()
    {
        return lot;
    }

    public void setLot(String lot)
    {
        this.lot = lot;
    }

    public String getEq()
    {
        return eq;
    }

    public void setEq(String eq)
    {
        this.eq = eq;
    }

    public String getStripId()
    {
        return stripId;
    }

    public void setStripId(String stripId)
    {
        this.stripId = stripId;
    }

    public void generateResourcePath()
    {
        setResourcePath(RESOURCE_PATH);
    }

    public String getRequestBody()
    {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("lot", lot);
        requestBody.put("eq", eq);
        requestBody.put("stripId", stripId);

        ObjectMapper mapper = new ObjectMapper();
        mapper.enable(SerializationFeature.INDENT_OUTPUT);
        try
        {
            return mapper.writeValueAsString(requestBody);
        }
        catch (Exception e)
        {
            return requestBody.toString();
        }
    }
}
