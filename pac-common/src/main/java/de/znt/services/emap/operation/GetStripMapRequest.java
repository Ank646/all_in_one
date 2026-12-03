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

package de.znt.services.emap.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;
import de.znt.services.restclient.operation.RestClientResponseBase;

import jakarta.ws.rs.core.MediaType;

public class GetStripMapRequest
    extends RestClientRequestBase<RestClientResponseBase>
{
    public static final String RESOURCE_PATH = "/stripmap";

    private String stripId;
    private String mapFormat;
    private int    currentPass;
    private int    totalPass;
    private String conversionModel;

    public GetStripMapRequest(String stripId, MediaType mediaType)
    {
        this.stripId = stripId;
        setResourcePath(RESOURCE_PATH);
        setMediaType(mediaType);
    }

    public void generateResourcePath()
    {
        String resourcePath = RESOURCE_PATH + "/" + stripId + "?" + generateParams();
        setResourcePath(resourcePath);
    }

    @Override
    public String toString()
    {
        return super.toString() + "{" +
               "stripId='" + stripId + '\'' +
               ", mapFormat='" + mapFormat + '\'' +
               ", currentPass=" + currentPass +
               ", totalPass=" + totalPass +
               ", conversionModel=" + conversionModel +
               '}';
    }

    @Override
    protected String generateParams()
    {
        String params = "mapFormat=" + mapFormat +
                "&currentPass=" + currentPass +
                "&totalPass=" + totalPass;

        if (conversionModel != null)
        {
            params += "&conversionModel=" + conversionModel;
        }

        return  params;
    }

    public String getStripId()
    {
        return stripId;
    }

    public void setStripId(String stripId)
    {
        this.stripId = stripId;
    }

    public String getMapFormat()
    {
        return mapFormat;
    }

    public void setMapFormat(String mapFormat)
    {
        this.mapFormat = mapFormat;
    }

    public int getCurrentPass()
    {
        return currentPass;
    }

    public void setCurrentPass(int currentPass)
    {
        this.currentPass = currentPass;
    }

    public int getTotalPass()
    {
        return totalPass;
    }

    public void setTotalPass(int totalPass)
    {
        this.totalPass = totalPass;
    }

    public String getConversionModel()
    {
        return conversionModel;
    }

    public void setConversionModel(String conversionModel)
    {
        this.conversionModel = conversionModel;
    }
}
