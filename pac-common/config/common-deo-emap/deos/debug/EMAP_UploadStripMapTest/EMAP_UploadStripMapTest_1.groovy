/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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

package debug.EMAP_UploadStripMapTest

import de.znt.pac.TiConfig
import de.znt.pac.TiEmapConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.util.TiUtils
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EMAP
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO delegates the request to the <b>eMap</b> outbound trigger for uploading strip map information.<br/><br/>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EMAP.TRIGGER_UPLOAD_STRIP_MAP, category = TiOutbound.CATEGORY_EMAP, provider = TiOutbound.PROVIDER)
    ])
class EMAP_UploadStripMapTest_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EMAP")
    TiOutbound_EMAP tiOutbound

    @DeoBinding(id = "StripId")
    String stripId = "TEST21T2010100270"

    @DeoBinding(id = "Rows")
    int rows = 4

    @DeoBinding(id = "Columns")
    int columns = 10

    @DeoBinding(id = "OriginLocation")
    int originLocation = 2

    @DeoBinding(id = "MapFormat")
    String mapFormat = TiConfig.getEMapStripMapFormat()

    @DeoBinding(id = "XsdName")
    String xsdName = ""

    @DeoBinding(id = "ConversionModel")
    String conversionModel = ""

    @DeoBinding(id = "CurrentPass")
    int currentPass = 1

    @DeoBinding(id = "TotalPass")
    int totalPass = 1

    @DeoBinding(id = "CellGrade")
    Integer[] cellGrade = [1, 1, 1, 1, 1, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1]

    @DeoBinding(id = "CellStatus")
    Integer[] cellStatus = [0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 3, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0]

    @DeoBinding(id = "ManufacturingArea")
    String manufacturingArea = "WireBond-4055"

    @DeoBinding(id = "ToolId")
    String toolId = "KNSL434"

    @DeoBinding(id = "LotId")
    String lotId = "PF99999K999"

    @DeoBinding(id = "Device")
    String device = "LM324MX/NOPB"

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap<String, Object>();
        parameters.put(TiEmapConstant.STRIP_ID, stripId)
        parameters.put(TiEmapConstant.ROWS, rows)
        parameters.put(TiEmapConstant.COLUMNS, columns)
        parameters.put(TiEmapConstant.ORIGIN_LOCATION, originLocation)
        parameters.put(TiEmapConstant.MAP_FORMAT, mapFormat)
        parameters.put(TiEmapConstant.XSD_NAME, xsdName)
        parameters.put(TiEmapConstant.CONVERSION_MODEL, conversionModel)
        parameters.put(TiEmapConstant.CURRENT_PASS, currentPass)
        parameters.put(TiEmapConstant.TOTAL_PASS, totalPass)
        parameters.put(TiEmapConstant.CELL_GRADE, cellGrade)
        parameters.put(TiEmapConstant.CELL_STATUS, cellStatus)
        parameters.put(TiEmapConstant.MANUFACTURING_AREA, manufacturingArea)
        parameters.put(TiEmapConstant.DATE, TiUtils.getFormattedDateStripMapFileContent(System.currentTimeMillis()))
        parameters.put(TiEmapConstant.TOOL_ID, toolId)
        parameters.put(TiEmapConstant.LOT_ID, lotId)
        parameters.put(TiEmapConstant.DEVICE, device)

        def result = tiOutbound.handleUploadStripMap(parameters)
        def get = result.get(TiEmapConstant.LOT_ID) as String
        if (get != null)
        {
            logger.info(get)
        }
    }
}