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

package de.znt.services.mcmc.operation.schema;

public class Mcmc
{
    private String deviceId;
    private String deviceMatch;
    private Object deviceMcmA;
    private Object deviceMcmB;
    private Object deviceMcmC;
    private Object deviceMcmD;

    public String getDeviceId()
    {
        return deviceId;
    }

    public void setDeviceId(String deviceId)
    {
        this.deviceId = deviceId;
    }

    public String getDeviceMatch()
    {
        return deviceMatch;
    }

    public void setDeviceMatch(String deviceMatch)
    {
        this.deviceMatch = deviceMatch;
    }

    public Object getDeviceMcmA()
    {
        return deviceMcmA;
    }

    public void setDeviceMcmA(Object deviceMcmA)
    {
        this.deviceMcmA = deviceMcmA;
    }

    public Object getDeviceMcmB()
    {
        return deviceMcmB;
    }

    public void setDeviceMcmB(Object deviceMcmB)
    {
        this.deviceMcmB = deviceMcmB;
    }

    public Object getDeviceMcmC()
    {
        return deviceMcmC;
    }

    public void setDeviceMcmC(Object deviceMcmC)
    {
        this.deviceMcmC = deviceMcmC;
    }

    public Object getDeviceMcmD()
    {
        return deviceMcmD;
    }

    public void setDeviceMcmD(Object deviceMcmD)
    {
        this.deviceMcmD = deviceMcmD;
    }
}