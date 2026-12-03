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

package emap.EmapGetStripBinCodes

import de.znt.pac.TiEmapConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.emap.EmapService
import de.znt.services.emap.operation.GetStripBinCodesRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external EMAP service to retrieve bin code information for a specific strip.<br/><br/>
It constructs a <b>GetStripBinCodesRequest</b> with parameters such as strip ID, manufacturing area, current pass, and total pass. 
The response is processed to extract various details, including the strip ID, manufacturing area, bin code counts, and bin codes. 
These values are then stored in a result map and returned for further use.
''')
class EmapGetStripBinCodes_1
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
        def mfgArea = parameters.get(TiEmapConstant.MFG_AREA)
        def currentPass = parameters.get(TiEmapConstant.CURRENT_PASS)
        def totalPass = parameters.get(TiEmapConstant.TOTAL_PASS)

        def request = new GetStripBinCodesRequest(stripId as String)
        if (mfgArea != null)
        {
            request.setMfgArea(mfgArea as String)
        }
        if (currentPass != null)
        {
            request.setCurrentPass(currentPass as int)
        }
        if (totalPass != null)
        {
            request.setTotalPass(totalPass as int)
        }
        def response = emapService.getStripBinCodes(request)
        def result = new HashMap<String, Object>()
        result.put(TiEmapConstant.STRIP_ID, response.getStripId())
        result.put(TiEmapConstant.MFG_AREA, response.getMfgArea())
        result.put(TiEmapConstant.TOTAL_BIN_CODE_COUNT, response.getTotalBinCodeCount())
        result.put(TiEmapConstant.BIN_CODE_COUNT, response.getBinCodeCount())
        result.put(TiEmapConstant.BIN_CODES, response.getBinCodes())
        result.put(TiEmapConstant.IN_BIN_CODE_COUNT, response.getInBinCodeCount())
        result.put(TiEmapConstant.OUT_BIN_CODE_COUNT, response.getOutBinCodeCount())
        result.put(TiEmapConstant.IN_BIN_CODES, response.getInBinCodes())
        result.put(TiEmapConstant.OUT_BIN_CODES, response.getOutBinCodes())

        return result
    }
}