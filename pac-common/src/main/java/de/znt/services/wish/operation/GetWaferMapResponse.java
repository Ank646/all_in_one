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
import de.znt.services.wish.operation.schema.StrpXY;

import java.util.List;

public class GetWaferMapResponse
    extends RestClientResponseBase
{
    private String mapId;
    private String idType;
    private Integer ffRot;
    private Integer fnLoc;
    private Integer orLoc;
    private List<ReferencePointXY> refpXY;
    private Integer rpSel;
    private List<StrpXY> strpXY;
    private Double xDies;
    private Double yDies;
    private Integer rowCnt;
    private Integer colCnt;
    private Integer prdCnt;
    private String bcequ;
    private String nullBC;
    private String binList;

    private String dutms;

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

    public Integer getFfRot()
    {
        return ffRot;
    }

    public void setFfRot(Integer ffRot)
    {
        this.ffRot = ffRot;
    }

    public Integer getFnLoc()
    {
        return fnLoc;
    }

    public void setFnLoc(Integer fnLoc)
    {
        this.fnLoc = fnLoc;
    }

    public Integer getOrLoc()
    {
        return orLoc;
    }

    public void setOrLoc(Integer orLoc)
    {
        this.orLoc = orLoc;
    }

    public List<ReferencePointXY> getRefpXY()
    {
        return refpXY;
    }

    public void setRefpXY(List<ReferencePointXY> refpXY)
    {
        this.refpXY = refpXY;
    }

    public Integer getRpSel()
    {
        return rpSel;
    }

    public void setRpSel(Integer rpSel)
    {
        this.rpSel = rpSel;
    }

    public List<StrpXY> getStrpXY()
    {
        return strpXY;
    }

    public void setStrpXY(List<StrpXY> strpXY)
    {
        this.strpXY = strpXY;
    }

    public Double getxDies()
    {
        return xDies;
    }

    public void setxDies(Double xDies)
    {
        this.xDies = xDies;
    }

    public Double getyDies()
    {
        return yDies;
    }

    public void setyDies(Double yDies)
    {
        this.yDies = yDies;
    }

    public Integer getRowCnt()
    {
        return rowCnt;
    }

    public void setRowCnt(Integer rowCnt)
    {
        this.rowCnt = rowCnt;
    }

    public Integer getColCnt()
    {
        return colCnt;
    }

    public void setColCnt(Integer colCnt)
    {
        this.colCnt = colCnt;
    }

    public Integer getPrdCnt()
    {
        return prdCnt;
    }

    public void setPrdCnt(Integer prdCnt)
    {
        this.prdCnt = prdCnt;
    }

    public String getBcequ()
    {
        return bcequ;
    }

    public void setBcequ(String bcequ)
    {
        this.bcequ = bcequ;
    }

    public String getNullBC()
    {
        return nullBC;
    }

    public void setNullBC(String nullBC)
    {
        this.nullBC = nullBC;
    }

    public String getBinList()
    {
        return binList;
    }

    public void setBinList(String binList)
    {
        this.binList = binList;
    }

    public String getDutms()
    {
        return dutms;
    }

    public void setDutms(String dutms)
    {
        this.dutms = dutms;
    }
}
