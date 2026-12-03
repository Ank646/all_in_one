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

package de.znt.services.wish.operation;

import de.znt.services.restclient.operation.RestClientResponseBase;
import de.znt.services.wish.operation.schema.ReferencePointXY;

import java.util.List;

public class UploadWaferMapResponse
    extends RestClientResponseBase
{
    private String mapId;
    private String idType;
    private String toolId;
    private String toolType;
    private String processType;
    private Integer ffRot;
    private Integer orLoc;
    private Integer fnLoc;
    private List<ReferencePointXY> refpXY;
    private Integer rowCnt;
    private Integer colCnt;
    private Integer prdCnt;
    private String nullBin;
    private String binType;
    private String binList;

    public String getMapId()
    {
        return mapId;
    }

    public void setMapId(String mapId)
    {
        this.mapId = mapId;
    }

    public String getIdType()
    {
        return idType;
    }

    public void setIdType(String idType)
    {
        this.idType = idType;
    }

    public String getToolId()
    {
        return toolId;
    }

    public void setToolId(String toolId)
    {
        this.toolId = toolId;
    }

    public String getProcessType()
    {
        return processType;
    }

    public void setProcessType(String processType)
    {
        this.processType = processType;
    }

    public Integer getFfRot()
    {
        return ffRot;
    }

    public void setFfRot(int ffRot)
    {
        this.ffRot = ffRot;
    }

    public Integer getOrLoc()
    {
        return orLoc;
    }

    public void setOrLoc(int orLoc)
    {
        this.orLoc = orLoc;
    }

    public Integer getFnLoc()
    {
        return fnLoc;
    }

    public void setFnLoc(int fnLoc)
    {
        this.fnLoc = fnLoc;
    }

    public List<ReferencePointXY> getRefpXY()
    {
        return refpXY;
    }

    public void setRefpXY(List<ReferencePointXY> refpXY)
    {
        this.refpXY = refpXY;
    }

    public Integer getRowCnt()
    {
        return rowCnt;
    }

    public void setRowCnt(int rowCnt)
    {
        this.rowCnt = rowCnt;
    }

    public Integer getColCnt()
    {
        return colCnt;
    }

    public void setColCnt(int colCnt)
    {
        this.colCnt = colCnt;
    }

    public Integer getPrdCnt()
    {
        return prdCnt;
    }

    public void setPrdCnt(int prdCnt)
    {
        this.prdCnt = prdCnt;
    }

    public String getNullBin()
    {
        return nullBin;
    }

    public void setNullBin(String nullBin)
    {
        this.nullBin = nullBin;
    }

    public String getBinType()
    {
        return binType;
    }

    public void setBinType(String binType)
    {
        this.binType = binType;
    }

    public String getBinList()
    {
        return binList;
    }

    public void setBinList(String binList)
    {
        this.binList = binList;
    }

    public String getToolType()
    {
        return toolType;
    }

    public void setToolType(String toolType)
    {
        this.toolType = toolType;
    }
}
