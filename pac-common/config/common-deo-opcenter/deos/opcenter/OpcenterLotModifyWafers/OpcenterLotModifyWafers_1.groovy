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

package opcenter.OpcenterLotModifyWafers

import de.znt.camstar.custom.service.dto.QueryLotModifyWafersResponseDto
import de.znt.camstar.semisuite.service.dto.LotModifyWafersRequest
import de.znt.pac.DeoConstant
import de.znt.pac.TiEmapConstant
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
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class OpcenterLotModifyWafers_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    CCamstarService cCamstarService

    @DeoBinding
    MessageManager messageManager

    @DeoBinding
    Map parameters

    @DeoExecute
    public void execute()
    {
        def action = parameters.get(DeoConstant.PARAM_ACTION)
        if (action.equals("RemoveItem"))
        {
            def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID)
            def lotWafersItemsList = parameters.get("LotWafers") as List<QueryLotModifyWafersResponseDto.ResponseData.LotWafers.LotWafersItem>

            def request = new LotModifyWafersRequest()
            request.getInputData().setContainer(containerId as String)
            request.getInputData().initChildParameter("SelectionId").setValue(containerId as String)
            request.getInputData().setUpdateOnly("False")

            lotWafersItemsList.each {item ->
                {
                    def goodQty = item.getGoodQty()
                    def ndpw = item.getNDPW()
                    def requireDataCollection = item.getRequireDataCollection()
                    def requireTracking = item.getRequireTracking()
                    def tiRequireXRay = item.getTIRequireXRay()
                    def tiWaferIdentified = item.getTIWaferIdentified()
                    def txnTimestamp = item.getTxnTimestamp()
                    def userName = item.getUsername()
                    def waferNumber = item.getWaferNumber()
                    def waferScribeNumber = item.getWaferScribeNumber()

                    def wafersItem = request.getInputData().getWafers().addWafersItem()
                    wafersItem.setGoodQty(goodQty)
                    wafersItem.setNDPW(ndpw)
                    wafersItem.setRequireDataCollection(requireDataCollection)
                    wafersItem.setRequireTracking(requireTracking)
                    wafersItem.initChildParameter("TI_RequireXRay").setValue(tiRequireXRay)
                    wafersItem.initChildParameter("TI_WaferIdentified").setValue(tiWaferIdentified)
                    wafersItem.setTxnTimestamp(txnTimestamp)
                    wafersItem.setUsername(userName)
                    wafersItem.setWaferNumber(waferNumber as String)
                    wafersItem.setWaferScribeNumber(waferScribeNumber as String)
                }
            }

            def response = cCamstarService.sendLotModifyWafers(request)
            if (!response.isSuccessful())
            {
                String errorDescription = response.getExceptionData().getErrorDescription()
                logger.error(errorDescription)
                throw new DeoExecutionException(errorDescription)
            }

            def responseData = response.getResponseData()
            def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), containerId.toString())
            messageManager.addMessage(message)
        }
        else if (action.equals("UpdateItemQuantity"))
        {
            def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID)
            def lotWafersItemsList = parameters.get("LotWafers") as List<QueryLotModifyWafersResponseDto.ResponseData.LotWafers.LotWafersItem>

            def request = new LotModifyWafersRequest()
            request.getInputData().setContainer(containerId as String)
            request.getInputData().initChildParameter("SelectionId").setValue(containerId as String)
            request.getInputData().setUpdateOnly("True")

            lotWafersItemsList.each {item ->
                {

                    def ndpw = item.getNDPW()

                    def waferNumber = item.getWaferNumber()
                    def waferScribeNumber = item.getWaferScribeNumber()

                    def wafersItem = request.getInputData().getWafers().addWafersItem()
                    wafersItem.setNDPW(ndpw)
                    wafersItem.setWaferNumber(waferNumber as String)
                    wafersItem.setWaferScribeNumber(waferScribeNumber as String)
                }
            }

            def response = cCamstarService.sendLotModifyWafers(request)
            if (!response.isSuccessful())
            {
                String errorDescription = response.getExceptionData().getErrorDescription()
                logger.error(errorDescription)
                throw new DeoExecutionException(errorDescription)
            }

            def responseData = response.getResponseData()
            def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), containerId.toString())
            messageManager.addMessage(message)
        }
        else if (action.equals("UpdateWaferScribeId"))
        {
            def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID)
            def waferScribeNumber = parameters.get(DeoConstant.PARAM_WAFER_SCRIBE_NUMBER)
            def waferNumber = parameters.get(DeoConstant.PARAM_WAFER_NUMBER) as String
            def newWaferScribeNumber = parameters.get(DeoConstant.PARAM_NEW_WAFER_SCRIBE_NUMBER)
            def tiWaferIdentified = parameters.get(DeoConstant.PARAM_TI_WAFER_IDENTIFIED) as String

            def request = new LotModifyWafersRequest()
            request.getInputData().setContainer(containerId as String)
            request.getInputData().setUpdateOnly("True")
            def wafersItem = request.getInputData().getWafers().addWafersItem()

            wafersItem.setWaferScribeNumber(waferScribeNumber as String)
            wafersItem.setNewWaferScribeNumber(newWaferScribeNumber as String)
            if (waferNumber != null && waferNumber.length() > 0)
            {
                wafersItem.setWaferNumber(waferNumber)
            }
            if (tiWaferIdentified != null && tiWaferIdentified.length() > 0)
            {
                def childParameter = wafersItem.initChildParameter(DeoConstant.PARAM_TI_WAFER_IDENTIFIED)
                childParameter.setValue(tiWaferIdentified)
            }
            if (parameters.containsKey(DeoConstant.PARAM_TI_BYPASS_SCRIBE_VALIDATION))
            {
                request.getInputData().initChildParameter(DeoConstant.PARAM_TI_BYPASS_SCRIBE_VALIDATION).setValue(parameters.get(DeoConstant.PARAM_TI_BYPASS_SCRIBE_VALIDATION) as String)
            }

            def response = cCamstarService.sendLotModifyWafers(request)
            if (!response.isSuccessful())
            {
                String errorDescription = response.getExceptionData().getErrorDescription()
                logger.error(errorDescription)
                throw new DeoExecutionException(errorDescription)
            }

            def responseData = response.getResponseData()
            def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), containerId.toString())
            messageManager.addMessage(message)
        }
        else if (action.equals("UpdateItemAttributes"))
        {
            def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID)

            def request = new LotModifyWafersRequest()
            request.getInputData().setContainer(containerId as String)
            request.getInputData().setUpdateOnly("True")

            def itemList = parameters.get(DeoConstant.PARAM_PARAMETERS) as Map
            for (Map.Entry entry : itemList)
            {
                String itemId = entry.getKey()
                Map itemDetails = entry.getValue() as Map
                for (Map.Entry itemDetail : itemDetails)
                {
                    String itemNumber = itemDetail.getKey()
                    Map paramList = itemDetail.getValue() as Map

                    def wafersItem = request.getInputData().getWafers().addWafersItem()
                    wafersItem.setWaferScribeNumber(itemId)
                    wafersItem.setWaferNumber(itemNumber)

                    for (Map.Entry param : paramList)
                    {
                        String itemAttributeName = param.getKey()
                        String itemAttributeValue = param.getValue()

                        def paramCs = wafersItem.initChildParameter(itemAttributeName)
                        paramCs.setValue(itemAttributeValue)
                    }
                }
            }

            def response = cCamstarService.sendLotModifyWafers(request)
            if (!response.isSuccessful())
            {
                String errorDescription = response.getExceptionData().getErrorDescription()
                if (errorDescription.startsWith("ModifyWafers_E0020"))
                {
                    // Do nothing
                    response.getResponseData().setCompletionMsg("LotModifyWafers successful without changes")
                }
                else
                {
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
            }

            def responseData = response.getResponseData()
            def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), containerId.toString())
            messageManager.addMessage(message)
        }
        else if (action.equals("UpdateItemAttributesByOpcenterId"))
        {
            def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID)

            def request = new LotModifyWafersRequest()
            request.getInputData().setContainer(containerId as String)
            request.getInputData().setUpdateOnly("True")
            if (parameters.containsKey(DeoConstant.PARAM_TI_BYPASS_SCRIBE_VALIDATION))
            {
                request.getInputData().initChildParameter(DeoConstant.PARAM_TI_BYPASS_SCRIBE_VALIDATION).setValue(parameters.get(DeoConstant.PARAM_TI_BYPASS_SCRIBE_VALIDATION) as String)
            }

            def itemList = parameters.get(DeoConstant.PARAM_PARAMETERS) as Map
            for (Map.Entry entry : itemList)
            {
                String itemId = entry.getKey()
                Map paramList = entry.getValue() as Map
                def wafersItem = request.getInputData().getWafers().addWafersItem()
                wafersItem.setLotWafersItem(itemId)
                for (Map.Entry param : paramList)
                {
                    String itemAttributeName = param.getKey()
                    String itemAttributeValue = param.getValue()

                    def paramCs = wafersItem.initChildParameter(itemAttributeName)
                    paramCs.setValue(itemAttributeValue)
                }
            }

            def response = cCamstarService.sendLotModifyWafers(request)
            if (!response.isSuccessful())
            {
                String errorDescription = response.getExceptionData().getErrorDescription()
                if (errorDescription.startsWith("ModifyWafers_E0020"))
                {
                    // Do nothing
                    response.getResponseData().setCompletionMsg("LotModifyWafers successful without changes")
                }
                else
                {
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
            }

            def responseData = response.getResponseData()
            def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), containerId.toString())
            messageManager.addMessage(message)
        }
        else if (action.equals("UpdateItemDummyQty"))
        {
            def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID)
            def map = parameters.get(DeoConstant.PARAM_PARAMETERS) as Map

            def request = new LotModifyWafersRequest()
            request.getInputData().setContainer(containerId as String)
            request.getInputData().setUpdateOnly("True")

            for (Map.Entry entry : map)
            {
                String waferScribeNumber = entry.getKey()
                String[] values = entry.getValue() as String[]

                def wafersItem = request.getInputData().getWafers().addWafersItem()
                wafersItem.setWaferScribeNumber(waferScribeNumber)
                def dummyQtyCs = wafersItem.initChildParameter("TI_DummyQty")
                wafersItem.setWaferNumber(values[0])
                dummyQtyCs.setValue(values[1])
            }

            def response = cCamstarService.sendLotModifyWafers(request)
            if (!response.isSuccessful())
            {
                String errorDescription = response.getExceptionData().getErrorDescription()
                if (errorDescription.startsWith("ModifyWafers_E0020"))
                {
                    // Do nothing
                    response.getResponseData().setCompletionMsg("LotModifyWafers successful without changes")
                }
                else
                {
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
            }

            def responseData = response.getResponseData()
            def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), containerId.toString())
            messageManager.addMessage(message)
        }
        else if (action.equals("UpdateItemGoodQty"))
        {
            def containerId = parameters.get(DeoConstant.PARAM_CONTAINER_ID)
            def map = parameters.get(DeoConstant.PARAM_PARAMETERS) as Map

            def request = new LotModifyWafersRequest()
            request.getInputData().setContainer(containerId as String)
            request.getInputData().setUpdateOnly("True")
            if (parameters.containsKey(DeoConstant.PARAM_TI_BYPASS_SCRIBE_VALIDATION))
            {
                request.getInputData().initChildParameter(DeoConstant.PARAM_TI_BYPASS_SCRIBE_VALIDATION).setValue(parameters.get(DeoConstant.PARAM_TI_BYPASS_SCRIBE_VALIDATION) as String)
            }

            for (Map.Entry entry : map)
            {
                String waferScribeNumber = entry.getKey()
                String[] values = entry.getValue() as String[]

                def wafersItem = request.getInputData().getWafers().addWafersItem()
                wafersItem.setWaferScribeNumber(waferScribeNumber)
                wafersItem.setWaferNumber(values[0])
                wafersItem.setGoodQty(values[1])
            }

            def response = cCamstarService.sendLotModifyWafers(request)
            if (!response.isSuccessful())
            {
                String errorDescription = response.getExceptionData().getErrorDescription()
                logger.error(errorDescription)
                throw new DeoExecutionException(errorDescription)
            }

            def responseData = response.getResponseData()
            def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), containerId.toString())
            messageManager.addMessage(message)
        }
        else if (action.equals("AddItem"))
        {
            def containerId = parameters.get(TiEmapConstant.LOT_ID)
            def ndpw = parameters.get(TiEmapConstant.NDPW) as String
            def goodQty = parameters.get(TiEmapConstant.GOOD_QTY) as String
            def waferNumber = parameters.get(TiEmapConstant.WAFER_NUMBER) as String
            def waferScribeNumber = parameters.get(TiEmapConstant.WAFER_SCRIBE_NUMBER) as String

            def request = new LotModifyWafersRequest()
            request.getInputData().setContainer(containerId as String)
            request.getInputData().setUpdateOnly("True")

            def wafersItem = request.getInputData().getWafers().addWafersItem()
            wafersItem.setWaferScribeNumber(waferScribeNumber)
            wafersItem.setWaferNumber(waferNumber)
            wafersItem.setGoodQty(goodQty)
            wafersItem.setNDPW(ndpw)
            wafersItem.setRequireTracking("True")
            wafersItem.setRequireDataCollection("True")

            def response = cCamstarService.sendLotModifyWafers(request)
            if (!response.isSuccessful())
            {
                String errorDescription = response.getExceptionData().getErrorDescription()
                if (errorDescription.startsWith("ModifyWafers_E0020"))
                {
                    // Do nothing
                    response.getResponseData().setCompletionMsg("LotModifyWafers successful without changes")
                }
                else
                {
                    logger.error(errorDescription)
                    throw new DeoExecutionException(errorDescription)
                }
            }

            def responseData = response.getResponseData()
            def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), containerId.toString())
            messageManager.addMessage(message)
        }
    }
}