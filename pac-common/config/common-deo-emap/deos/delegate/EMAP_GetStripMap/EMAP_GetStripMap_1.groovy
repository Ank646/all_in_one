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

package delegate.EMAP_GetStripMap

import de.znt.pac.TiConfig
import de.znt.pac.TiEmapConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.services.emap.operation.schema.E142StripMapData
import de.znt.services.emap.operation.schema.G84StripMapData
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EMAP
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to the <b>eMap</b> outbound trigger for downloading StripMap for a strip
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EMAP.TRIGGER_GET_STRIP_MAP, category = TiOutbound.CATEGORY_EMAP, provider = TiOutbound.PROVIDER)
    ])
class EMAP_GetStripMap_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EMAP")
    TiOutbound_EMAP tiOutbound

    @DeoBinding(id = "StripId")
    String stripId = "BAGFCPC203300514"

    @DeoBinding(id = "MapFormat")
    String mapFormat = TiConfig.getEMapStripMapFormat()

    @DeoBinding(id = "CurrentPass")
    int currentPass = 1

    @DeoBinding(id = "TotalPass")
    int totalPass = 1

    @DeoBinding
    String conversionModel = ""

    @DeoExecute
    public void execute()
    {
        def parameters = new HashMap<String, Object>();
        parameters.put(TiEmapConstant.STRIP_ID, stripId)
        parameters.put(TiEmapConstant.MAP_FORMAT, mapFormat)
        parameters.put(TiEmapConstant.CURRENT_PASS, currentPass)
        parameters.put(TiEmapConstant.TOTAL_PASS, totalPass)
        parameters.put(TiEmapConstant.CONVERSION_MODEL, conversionModel)

        def result = tiOutbound.handleGetStripMap(parameters)
        def stripMap = result.get(TiEmapConstant.STRIP_MAP)
        if (stripMap != null)
        {
            logger.info(stripMap)
        }
        def stripMapData = result.get(TiEmapConstant.STRIP_MAP_DATA)
        if (stripMapData != null)
        {
            if (stripMapData instanceof E142StripMapData)
            {
                stripMapData.getSubstrateMaps().each {it ->
                    def binCodes = it.getOverlay().getBinCodeMap().getBinCodes()
                    binCodes.each {binCode ->
                        binCode.getBinCodeList() each {item ->
                            logger.info(item)
                        }
                    }
                }
            }
            else if (stripMapData instanceof G84StripMapData)
            {
                def cells = stripMapData.getCells()
                def cell = cells.get("1")
                def grade = cell.getCellGrade()
                def status = cell.getCellStatus()
                logger.info(grade[1] + " : " + status[1])
            }
        }
    }
}