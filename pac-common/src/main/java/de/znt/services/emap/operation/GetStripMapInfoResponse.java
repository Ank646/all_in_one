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

import de.znt.services.emap.operation.schema.BinCodeInfo;
import de.znt.services.restclient.operation.RestClientResponseBase;

import java.util.List;

public class GetStripMapInfoResponse
    extends RestClientResponseBase
{
    private String lotId;
    private String stripId;
    private Integer stripSeq;
    private Integer revision;
    private String createDttm;
    private String mfgArea;
    private String substrateSide;
    private Integer orientation;
    private String reason;
    private Boolean scrap;
    private Integer totalBinCodeCount;
    private Integer binCodeCount;
    private List<BinCodeInfo> binCodes;
    private Integer inBinCodeCount;
    private Integer outBinCodeCount;
    private List<Integer> inBinCodes;
    private List<Integer> outBinCodes;

    public String getStripId()
    {
        return stripId;
    }

    public void setStripId(String stripId)
    {
        this.stripId = stripId;
    }

    public Integer getStripSeq()
    {
        return stripSeq;
    }

    public void setStripSeq(Integer stripSeq)
    {
        this.stripSeq = stripSeq;
    }

    public Integer getRevision()
    {
        return revision;
    }

    public void setRevision(Integer revision)
    {
        this.revision = revision;
    }

    public String getCreateDttm()
    {
        return createDttm;
    }

    public void setCreateDttm(String createDttm)
    {
        this.createDttm = createDttm;
    }

    public String getMfgArea()
    {
        return mfgArea;
    }

    public void setMfgArea(String mfgArea)
    {
        this.mfgArea = mfgArea;
    }

    public String getSubstrateSide()
    {
        return substrateSide;
    }

    public void setSubstrateSide(String substrateSide)
    {
        this.substrateSide = substrateSide;
    }

    public Integer getOrientation()
    {
        return orientation;
    }

    public void setOrientation(Integer orientation)
    {
        this.orientation = orientation;
    }

    public String getLotId()
    {
        return lotId;
    }

    public void setLotId(String lotId)
    {
        this.lotId = lotId;
    }

    public String getReason()
    {
        return reason;
    }

    public void setReason(String reason)
    {
        this.reason = reason;
    }

    public Boolean getScrap()
    {
        return scrap;
    }

    public void setScrap(Boolean scrap)
    {
        this.scrap = scrap;
    }

    public Integer getTotalBinCodeCount()
    {
        return totalBinCodeCount;
    }

    public void setTotalBinCodeCount(Integer totalBinCodeCount)
    {
        this.totalBinCodeCount = totalBinCodeCount;
    }

    public Integer getBinCodeCount()
    {
        return binCodeCount;
    }

    public void setBinCodeCount(Integer binCodeCount)
    {
        this.binCodeCount = binCodeCount;
    }

    public List<BinCodeInfo> getBinCodes()
    {
        return binCodes;
    }

    public void setBinCodes(List<BinCodeInfo> binCodes)
    {
        this.binCodes = binCodes;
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
}
