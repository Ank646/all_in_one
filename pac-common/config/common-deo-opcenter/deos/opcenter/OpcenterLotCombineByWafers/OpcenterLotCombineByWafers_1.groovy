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

package opcenter.OpcenterLotCombineByWafers

import de.znt.camstar.semisuite.service.dto.TiLotCombineByWafersRequest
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
class OpcenterLotCombineByWafers_1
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
        def targetLot = parameters.get(DeoConstant.PARAM_TARGET_LOT) as String
        def targetCarrier = parameters.get(DeoConstant.PARAM_TARGET_CARRIER) as String
        def fromContainer = parameters.get(DeoConstant.PARAM_SOURCE_CONTAINERS) as String[]
        List<Item> items = parameters.get(DeoConstant.PARAM_WAFER_ITEMS) as List<Item>

        def request = new TiLotCombineByWafersRequest(targetLot, fromContainer)
        request.setCarrier(targetCarrier)
        request.setIsHorizon("True")
        fromContainer.each {container ->
            {
                def containersItem = request.getContainers().addContainersItem()
                containersItem.setContainer(container)
            }
        }
        items.each {item ->
            {
                def itemWrapper = new TiItemWrapper(item)
                def containerId = itemWrapper.getContainerId()
                def toolScribeId = item.getToolScribeId()
                def scribeId = ""
                if (toolScribeId.length() > 0)
                {
                    scribeId = toolScribeId
                }
                else
                {
                    scribeId = item.getScribeId()
                }
                if (containerId.length() > 0 && itemWrapper.getSortingTargetSlot() != -1)
                {
                    def wafersItem = request.getInputData().getWafers().addWafersItem()
                    wafersItem.setWaferScribeNumber(scribeId)
                    wafersItem.setFromContainer(containerId)
                    wafersItem.setNDPW(itemWrapper.getNDPW())
                }

                def slotMapDetails = request.getSlotMapDetails()
                def slotMapDetailsItem1 = slotMapDetails.addSlotMapDetailsItem()
                def inputSlotNo = item.getId()
                def itemNumber = item.getItemNumber()

                slotMapDetailsItem1.setSlotNumber(String.valueOf(inputSlotNo))
                slotMapDetailsItem1.setWaferNumber(itemNumber)
                slotMapDetailsItem1.setStatus("UP")
                slotMapDetailsItem1.setWaferScribeNumber(scribeId)
            }
        }

        def response = cCamstarService.sendTiLotCombineByWafersRequest(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def result = new LinkedHashMap()
        return result
    }
}