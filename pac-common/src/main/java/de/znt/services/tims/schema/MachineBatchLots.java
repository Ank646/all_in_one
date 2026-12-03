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

package de.znt.services.tims.schema;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

@JsonPropertyOrder({"lotId", "logpt", "opn", "numWafers", "deviceId"})
public class MachineBatchLots
{
    private String  lotId;
    private String  logpt;
    private String  opn;
    private Integer numWafers;
    private String  deviceId;

    public MachineBatchLots(String lotId, String logpt, String opn, Integer numWafers, String deviceId)
    {
        this.lotId = lotId;
        this.logpt = logpt;
        this.opn = opn;
        this.numWafers = numWafers;
        this.deviceId = deviceId;
    }

    public String getLotId()
    {
        return lotId;
    }

    public void setLotId(String lotId)
    {
        this.lotId = lotId;
    }

    public String getLogpt()
    {
        return logpt;
    }

    public void setLogpt(String logpt)
    {
        this.logpt = logpt;
    }

    public String getOpn()
    {
        return opn;
    }

    public void setOpn(String opn)
    {
        this.opn = opn;
    }

    public Integer getNumWafers()
    {
        return numWafers;
    }

    public void setNumWafers(Integer numWafers)
    {
        this.numWafers = numWafers;
    }

    public String getDeviceId()
    {
        return deviceId;
    }

    public void setDeviceId(String deviceId)
    {
        this.deviceId = deviceId;
    }
}
