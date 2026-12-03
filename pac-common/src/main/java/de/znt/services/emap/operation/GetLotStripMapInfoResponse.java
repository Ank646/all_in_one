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

import de.znt.services.emap.operation.schema.BinCodes;
import de.znt.services.emap.operation.schema.StripInfo;
import de.znt.services.restclient.operation.RestClientResponseBase;

import java.util.List;

public class GetLotStripMapInfoResponse
    extends RestClientResponseBase
{
    private String lot;
    private String mfgArea;
    private Integer binCodeCount;
    private Integer totalBinCodeCount;
    private Integer inBinCodeCount;
    private Integer outBinCodeCount;
    private List<Integer> inBinCodes;
    private List<Integer> outBinCodes;
    private BinCodes binCodes;
    private List<StripInfo> strips;
    private Integer stripCount;

    public String getLot()
    {
        return lot;
    }

    public void setLot(String lot)
    {
        this.lot = lot;
    }

    public String getMfgArea()
    {
        return mfgArea;
    }

    public void setMfgArea(String mfgArea)
    {
        this.mfgArea = mfgArea;
    }

    public Integer getBinCodeCount()
    {
        return binCodeCount;
    }

    public void setBinCodeCount(Integer binCodeCount)
    {
        this.binCodeCount = binCodeCount;
    }

    public Integer getTotalBinCodeCount()
    {
        return totalBinCodeCount;
    }

    public void setTotalBinCodeCount(Integer totalBinCodeCount)
    {
        this.totalBinCodeCount = totalBinCodeCount;
    }

    public Integer getInBinCodeCount()
    {
        return inBinCodeCount;
    }

    public void setInBinCodeCount(Integer inBinCodeCount)
    {
        this.inBinCodeCount = inBinCodeCount;
    }

    public Integer getOutBinCodeCount()
    {
        return outBinCodeCount;
    }

    public void setOutBinCodeCount(Integer outBinCodeCount)
    {
        this.outBinCodeCount = outBinCodeCount;
    }

    public List<Integer> getInBinCodes()
    {
        return inBinCodes;
    }

    public void setInBinCodes(List<Integer> inBinCodes)
    {
        this.inBinCodes = inBinCodes;
    }

    public List<Integer> getOutBinCodes()
    {
        return outBinCodes;
    }

    public void setOutBinCodes(List<Integer> outBinCodes)
    {
        this.outBinCodes = outBinCodes;
    }

    public BinCodes getBinCodes()
    {
        return binCodes;
    }

    public void setBinCodes(BinCodes binCodes)
    {
        this.binCodes = binCodes;
    }

    public List<StripInfo> getStrips()
    {
        return strips;
    }

    public void setStrips(List<StripInfo> strips)
    {
        this.strips = strips;
    }

    public Integer getStripCount()
    {
        return this.stripCount;
    }

    public void setStripCount(Integer stripCount)
    {
        this.stripCount = stripCount;
    }
}
