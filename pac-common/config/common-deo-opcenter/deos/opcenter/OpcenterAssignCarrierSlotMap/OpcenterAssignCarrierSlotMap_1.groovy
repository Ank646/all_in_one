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

package opcenter.OpcenterAssignCarrierSlotMap

import de.znt.camstar.custom.service.CarrierAssignSlotMapRequest
import de.znt.discretemfg.domainobject.material.Carrier
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.CCamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory
import de.znt.pac.DeoConstant

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to set up lot carriers for a given container.<br/><br/>
It constructs a <b>TiLotCarriersSetupRequest</b> and sends the request to Opcenter. 
If the response is unsuccessful, it logs the error and throws a <b>DeoExecutionException</b> with the error description. 
If successful, it updates the process job by removing all existing carriers and adding the new carriers from the magazine list.
''')
class OpcenterAssignCarrierSlotMap_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding(id = "CCamstarService")
    private CCamstarService camstarService

    @DeoExecute(input = ["Carrier", "ContainerList", "Parameters"])
    public void execute(Carrier carrier, List<TiContainer> containerList, Map<String, Object> parameters)
    {
        def containerIdList = new ArrayList<String>();
        for (def container : containerList)
        {
            containerIdList.add(container.getId())
        }
        def slotNumberList = new ArrayList<String>()
        def slotContainerList = new ArrayList<String>()
        def slotWaferNumberList = new ArrayList<String>()
        def slotWaferScribeList = new ArrayList<String>()

        for (int i = 1; i <= TiConfig.getWaferCarrierCapacity(); i++)
        {
            String slotNumber = "0000" + i.toString()
            slotNumber = slotNumber.substring(slotNumber.length()-TiConfig.getWaferCarrierSlotLength())
            slotNumberList.add(slotNumber)

            String slotContainer = parameters.get(DeoConstant.PARAM_CARRIER_SLOT_CONTAINER + slotNumber)
            slotContainerList.add(slotContainer)

            String slotWaferNumber = parameters.get(DeoConstant.PARAM_CARRIER_SLOT_WAFER_NUMBER + slotNumber)
            slotWaferNumberList.add(slotWaferNumber)

            String slotWaferScribe = parameters.get(DeoConstant.PARAM_CARRIER_SLOT_WAFER_SCRIBE + slotNumber)
            slotWaferScribeList.add(slotWaferScribe)
        }

        def request = new CarrierAssignSlotMapRequest(carrier.getId(), containerIdList, slotNumberList, slotContainerList, slotWaferNumberList, slotWaferScribeList)
        def response = camstarService.assignCarrierSlotMap(request)

        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), carrier.getId())
        messageManager.addMessage(message)
    }
}