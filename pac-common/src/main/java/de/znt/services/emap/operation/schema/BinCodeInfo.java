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

public class BinCodeInfo
{
    private String stripId;
    private Integer binCode;
    private Integer startBinCount;
    private Integer endBinCount;
    private Integer count;
    private Integer totalCount;
    private String binName;
    private String binQuality;
    private String mfgArea;

    public String getStripId()
    {
        return stripId;
    }
    public void setStripId(String stripId)
    {
        this.stripId = stripId;
    }

    public Integer getBinCode()
    {
        return binCode;
    }
    public void setBinCode(Integer binCode)
    {
        this.binCode = binCode;
    }

    public Integer getStartBinCount()
    {
        return startBinCount;
    }
    public void setStartBinCount(Integer startBinCount)
    {
        this.startBinCount = startBinCount;
    }

    public Integer getEndBinCount()
    {
        return endBinCount;
    }
    public void setEndBinCount(Integer endBinCount)
    {
        this.endBinCount = endBinCount;
    }

    public Integer getCount()
    {
        return count;
    }
    public void setCount(Integer count)
    {
        this.count = count;
    }

    public Integer getTotalCount()
    {
        return totalCount;
    }
    public void setTotalCount(Integer totalCount)
    {
        this.totalCount = totalCount;
    }

    public String getBinName()
    {
        return binName;
    }
    public void setBinName(String binName)
    {
        this.binName = binName;
    }

    public String getBinQuality()
    {
        return binQuality;
    }
    public void setBinQuality(String binQuality)
    {
        this.binQuality = binQuality;
    }

    public String getMfgArea()
    {
        return mfgArea;
    }
    public void setMfgArea(String mfgArea)
    {
        this.mfgArea = mfgArea;
    }

}
