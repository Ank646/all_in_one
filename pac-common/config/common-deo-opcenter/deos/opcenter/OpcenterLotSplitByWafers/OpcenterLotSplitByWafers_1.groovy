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

package opcenter.OpcenterLotSplitByWafers

import de.znt.camstar.semisuite.service.dto.LotSplitByWafersRequest
import de.znt.discretemfg.domainobject.material.Item
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiItemWrapper
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterLotSplitByWafers_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    LinkedHashMap parameters

    @DeoExecute(result = "Result")
    public LinkedHashMap execute()
    {
        def sourceContainer = parameters.get(DeoConstant.PARAM_SOURCE_CONTAINER) as String
        def sourceCarrier = parameters.get(DeoConstant.PARAM_SOURCE_CARRIER) as String
        def targetCarrier = parameters.get(DeoConstant.PARAM_TARGET_CARRIER) as String
        def items = parameters.get(DeoConstant.PARAM_WAFER_ITEMS) as List<Item>

        def request = new LotSplitByWafersRequest()
        request.getInputData().setContainer(sourceContainer)

        def details = request.getInputData().initDetails()
        def detailsItem = details.addDetailsItem()
        def detailsItemCarrier = detailsItem.initNameChildParameter("Carrier")
        detailsItemCarrier.setValue(targetCarrier)

        def totalNdpw = 0
        def wafers = request.getInputData().initWafers()
        items.forEach {item ->
            {
                def wafersItem = wafers.addWafersItem()
                def waferNumber = item.getItemNumber()
                wafersItem.setWaferNumber(waferNumber) // Mandatory

                def waferScribe = item.getScribeId()
                if (waferScribe != null && waferScribe.length() > 0)
                {
                    wafersItem.setWaferScribeNumber(waferScribe)
                }

                def tiItemWrapper = new TiItemWrapper(item)
                def targetSlot = tiItemWrapper.getSortingTargetSlot("%03d")
                if (targetSlot != null && targetSlot.length() > 0)
                {
                    def slotNumber = wafersItem.initChildParameter(DeoConstant.PARAM_SLOT_NUMBER)
                    slotNumber.setValue(targetSlot)
                }

                def toWaferScribe = item.getToolScribeId()
                if (toWaferScribe != null && toWaferScribe.length() > 0)
                {
                    wafersItem.setToWaferScribeNumber(toWaferScribe)
                }

                totalNdpw += Integer.parseInt(tiItemWrapper.getNDPW())
                wafersItem.setNDPW(tiItemWrapper.getNDPW())
            }
        }
        def standbyQty = detailsItem.initChildParameter("StandbyQty")
        standbyQty.setValue(totalNdpw + "")

        def response = cCamstarService.lotSplitByWafers(request)
        def childLotId = ""
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }
        else
        {
            def msg = response.getResponseData().getCompletionMsg()
            def childLotIndex = msg.lastIndexOf(":")
            childLotId = msg.substring(childLotIndex + 2).trim()
        }

        def result = new LinkedHashMap()
        result.put(DeoConstant.PARAM_CHILD_LOT_ID, childLotId)
        return result
    }
}