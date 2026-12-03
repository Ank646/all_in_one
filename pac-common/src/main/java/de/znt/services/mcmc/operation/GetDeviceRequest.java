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

package de.znt.services.mcmc.operation;

import de.znt.services.restclient.operation.RestClientRequestBase;

import jakarta.ws.rs.core.MediaType;

public class GetDeviceRequest
    extends RestClientRequestBase
{
    private String frameWaferId;
    private String lotDevice;

    public GetDeviceRequest()
    {
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public String getFrameWaferId()
    {
        return frameWaferId;
    }

    public void setFrameWaferId(String frameWaferId)
    {
        this.frameWaferId = frameWaferId;
    }

    public String getLotDevice()
    {
        return lotDevice;
    }

    public void setLotDevice(String lotDevice)
    {
        this.lotDevice = lotDevice;
    }

    public void generateResourcePath()
    {
        if (frameWaferId != null && lotDevice != null)
        {
            setResourcePath(String.format("/device?frameWaferId=%s&lotDevice=%s", frameWaferId, lotDevice));
        }
        else if (lotDevice != null)
        {
            setResourcePath(String.format("/mcmc?deviceId=%s", lotDevice));
        }
    }
}