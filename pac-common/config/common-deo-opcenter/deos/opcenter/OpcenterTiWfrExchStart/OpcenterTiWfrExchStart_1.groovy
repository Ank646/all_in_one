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

package opcenter.OpcenterTiWfrExchStart

import de.znt.camstar.custom.service.TiWfrExchStartRequest
import de.znt.camstar.custom.service.dto.TiWfrExchStartRequestDto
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
This DEO makes an API call to the external Opcenter service to initiate a wafer exchange process for a specified carrier and wafer selection criteria.<br/><br/>
It constructs a <b>TiWfrExchStartRequest</b> object with input data, including carrier ID, selection ID, selection type, and wafer exchanger details.  
The DEO iterates over itemDetail and splitDetail parameters to set the respective properties in the request.
''')
class OpcenterTiWfrExchStart_1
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
        def carrierId = parameters.get(DeoConstant.PARAM_CARRIER_ID) as String
        def selectionId = parameters.get(DeoConstant.PARAM_SELECTION_ID) as String
        def selectionType = parameters.get(DeoConstant.PARAM_SELECTION_TYPE) as String
        def waferExchanger = parameters.get(DeoConstant.PARAM_WAFER_EXCHANGER) as String
        def itemDetail = parameters.get(DeoConstant.PARAM_ITEM_DETAIL) as List<TiWfrExchStartRequestDto.InputData.ItemDetail.ItemDetailItem>
        def splitDetail = parameters.get(DeoConstant.PARAM_SPLIT_DETAIL) as List<TiWfrExchStartRequestDto.InputData.SplitDetail.SplitDetailItem>

        def request = new TiWfrExchStartRequest()
        if (carrierId != null)
        {
            request.getInputData().setCarrier(carrierId)
        }
        request.getInputData().setSelectionId(selectionId)
        request.getInputData().setSelectionType(selectionType)
        request.getInputData().setWaferExchanger(waferExchanger)

        itemDetail.each {it ->
            def itemDetailItem = request.getInputData().getItemDetail().addItemDetailItem()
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
            if (it.getScheduleData() != null && it.getScheduleData().length() > 0)
            {
                splitDetailItem.setScheduleData(it.getScheduleData())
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

        def response = cCamstarService.sendTiWfrExchStart(request)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }

        def responseData = response.getResponseData()
        def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg())
        messageManager.addMessage(message)
    }
}