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

package opcenter.OpcenterTiWfrExchComplete

import de.znt.camstar.custom.service.TiWfrExchCompleteRequest
import de.znt.camstar.custom.service.dto.TiWfrExchCompleteRequestDto
import de.znt.pac.DeoConstant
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

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to complete a wafer exchange process for a specified container and selection ID.<br/><br/>
It constructs a <b>TiWfrExchCompleteRequest</b> and populates it with the necessary input data, including the container ID, selection ID, wafer exchanger, and wafer exchanger cancel details. 
The DEO iterates over the item details and split details provided, setting each relevant field only if it has a value, to prepare the request.
''')
class OpcenterTiWfrExchComplete_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    MessageManager messageManager

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    Map parameters

    @DeoExecute
    public void execute()
    {
        def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID) as String
        def selectionId = parameters.get(DeoConstant.PARAM_SELECTION_ID) as String
        def waferExchanger = parameters.get(DeoConstant.PARAM_WAFER_EXCHANGER) as String
        def wfrExchangerCancel = parameters.get(DeoConstant.PARAM_WAFER_EXCHANGER_CANCEL) as String
        def itemDetail = parameters.get(DeoConstant.PARAM_ITEM_DETAIL) as List<TiWfrExchCompleteRequestDto.InputData.ItemDetail.ItemDetailItem>
        def splitDetail = parameters.get(DeoConstant.PARAM_SPLIT_DETAIL) as List<TiWfrExchCompleteRequestDto.InputData.SplitDetail.SplitDetailItem>

        def request = new TiWfrExchCompleteRequest()
        request.getInputData().setContainer(containerId)
        request.getInputData().setSelectionId(selectionId)
        request.getInputData().setWaferExchanger(waferExchanger)
        request.getInputData().setWfrExchgerCancel(wfrExchangerCancel)

        if (!wfrExchangerCancel.equalsIgnoreCase("True"))
        {
            itemDetail.each {it ->
                def itemDetailItem = request.getInputData().getItemDetail().addItemDetailItem()
                if (it.getSplitSequence() != null && it.getSplitSequence().length() > 0)
                {
                    itemDetailItem.setSplitSequence(it.getSplitSequence())
                }
                if (it.getWaferScribeNumber() != null && it.getWaferScribeNumber().length() > 0)
                {
                    itemDetailItem.setToWaferScribeNumber(it.getToWaferScribeNumber())
                }
                if (it.getToWaferSetID() != null && it.getToWaferSetID().length() > 0)
                {
                    itemDetailItem.setToWaferSetID(it.getToWaferSetID())
                }
                if (it.getWaferScribeNumber() != null && it.getWaferScribeNumber().length() > 0)
                {
                    itemDetailItem.setWaferScribeNumber(it.getWaferScribeNumber())
                }
                if (it.getWaferNumber() != null && it.getWaferNumber().length() > 0)
                {
                    itemDetailItem.setWaferNumber(it.getWaferNumber())
                }
                if (it.getToContainerName() != null && it.getToContainerName().length() > 0)
                {
                    itemDetailItem.setToContainerName(it.getToContainerName())
                }
            }

            splitDetail.each {it ->
                def splitDetailItem = request.getInputData().getSplitDetail().addSplitDetailItem()
                if (it.getSplitSequence() != null && it.getSplitSequence().length() > 0)
                {
                    splitDetailItem.setSplitSequence(it.getSplitSequence())
                }
                if (it.getToContainerName() != null && it.getToContainerName().length() > 0)
                {
                    splitDetailItem.setToContainerName(it.getToContainerName())
                }
                if (it.getToCarrier() != null && it.getToCarrier().length() > 0)
                {
                    splitDetailItem.setToCarrier(it.getToCarrier())
                }
                if (it.getToWaferSetID() != null && it.getToWaferSetID().length() > 0)
                {
                    splitDetailItem.setToWaferSetID(it.getToWaferSetID())
                }
            }
        }
        else
        {
            request.getInputData().removeChildNodeList("ItemDetail")
            request.getInputData().removeChildNodeList("SplitDetail")
        }

        def response = cCamstarService.sendTiWfrExchComplete(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg())
        if (wfrExchangerCancel.equalsIgnoreCase("true"))
        {
            message = TiUtils.createSuccessMessage(messageManager, "Wafer Exchanger Cancel successful")
        }
        messageManager.addMessage(message)
    }
}