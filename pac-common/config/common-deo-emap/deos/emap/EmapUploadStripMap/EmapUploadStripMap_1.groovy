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

package emap.EmapUploadStripMap

import de.znt.pac.TiEmapConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.emap.EmapService
import de.znt.services.emap.operation.UploadStripMapRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external eMap service to upload a strip map.<br/><br/>
It constructs an <b>UploadStripMapRequest</b> with various parameters such as strip ID, rows, columns, origin location, map format, XSD name, conversion model, current pass, total pass, cell grade, cell status, manufacturing area, date, tool ID, lot ID, and device. 
The response is processed to extract details such as status, message, strip ID, lot ID, manufacturing area, and strip sequence. 
These values are then stored in a result map and returned for further use.
''')
class EmapUploadStripMap_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "EmapService")
    EmapService emapService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Result")
    public Map execute()
    {
        def stripId = parameters.get(TiEmapConstant.STRIP_ID)
        def rows = parameters.get(TiEmapConstant.ROWS)
        def columns = parameters.get(TiEmapConstant.COLUMNS)
        def originLocation = parameters.get(TiEmapConstant.ORIGIN_LOCATION)
        def mapFormat = parameters.get(TiEmapConstant.MAP_FORMAT)
        def xsdName = parameters.get(TiEmapConstant.XSD_NAME)
        def conversionModel = parameters.get(TiEmapConstant.CONVERSION_MODEL)
        def currentPass = parameters.get(TiEmapConstant.CURRENT_PASS)
        def totalPass = parameters.get(TiEmapConstant.TOTAL_PASS)
        def cellGrade = parameters.get(TiEmapConstant.CELL_GRADE)
        def cellStatus = parameters.get(TiEmapConstant.CELL_STATUS)
        def manufacturingArea = parameters.get(TiEmapConstant.MANUFACTURING_AREA)
        def date = parameters.get(TiEmapConstant.DATE)
        def eqId = parameters.get(TiEmapConstant.EQ_ID)
        def lotId = parameters.get(TiEmapConstant.LOT_ID)
        def device = parameters.get(TiEmapConstant.DEVICE)

        def request = new UploadStripMapRequest()
        if (mapFormat != null)
        {
            request.setMapFormat(mapFormat as String)
        }
        if (xsdName != null)
        {
            request.setXsdName(xsdName as String)
        }
        if (conversionModel != null)
        {
            request.setConversionModel(conversionModel as String)
        }
        if (currentPass != null)
        {
            request.setCurrentPass(currentPass as int)
        }
        if (totalPass != null)
        {
            request.setTotalPass(totalPass as int)
        }
        if (manufacturingArea != null)
        {
            request.setManufacturingArea(manufacturingArea as String)
        }
        if (date != null)
        {
            request.setDate(date as String)
        }
        if (eqId != null)
        {
            request.setEqId(eqId as String)
        }
        if (lotId != null)
        {
            request.setLotId(lotId as String)
        }
        if (device != null)
        {
            request.setDevice(device as String)
        }
        request.setStripId(stripId as String)
        request.setRows(rows as int)
        request.setColumns(columns as int)
        request.setOriginLocation(originLocation as int)
        request.setCellGrade(cellGrade as int[])
        request.setCellStatus(cellStatus as int[])
        request.generateContent() //must
        def response = emapService.uploadStripMap(request)
        def result = new HashMap<String, Object>()
        result.put(TiEmapConstant.STATUS, response.getStatus())
        result.put(TiEmapConstant.MESSAGE, response.getMessage())
        result.put(TiEmapConstant.STRIP_ID, response.getStripId())
        result.put(TiEmapConstant.LOT_ID, response.getLotId())
        result.put(TiEmapConstant.MFG_AREA, response.getMfgArea())
        result.put(TiEmapConstant.STRIP_SEQ, response.getStripSeq())

        return result
    }
}