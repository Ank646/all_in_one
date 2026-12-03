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

package atwish.AtWishGetFrameIds

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.atwish.AtWishConstant
import de.znt.services.atwish.AtWishService
import de.znt.services.atwish.operation.GetFrameIdsRequest
import de.znt.services.atwish.operation.schema.Frame
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external ATWish service to retrieve frame IDs for given wafer IDs.<br/><br/>
It constructs a <b>GetFrameIdsRequest</b> with a list of wafer IDs.
The response is processed to extract result status and frame mappings (waferId to frameId).
These values are then stored in a result map and returned for further use.
''')
class AtWishGetFrameIds_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "AtWishService")
    AtWishService atWishService

    @DeoBinding(id = "WaferIds")
    List<String> waferIds

    @DeoExecute(result = "Result")
    public Map execute()
    {
        def request = new GetFrameIdsRequest()
        request.setWaferIds(waferIds as List<String>)
        request.generateResourcePath()

        def response = atWishService.getFrameIds(request)
        def result = new HashMap<String, Object>()

        result.put("isSuccessful", response.isSuccessful())
        result.put(AtWishConstant.RESULT, response.getResult())
        result.put(AtWishConstant.STATUS, response.getStatus())

        if (response.getFrames() != null)
        {
            def frameList = new ArrayList<Map<String, String>>()
            response.getFrames().each { Frame frame ->
                def frameMap = new HashMap<String, String>()
                frameMap.put(AtWishConstant.WAFER_ID, frame.getWaferId())
                frameMap.put(AtWishConstant.FRAME_ID, frame.getFrameId())
                frameList.add(frameMap)
            }
            result.put(AtWishConstant.FRAMES, frameList)
        }

        if (!response.isSuccessful())
        {
            result.put("errorMessage", response.getErrorMessage())
        }

        return result
    }
}
