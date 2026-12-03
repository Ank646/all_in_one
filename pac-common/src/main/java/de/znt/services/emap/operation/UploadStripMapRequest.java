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

import de.znt.pac.TiEmapConstant;
import de.znt.services.restclient.operation.RestClientRequestBase;

import jakarta.ws.rs.core.MediaType;
import java.util.LinkedHashMap;
import java.util.Map;

public class UploadStripMapRequest
    extends RestClientRequestBase<UploadStripMapResponse>
{
    public static final String RESOURCE_PATH = "/stripmap";

    private String              stripId; //from eqp G84 secs message
    private int                 originLocation; //from eqp G84 secs message
    private int                 rows; //from eqp G84 secs message
    private int                 columns; //from eqp G84 secs message
    private String              mapFormat;
    private String              xsdName;
    private String              conversionModel;
    private int                 currentPass;
    private int                 totalPass;
    private int[]               cellStatus;
    private int[]               cellGrade;
    private String              manufacturingArea;
    private String              eqId;
    private String              device;
    private String              date;
    private String              lotId;
    private String              stripMapXml;
    private Map<String, Object> formData = new LinkedHashMap<>();

    public UploadStripMapRequest()
    {
        setResourcePath(RESOURCE_PATH);
        setMediaType(MediaType.MULTIPART_FORM_DATA_TYPE);
    }

    public void generateResourcePath()
    {
        String resourcePath = RESOURCE_PATH + "?" + generateParams();
        setResourcePath(resourcePath);
    }

    /*@Override
    public String toString()
    {
        return super.toString() + "{" +
               "mapFormat='" + mapFormat + '\'' +
               ", xsdName='" + xsdName + '\'' +
               ", conversionModel='" + conversionModel + '\'' +
               ", currentPass=" + currentPass +
               ", totalPass=" + totalPass +
               ", content='" + formData + '\'' +
               '}';
    }
*/
     /*   @Override
    protected String generateParams()
    {
        return "mapFormat=" + mapFormat +
               "&xsdName=" + xsdName +
               "&conversionModel=" + conversionModel +
               "&currentPass=" + currentPass +
               "&totalPass=" + totalPass;
    }*/
    @Override
    public String toString()
    {
        StringBuilder result = new StringBuilder(super.toString() + "{");

        result.append("eqId='").append(eqId).append('\'');
        result.append(", mapFormat='").append(mapFormat).append('\'');
        if (xsdName != null)
        {
            result.append(", xsdName='").append(xsdName).append('\'');
        }

        // Append optional fields
        appendIfNotEmpty(result, ", ", "conversionModel='", conversionModel, "'");

        result.append(", currentPass=").append(currentPass);
        result.append(", totalPass=").append(totalPass);

        // Append content
        result.append(", content='").append(formData).append('\'');

        result.append('}');
        return result.toString();
    }

    @Override
    protected String generateParams()
    {
        StringBuilder params = new StringBuilder();

        params.append("eqId=").append(eqId);
        params.append("&mapFormat=").append(mapFormat);
        if (xsdName != null)
        {
            params.append("&xsdName=").append(xsdName);
        }
        // Append optional fields
        appendIfNotEmpty(params, "&", "conversionModel=", conversionModel, "");
        params.append("&currentPass=").append(currentPass);
        params.append("&totalPass=").append(totalPass);

        return params.toString();
    }

    public String getMapFormat()
    {
        return mapFormat;
    }

    public void setMapFormat(String mapFormat)
    {
        this.mapFormat = mapFormat;
    }

    public String getXsdName()
    {
        return xsdName;
    }

    public void setXsdName(String xsdName)
    {
        this.xsdName = xsdName;
    }

    public String getConversionModel()
    {
        return conversionModel;
    }

    public void setConversionModel(String conversionModel)
    {
        this.conversionModel = conversionModel;
    }

    public int getCurrentPass()
    {
        return currentPass;
    }

    public void setCurrentPass(int currentPass)
    {
        this.currentPass = currentPass;
    }

    public int getTotalPass()
    {
        return totalPass;
    }

    public void setTotalPass(int totalPass)
    {
        this.totalPass = totalPass;
    }

    public Map<String, Object> getFormData()
    {
        return formData;
    }

    public int[] getCellStatus()
    {
        return cellStatus;
    }

    public void setCellStatus(int[] cellStatus)
    {
        this.cellStatus = cellStatus;
    }

    public int[] getCellGrade()
    {
        return cellGrade;
    }

    public void setCellGrade(int[] cellGrade)
    {
        this.cellGrade = cellGrade;
    }

    public void generateContent()
    {
        setFileName(stripId);
        formData.put(TiEmapConstant.STRIP_ID, stripId);
        fillDataIfNoEmpty(TiEmapConstant.MANUFACTURING_AREA, getManufacturingArea());
        fillDataIfNoEmpty(TiEmapConstant.DATE, getDate());
        fillDataIfNoEmpty(TiEmapConstant.TOOL_ID, getEqId());
        fillDataIfNoEmpty(TiEmapConstant.LOT_ID, getLotId());
        fillDataIfNoEmpty(TiEmapConstant.DEVICE, getDevice());
        formData.put(TiEmapConstant.ORIGIN_LOCATION, originLocation);
        formData.put(TiEmapConstant.ROWS, rows);
        formData.put(TiEmapConstant.COLUMNS, columns);
        generateCellValue(TiEmapConstant.CELL_GRADE, cellGrade, rows, columns);
        generateCellValue(TiEmapConstant.CELL_STATUS, cellStatus, rows, columns);
    }

    public void generateContentXml()
    {
        setFileName(getStripId());
        formData.put(TiEmapConstant.STRIP_MAP_XML, getStripMapXml());
    }

    private void fillDataIfNoEmpty(String dataKey, String dataValue)
    {
        if (dataValue.length() > 0)
        {
            formData.put(dataKey, dataValue);
        }
    }

    public void generateCellValue(String description, int[] cellValues, int rows, int columns)
    {
        for (int i = 0; i < rows; i++)
        {
            StringBuilder stringBuilder = new StringBuilder();
            for (int j = 0; j < columns; j++)
            {
                int index = i * columns + j;

                if (index < cellValues.length)
                {
                    stringBuilder.append(cellValues[index]);
                }
                else
                {
                    stringBuilder.append(""); // Or any default value
                }

                if (j < columns - 1)
                {
                    stringBuilder.append(",");
                }
            }

            formData.put(description + "." + (i + 1), stringBuilder.toString());
        }
    }

    public String getStripId()
    {
        return stripId;
    }

    public void setStripId(String stripId)
    {
        this.stripId = stripId;
    }

    public void setOriginLocation(int originLocation)
    {
        this.originLocation = originLocation;
    }

    public void setRows(int rows)
    {
        this.rows = rows;
    }

    public void setColumns(int columns)
    {
        this.columns = columns;
    }

    public String getManufacturingArea()
    {
        return manufacturingArea;
    }

    public void setManufacturingArea(String manufacturingArea)
    {
        this.manufacturingArea = manufacturingArea;
    }

    public String getEqId()
    {
        return eqId;
    }

    public void setEqId(String eqId)
    {
        this.eqId = eqId;
    }

    public String getDevice()
    {
        return device;
    }

    public void setDevice(String device)
    {
        this.device = device;
    }

    public String getDate()
    {
        return date;
    }

    public void setDate(String date)
    {
        this.date = date;
    }

    public String getLotId()
    {
        return lotId;
    }

    public void setLotId(String lotId)
    {
        this.lotId = lotId;
    }

    public String getStripMapXml()
    {
        return stripMapXml;
    }

    public void setStripMapXml(String stripMapXml)
    {
        this.stripMapXml = stripMapXml;
    }
}
