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

import de.znt.services.restclient.operation.RestClientRequestBase;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;

public class GetWaferMapRequest
    extends RestClientRequestBase
{
    private static final Log _logger = LogFactory.getLog(GetWaferMapRequest.class);
    public static final String RESOURCE_PATH = "/wafermap";

    private String mapId;
    private String idType;
    private Integer ffRot;
    private Integer orLoc;
    private Integer fnLoc;
    private Integer defRot;
    private Integer setRot;
    private String bcequ;
    private String bcequType;
    private String nullBC;
    private String nullBCType;
    private String mapFormat;
    private String toolType;
    private String toolID;
    private String processType;
    private Integer praxi;
    private String xyDies;
    private String negCol;
    private String negRow;
    private Integer strpSetup;

    public GetWaferMapRequest(String mapId)
    {
        this.mapId = mapId;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath()
    {
        String resourcePath = RESOURCE_PATH  + generateParams();
        setResourcePath(resourcePath);
    }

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

    public Integer getOrLoc()
    {
        return orLoc;
    }

    public void setOrLoc(Integer orLoc)
    {
        this.orLoc = orLoc;
    }

    public Integer getFnLoc()
    {
        return fnLoc;
    }

    public void setFnLoc(Integer fnLoc)
    {
        this.fnLoc = fnLoc;
    }

    public Integer getDefRot()
    {
        return defRot;
    }

    /**
     * By performing setDefRot, setSetRot will be triggered as well
     * @param defRot
     */
    public void setDefRot(Integer defRot)
    {
        this.defRot = defRot;
        /**
         *  0 – compute final rotation (default)
         *  1 – use defRot
         *  2 – invert if final rotation is 2/0
         */
        int setRot = 0;
        if (defRot == 0 || defRot == 2)
        {
            setRot = 2;
        }
        else
        {
            setRot = 1;
        }
        _logger.debug("defRot : " + defRot + ", hence setRot : " + setRot);
        setSetRot(setRot);
    }

    public Integer getSetRot()
    {
        return setRot;
    }

    /**
     *  0 – compute final rotation (default)
     *  1 – use defRot
     *  2 – invert if final rotation is 2/0
     * @param setRot
     */
    public void setSetRot(Integer setRot)
    {
        this.setRot = setRot;
    }

    public String getBcequ()
    {
        return bcequ;
    }

    /**
     * if all_bcequ has been defined in the config file then ignore the bcequ from equipment and provide "all" bins
     * @param bcequ
     */
    public void setBcequ(String bcequ)
    {
        this.bcequ = bcequ;
    }

    public String getBcequType()
    {
        return bcequType;
    }

    /**
     * Possible values: ASC, UI1, UI2
     * @param bcequType
     */
    public void setBcequType(String bcequType)
    {
        this.bcequType = bcequType;
    }

    public String getNullBC()
    {
        return nullBC;
    }

    /**
     * If default_nulbc has been defined in the config file, then ignore the null bin from equipment
     * @param nullBC
     */
    public void setNullBC(String nullBC)
    {
        this.nullBC = nullBC;
    }

    public String getNullBCType()
    {
        return nullBCType;
    }

    public void setNullBCType(String nullBCType)
    {
        this.nullBCType = nullBCType;
    }

    public String getMapFormat()
    {
        return mapFormat;
    }

    public void setMapFormat(String mapFormat)
    {
        this.mapFormat = mapFormat;
    }

    public String getToolType()
    {
        return toolType;
    }

    public void setToolType(String toolType)
    {
        this.toolType = toolType;
    }

    public String getToolID()
    {
        return toolID;
    }

    public void setToolID(String toolID)
    {
        this.toolID = toolID;
    }

    public String getProcessType()
    {
        return processType;
    }

    public void setProcessType(String processType)
    {
        this.processType = processType;
    }

    public Integer getPraxi()
    {
        return praxi;
    }

    public void setPraxi(Integer praxi)
    {
        this.praxi = praxi;
    }

    public String getXyDies()
    {
        return xyDies;
    }

    public void setXyDies(String xyDies)
    {
        this.xyDies = xyDies;
    }

    public String getNegCol()
    {
        return negCol;
    }

    public void setNegCol(String negCol)
    {
        this.negCol = negCol;
    }

    public String getNegRow()
    {
        return negRow;
    }

    public void setNegRow(String negRow)
    {
        this.negRow = negRow;
    }

    public Integer getStrpSetup()
    {
        return strpSetup;
    }

    public void setStrpSetup(Integer strpSetup)
    {
        this.strpSetup = strpSetup;
    }

    @Override
    public String toString()
    {
        return super.toString() + "{" +
               "mapId='" + mapId + '\'' +
               ", idType='" + idType + '\'' +
               ", ffRot=" + ffRot +
               ", orLoc=" + orLoc +
               ", fnLoc=" + fnLoc +
               ", defRot=" + defRot +
               ", setRot=" + setRot +
               ", bcequ='" + bcequ + '\'' +
               ", bcequType='" + bcequType + '\'' +
               ", nullBC='" + nullBC + '\'' +
               ", nullBCType='" + nullBCType + '\'' +
               ", mapFormat='" + mapFormat + '\'' +
               ", toolType='" + toolType + '\'' +
               ", toolID='" + toolID + '\'' +
               ", processType='" + processType + '\'' +
               ", praxi=" + praxi +
               ", xyDies='" + xyDies + '\'' +
               ", negCol='" + negCol + '\'' +
               ", negRow='" + negRow + '\'' +
               ", strpSetup=" + strpSetup +
               '}';
    }

    @Override
    protected String generateParams()
    {
        String prefix = "?";
        String params = prefix + "mapId=" + mapId +
               "&idType=" + idType ;

        if (ffRot != null && orLoc != null && fnLoc != null)
        {
            params = params + "&ffRot=" + ffRot +
                     "&orLoc=" + orLoc +
                     "&fnLoc=" + fnLoc;
        }
        else
        {
            params = params + "&defRot=" + defRot +
                     "&setRot=" + setRot;
        }

        params = params + "&nullBC=" + nullBC +
                 "&toolType=" + toolType +
                 "&toolID=" + toolID +
                 "&processType=" + processType;

        if (xyDies != null)
        {
            params = params + "&xyDies=" + xyDies;
        }

        return params;
    }
}
