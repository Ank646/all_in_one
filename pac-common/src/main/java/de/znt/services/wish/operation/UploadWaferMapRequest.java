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
import de.znt.services.wish.operation.schema.ReferencePointXY;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import jakarta.ws.rs.core.MediaType;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static de.znt.services.wish.WishConstant.*;

public class UploadWaferMapRequest
    extends RestClientRequestBase
{
    private static final Log _logger = LogFactory.getLog(UploadWaferMapRequest.class);
    public static final String RESOURCE_PATH = "/wafermap";

    private String mapId;
    private String idType;
    private String toolId;
    private String toolType;
    private String processType;
    private Integer orLoc;
    private Integer ffRot;
    private Integer fnLoc;
    private Integer rowCnt;
    private Integer colCnt;
    private List<ReferencePointXY> refpXY;
    private String nullBin;
    private String binList;
    private Integer prdCnt;
    private String binType;
    private Map<String, Object> formData = new LinkedHashMap<>();

    public UploadWaferMapRequest(String mapId)
    {
        this.mapId = mapId;
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public void generateResourcePath()
    {
        String resourcePath = RESOURCE_PATH + generateParams();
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

    public String getToolId()
    {
        return toolId;
    }

    public void setToolId(String toolId)
    {
        this.toolId = toolId;
    }

    public String getToolType()
    {
        return toolType;
    }

    public void setToolType(String toolType)
    {
        this.toolType = toolType;
    }

    public String getProcessType()
    {
        return processType;
    }

    public void setProcessType(String processType)
    {
        this.processType = processType;
    }

    public Integer getOrLoc()
    {
        return orLoc;
    }

    public void setOrLoc(Integer orLoc)
    {
        this.orLoc = orLoc;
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

    public List<ReferencePointXY> getRefpXY()
    {
        return refpXY;
    }

    public void setRefpXY(List<ReferencePointXY> refpXY)
    {
        this.refpXY = refpXY;
    }

    public String getNullBin()
    {
        return nullBin;
    }

    public void setNullBin(String nullBin)
    {
        this.nullBin = nullBin;
    }

    public String getBinList()
    {
        return binList;
    }

    public void setBinList(String binList)
    {
        this.binList = binList;
    }

    public Integer getPrdCnt()
    {
        return prdCnt;
    }

    public void setPrdCnt(Integer prdCnt)
    {
        this.prdCnt = prdCnt;
    }

    public String getBinType()
    {
        return binType;
    }

    public void setBinType(String binType)
    {
        this.binType = binType;
    }

    @Override
    public String toString()
    {
        return super.toString() + "{" +
               "mapId='" + mapId + '\'' +
               ", idType='" + idType + '\'' +
               ", toolId='" + toolId + '\'' +
               ", toolType='" + toolType + '\'' +
               ", processType='" + processType + '\'' +
               ", orLoc=" + orLoc +
               ", ffRot=" + ffRot +
               ", fnLoc=" + fnLoc +
               ", rowCnt=" + rowCnt +
               ", colCnt=" + colCnt +
               ", refpXY=" + refpXY +
               ", nullBin='" + nullBin + '\'' +
               ", binList='" + binList + '\'' +
               ", prdCt=" + prdCnt +
               ", binType='" + binType + '\'' +
               ", content='" + formData + '\'' +
               '}';
    }

    @Override
    public Map<String, Object> getFormData()
    {
        return formData;
    }

    public void generateContent()
    {
        setFileName(mapId);
        formData.put(MAP_ID, mapId);
        formData.put(ID_TYPE, idType);
        formData.put(TOOL_ID, toolId);
        formData.put(TOOL_TYPE, toolType);
        formData.put(PROCESS_TYPE, processType);
        formData.put(FILM_FRAME_ROT, ffRot);
        formData.put(ORIGIN_LOC, orLoc);
        formData.put(FLAT_NOTCH_LOC, fnLoc);
        //        generateCellValue(REFERENCE_POINT_XY, cellGrade, rows, columns);
        //        formData.put(REFERENCE_POINT_XY, refpXY);
        generateRefpXYList(formData, refpXY);
        formData.put(ROW_COUNT, rowCnt);
        formData.put(COL_COUNT, colCnt);
        formData.put(PRD_COUNT, prdCnt);
        formData.put(NULL_BIN, nullBin);
        formData.put(BIN_TYPE, binType);
        formData.put(BIN_LIST, binList);
    }

    public void generateRefpXYList(Map<String, Object> formData, List<ReferencePointXY> refpXY)
    {
        int counter = 0;
        StringBuilder stringBuilder = new StringBuilder();
        for (ReferencePointXY refp : refpXY)
        {

            stringBuilder.append("{");

            stringBuilder.append(REFERENCE_POINT_X + ":" + refp.getRefpX());
            stringBuilder.append(",");
            stringBuilder.append(REFERENCE_POINT_Y + ":" + refp.getRefpY());

            stringBuilder.append("}");

            if (counter < refpXY.size() - 1)
            {
                stringBuilder.append(",");
            }
            counter++;
        }

        formData.put(REFERENCE_POINT_XY, "[" + stringBuilder.toString() + "]");
    }

    @Override
    protected String generateParams()
    {
        String prefix = "?";
        String params = prefix + "mapId=" + mapId;

        return params;
    }
}
