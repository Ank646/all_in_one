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

package emap.EmapGetLotStripMapInfo

import de.znt.pac.TiEmapConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.emap.EmapService
import de.znt.services.emap.operation.GetLotStripMapInfoRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external eMap service to retrieve strip map information for a specific lot.<br/><br/>
It constructs a <b>GetLotStripMapInfoRequest</b> with parameters such as lot ID, manufacturing area, include bin codes, include scrap, scrap only, current pass, and total pass. 
The response is processed to extract various details, including the lot, manufacturing area, bin code counts, bin codes, and strip information. 
These values are then stored in a result map and returned for further use.
''')
class EmapGetLotStripMapInfo_1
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
        def lotId = parameters.get(TiEmapConstant.LOT_ID)
        def mfgArea = parameters.get(TiEmapConstant.MFG_AREA)
        def includeBinCodes = parameters.get(TiEmapConstant.INCLUDE_BIN_CODES)
        def includeScrap = parameters.get(TiEmapConstant.INCLUDE_SCRAP)
        def scrapOnly = parameters.get(TiEmapConstant.SCRAP_ONLY)
        def currentPass = parameters.get(TiEmapConstant.CURRENT_PASS)
        def totalPass = parameters.get(TiEmapConstant.TOTAL_PASS)

        def request = new GetLotStripMapInfoRequest(lotId as String)
        if (mfgArea != null)
        {
            request.setMfgArea(mfgArea as String)
        }
        if (includeBinCodes != null)
        {
            request.setIncludeBinCodes(includeBinCodes as boolean)
        }
        if (includeScrap != null)
        {
            request.setIncludeScrap(includeScrap as boolean)
        }
        if (scrapOnly != null)
        {
            request.setScrapOnly(scrapOnly as boolean)
        }
        if (currentPass != null)
        {
            request.setCurrentPass(currentPass as int)
        }
        if (totalPass != null)
        {
            request.setTotalPass(totalPass as int)
        }
        def response = emapService.getLotStripMapInfo(request)
        def result = new HashMap<String, Object>()
        result.put(TiEmapConstant.LOT, response.getLot())
        result.put(TiEmapConstant.MFG_AREA, response.getMfgArea())
        result.put(TiEmapConstant.BIN_CODE_COUNT, response.getBinCodeCount())
        result.put(TiEmapConstant.TOTAL_BIN_CODE_COUNT, response.getTotalBinCodeCount())
        result.put(TiEmapConstant.IN_BIN_CODE_COUNT, response.getInBinCodeCount())
        result.put(TiEmapConstant.OUT_BIN_CODE_COUNT, response.getOutBinCodeCount())
        result.put(TiEmapConstant.IN_BIN_CODES, response.getInBinCodes())
        result.put(TiEmapConstant.OUT_BIN_CODES, response.getOutBinCodes())
        result.put(TiEmapConstant.BIN_CODES, response.getBinCodes())
        result.put(TiEmapConstant.STRIPS, response.getStrips())
        result.put(TiEmapConstant.STRIP_COUNT, response.getStripCount())

        return result
    }
}