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

import jakarta.ws.rs.core.MediaType;

public class GetStripMapInfoRequest
    extends RestClientRequestBase<GetStripMapInfoResponse>
{
    public static final String RESOURCE_PATH = "/stripinfo";

    private String stripId;
    private String mfgArea;
    private boolean includeBinCodes;
    private int currentPass;
    private int totalPass;

    public GetStripMapInfoRequest()
    {
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public GetStripMapInfoRequest(String stripId)
    {
        this.stripId = stripId;
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath()
    {
        String resourcePath = RESOURCE_PATH + "/" + stripId + "?" + generateParams();
        setResourcePath(resourcePath);
    }

    public void generateResourcePathWithoutParms()
    {
        String resourcePath = RESOURCE_PATH + "/" + stripId;
        setResourcePath(resourcePath);
    }

    public String getStripId()
    {
        return stripId;
    }

    public void setStripId(String stripId)
    {
        this.stripId = stripId;
    }

    public String getMfgArea()
    {
        return mfgArea;
    }

    public void setMfgArea(String mfgArea)
    {
        this.mfgArea = mfgArea;
    }

    public boolean isIncludeBinCodes()
    {
        return includeBinCodes;
    }

    public void setIncludeBinCodes(boolean includeBinCodes)
    {
        this.includeBinCodes = includeBinCodes;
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

    @Override
    public String toString()
    {
        return super.toString() + "{" +
               "_stripId='" + stripId + '\'' +
               ", _mfgArea='" + mfgArea + '\'' +
               ", _includeBinCodes=" + includeBinCodes +
               ", currentPass=" + currentPass +
               ", totalPass=" + totalPass +
               '}';
    }

    @Override
    protected String generateParams()
    {
        return "mfgArea=" + mfgArea +
               "&includeBinCodes=" + includeBinCodes +
               "&currentPass=" + currentPass +
               "&totalPass=" + totalPass;
    }
}
