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

package emap.EmapSplitStrip

import de.znt.pac.TiEmapConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.emap.EmapService
import de.znt.services.emap.operation.SplitStripRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external eMap service to split a strip from a source lot to a destination lot.<br/><br/>
It constructs a <b>SplitStripRequest</b> with parameters such as action, source lot, destination lot, area log point, sender, debug mode, and a list of strips. 
The response is processed to extract the source lot and destination lot information. 
These values are then stored in a result map and returned for further use.
''')
class EmapSplitStrip_1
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
        def action = parameters.get(TiEmapConstant.ACTION)
        def srcLot = parameters.get(TiEmapConstant.SRC_LOT)
        def destLot = parameters.get(TiEmapConstant.DEST_LOT)
        def areaLogppt = parameters.get(TiEmapConstant.AREA_LOGPT)
        def sender = parameters.get(TiEmapConstant.SENDER)
        def debug = parameters.get(TiEmapConstant.DEBUG)
        def stripList = parameters.get(TiEmapConstant.STRIP_LIST)

        def request = new SplitStripRequest()
        if (action != null)
        {
            request.setAction(action as String)
        }
        if (srcLot != null)
        {
            request.setSrcLot(srcLot as String)
        }
        if (destLot != null)
        {
            request.setDestLot(destLot as String)
        }
        if (areaLogppt != null)
        {
            request.setAreaLogpt(areaLogppt as String)
        }
        if (sender != null)
        {
            request.setSender(sender as String)
        }
        if (debug != null)
        {
            request.setDebug(debug as boolean)
        }
        if (stripList != null)
        {
            request.setStripList(stripList as List<String>)
        }
        def response = emapService.splitStrip(request)
        def result = new HashMap<String, Object>()
        result.put(TiEmapConstant.SRC_LOT, response.getSrcLot())
        result.put(TiEmapConstant.DEST_LOT, response.getDestLot())

        return result
    }
}