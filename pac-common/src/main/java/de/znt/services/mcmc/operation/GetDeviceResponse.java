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

import de.znt.services.mcmc.operation.schema.Device;
import de.znt.services.mcmc.operation.schema.Mcmc;
import de.znt.services.restclient.operation.RestClientResponseBase;

import java.util.List;

public class GetDeviceResponse
    extends RestClientResponseBase
{
    private String waferId;
    private Object frameId; // Using Object since it can be null or string based on example
    private String fabLot;
    private int matches;
    private List<Device> devices;
    private Mcmc mcmc;

    public String getWaferId()
    {
        return waferId;
    }

    public void setWaferId(String waferId)
    {
        this.waferId = waferId;
    }

    public Object getFrameId()
    {
        return frameId;
    }

    public void setFrameId(Object frameId)
    {
        this.frameId = frameId;
    }

    public String getFabLot()
    {
        return fabLot;
    }

    public void setFabLot(String fabLot)
    {
        this.fabLot = fabLot;
    }

    public int getMatches()
    {
        return matches;
    }

    public void setMatches(int matches)
    {
        this.matches = matches;
    }

    public List<Device> getDevices()
    {
        return devices;
    }

    public void setDevices(List<Device> devices)
    {
        this.devices = devices;
    }

    public Mcmc getMcmc()
    {
        return mcmc;
    }

    public void setMcmc(Mcmc mcmc)
    {
        this.mcmc = mcmc;
    }
}