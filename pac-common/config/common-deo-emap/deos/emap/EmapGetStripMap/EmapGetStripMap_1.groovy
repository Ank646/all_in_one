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

package emap.EmapGetStripMap

import de.znt.pac.TiConfig
import de.znt.pac.TiEmapConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.services.emap.EmapService
import de.znt.services.emap.operation.GetStripMapRequest
import de.znt.services.emap.operation.GetStripMapResponseInPlainText
import de.znt.services.emap.operation.GetStripMapResponseInXML
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import jakarta.ws.rs.core.MediaType

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external eMap service to retrieve the strip map for a specific strip ID.<br/><br/>
It constructs a <b>GetStripMapRequest</b> with parameters such as strip ID, map format, current pass, and total pass. 
The response is processed based on the configured strip map format (E142 or plain text). 
The resulting strip map and strip map data are stored in a result map and returned for further use. 
If the response indicates a failure, an error is logged and an exception is thrown.
''')
class EmapGetStripMap_1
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
        def mapFormat = parameters.get(TiEmapConstant.MAP_FORMAT)
        def currentPass = parameters.get(TiEmapConstant.CURRENT_PASS)
        def totalPass = parameters.get(TiEmapConstant.TOTAL_PASS)
        def conversionModel = parameters.get(TiEmapConstant.CONVERSION_MODEL)

        MediaType mediaType;
        if (TiConfig.getEMapStripMapFormat().equalsIgnoreCase("E142"))
        {
            mediaType = MediaType.APPLICATION_XML_TYPE
        }
        else
        {
            mediaType = MediaType.TEXT_PLAIN_TYPE
        }
        def request = new GetStripMapRequest(stripId as String, mediaType)
        if (mapFormat != null)
        {
            request.setMapFormat(mapFormat as String)
        }
        if (currentPass != null)
        {
            request.setCurrentPass(currentPass as int)
        }
        if (totalPass != null)
        {
            request.setTotalPass(totalPass as int)
        }
        if (conversionModel != null)
        {
            request.setConversionModel(conversionModel as String)
        }
        def response = emapService.getStripMap(request)

        if (!response.isSuccessful())
        {
            String errorDescription = response.getErrorMessage()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def result = new HashMap<String, Object>()
        if (TiConfig.getEMapStripMapFormat().equalsIgnoreCase("E142"))
        {
            result.put(TiEmapConstant.STRIP_MAP, ((GetStripMapResponseInXML) response).getStripMap())
            result.put(TiEmapConstant.STRIP_MAP_DATA, ((GetStripMapResponseInXML) response).getE142StripMapData())
        }
        else
        {
            result.put(TiEmapConstant.STRIP_MAP, ((GetStripMapResponseInPlainText) response).getStripMap())
            result.put(TiEmapConstant.STRIP_MAP_DATA, ((GetStripMapResponseInPlainText) response).getG84StripMapData())
        }

        return result
    }
}