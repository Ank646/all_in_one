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

package opcenter.OpcenterQueryWaferCarrierSlotMap

import de.znt.camstar.custom.service.QueryWaferCarrierSlotMapRequest
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterQueryWaferCarrierSlotMap_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    String carrierId

    @DeoExecute(result = "Map")
    public Map execute()
    {
        def result = new HashMap()
        def request = new QueryWaferCarrierSlotMapRequest(carrierId)
        def response = cCamstarService.queryWaferCarrierSlotMap(request)
        result.put(DeoConstant.PARAM_RESPONSE, response)

        //        def responseData = response.getResponseData()
        //        def containerItems = responseData.getContainers().containersItems
        //        def lotWaferItems = responseData.getLotWafers().lotWafersItems
        //        def slotMapItems = responseData.getSlotMapSelection().slotMapSelectionItems
        //        result.put("Containers", containerItems)
        //        result.put("LotWafers", lotWaferItems)
        //        result.put("SlotMapDetails", slotMapItems)
        return result
    }
}