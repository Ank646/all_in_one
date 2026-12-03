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

public class GetStripBinCodesRequest
    extends RestClientRequestBase<GetStripBinCodesResponse>
{
    public static final String RESOURCE_PATH = "/stripbincodes";

    private String stripId;
    private String mfgArea;
    private boolean includeBinCodes;
    private int currentPass;
    private int totalPass;

    public GetStripBinCodesRequest(String stripId)
    {
        this.stripId = stripId;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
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
               "_stripId='" + stripId + '\'' +
               ", _mfgArea='" + mfgArea + '\'' +
               ", currentPass=" + currentPass +
               ", totalPass=" + totalPass +
               '}';
    }

    @Override
    protected String generateParams()
    {
        return "mfgArea=" + mfgArea +
               "&currentPass=" + currentPass +
               "&totalPass=" + totalPass;
    }

    public void setMfgArea(String mfgArea)
    {
        this.mfgArea = mfgArea;
    }

    public void setIncludeBinCodes(boolean includeBinCodes)
    {
        this.includeBinCodes = includeBinCodes;
    }

    public void setCurrentPass(int currentPass)
    {
        this.currentPass = currentPass;
    }

    public void setTotalPass(int totalPass)
    {
        this.totalPass = totalPass;
    }
}
