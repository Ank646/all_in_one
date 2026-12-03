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

package de.znt.services.tw.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;

import jakarta.ws.rs.core.MediaType;

public class TwLotCloseRequest
    extends RestClientRequestBase
{
    public static final String RESOURCE_PATH = "tw/api/v1/sendAshlMsg";
    private             String srvname;
    private final       String command       = "lotclose";
    private             String arguments;
    private             String responseUrl;

    public TwLotCloseRequest()
    {
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public String getSrvname()
    {
        return srvname;
    }

    public void setSrvname(String srvname)
    {
        this.srvname = srvname;
    }

    public String getCommand()
    {
        return command;
    }

    public String getArguments()
    {
        return arguments;
    }

    public void setArguments(String arguments)
    {
        this.arguments = arguments;
    }

    public String getResponseUrl()
    {
        return responseUrl;
    }

    public void setResponseUrl(String responseUrl)
    {
        this.responseUrl = responseUrl;
    }
}
