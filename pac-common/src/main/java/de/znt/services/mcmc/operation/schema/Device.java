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

public class Device
{
    private String device;
    private String mfgLot;
    private String smsLot;
    private String routing;
    private String partName;
    private String dateCode;
    private String waferNum;

    public String getDevice()
    {
        return device;
    }

    public void setDevice(String device)
    {
        this.device = device;
    }

    public String getMfgLot()
    {
        return mfgLot;
    }

    public void setMfgLot(String mfgLot)
    {
        this.mfgLot = mfgLot;
    }

    public String getSmsLot()
    {
        return smsLot;
    }

    public void setSmsLot(String smsLot)
    {
        this.smsLot = smsLot;
    }

    public String getRouting()
    {
        return routing;
    }

    public void setRouting(String routing)
    {
        this.routing = routing;
    }

    public String getPartName()
    {
        return partName;
    }

    public void setPartName(String partName)
    {
        this.partName = partName;
    }

    public String getDateCode()
    {
        return dateCode;
    }

    public void setDateCode(String dateCode)
    {
        this.dateCode = dateCode;
    }

    public String getWaferNum()
    {
        return waferNum;
    }

    public void setWaferNum(String waferNum)
    {
        this.waferNum = waferNum;
    }
}