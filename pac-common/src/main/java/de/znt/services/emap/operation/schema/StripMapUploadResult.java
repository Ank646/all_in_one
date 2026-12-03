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

package de.znt.services.emap.operation.schema;

public class StripMapUploadResult
{
    private Integer status;
    private String message;
    private String stripId;
    private String lotId;
    private String mfgArea;
    private String stripSeq;

    public Integer getStatus()
    {
        return status;
    }
    public void setStatus(Integer status)
    {
        this.status = status;
    }

    public String getMessage()
    {
        return message;
    }
    public void setMessage(String message)
    {
        this.message = message;
    }

    public String getStripId()
    {
        return stripId;
    }
    public void setStripId(String stripId)
    {
        this.stripId = stripId;
    }

    public String getLotId()
    {
        return lotId;
    }
    public void setLotId(String lotId)
    {
        this.lotId = lotId;
    }

    public String getMfgArea()
    {
        return mfgArea;
    }
    public void setMfgArea(String mfgArea)
    {
        this.mfgArea = mfgArea;
    }

    public String getStripSeq()
    {
        return stripSeq;
    }
    public void setStripSeq(String stripSeq)
    {
        this.stripSeq = stripSeq;
    }

}