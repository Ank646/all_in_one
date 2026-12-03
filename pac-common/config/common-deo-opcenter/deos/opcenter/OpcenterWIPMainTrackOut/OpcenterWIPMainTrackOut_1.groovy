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

package opcenter.OpcenterWIPMainTrackOut

import de.znt.camstar.semisuite.service.dto.TiTrackOutRequest
import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.message.MessageManager
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.domainobject.wrapper.TiItemWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.uiflow.components.popup.PacUIPopup
import de.znt.pac.util.TiUtils
import de.znt.services.camstar.semisuite.CamstarService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external Opcenter service to perform a track-out operation for a given container.<br/><br/>
It constructs a <b>TiTrackOutRequest</b> and sends the request to Opcenter.  
Checks if cancelTrackIn is true and whether the container requires a track-in cancellation. If both conditions are met, it sets the track-out quantity to "0" and proceeds with the track-out request. 
If the response is unsuccessful, it logs and throws a <b>DeoExecutionException</b> with the error description from the response.
''')
class OpcenterWIPMainTrackOut_1
{

    public static final String NORMAL = "NORMAL"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "UILogger")
    private MessageManager messageManager

    @DeoBinding
    PacUIPopup pacUiPopup

    @DeoBinding(id = "CamstarService")
    CamstarService camstarService

    @DeoBinding
    List<TiContainer> containerList

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob processJob

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "CancelTrackIn")
    private boolean cancelTrackIn

    @DeoBinding
    private Boolean wipOpByMainContainer

    @DeoExecute
    public void execute()
    {
        def isEquipment = TiConfig.getIsEquipmentPAC()
        if (cancelTrackIn)
        {
            def cancelTrackInRequired
            if (wipOpByMainContainer)
            {
                def mainContainer = processJob.getMainContainer().get()
                cancelTrackInRequired = mainContainer.isCancelTrackInRequired()
                if (cancelTrackInRequired)
                {
                    TiTrackOutRequest request
                    def containers = processJob.getContainers()
                    if (containers.size() > 1)
                    {
                        def containerNameList = TiUtils.getContainerNameList(processJob)
                        if (isEquipment)
                        {
                            request = new TiTrackOutRequest(equipment.getSystemId(), NORMAL, containerNameList)
                        }
                        else
                        {
                            request = new TiTrackOutRequest("", NORMAL, containerNameList)
                        }
                    }
                    else
                    {
                        if (isEquipment)
                        {
                            request = new TiTrackOutRequest(equipment.getSystemId(), NORMAL, mainContainer.getId())
                        }
                        else
                        {
                            request = new TiTrackOutRequest("", NORMAL, mainContainer.getId())
                        }
                    }

                    request.getInputData().setTrackOutQty("0")
                    def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
                    if (operatorId.trim().length() == 0)
                    {
                        def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERWIPMAINTRACKOUT_ERROR_MESSAGE)
                        throw new DeoExecutionException(errorMessage)
                    }

                    request.getInputData().setEmployee(operatorId)
                    def response = camstarService.trackOut(request)
                    if (!response.isSuccessful())
                    {
                        String errorDescription = response.getExceptionData().getErrorDescription()
                        logger.error(errorDescription)
                        throw new DeoExecutionException(errorDescription)
                    }

                    def responseData = response.getResponseData()
                    def successMessage = responseData.getCompletionMsg().replace("Track Out", "Track Out 0 Qty")
                    def message = TiUtils.createSuccessMessage(messageManager, successMessage, processJob)
                    messageManager.addMessage(message)
                    if (message.toString().split("@\\*@").length > 1)
                    {
                        pacUiPopup.setPopupMessage("Alert Message", message.toString().replaceAll("@\\*@", "<br>"), PacUIPopup.MessageType.INFO)
                    }
                }
            }
            else
            {
                def container = containerList.get(0)
                cancelTrackInRequired = container.isCancelTrackInRequired()
                if (cancelTrackInRequired)
                {
                    TiTrackOutRequest request
                    if (isEquipment)
                    {
                        if (containerList.size() == 1)
                        {
                            request = new TiTrackOutRequest(equipment.getSystemId(), NORMAL, container.getId())
                        }
                        else
                        {
                            def containerIdList = new ArrayList()
                            containerList.forEach {eachContainer ->
                                {
                                    containerIdList.add(eachContainer.getId())
                                }
                            }
                            String[] containerIdArray = containerIdList.toArray(new String[containerList.size()]) as String[]
                            request = new TiTrackOutRequest(equipment.getSystemId(), NORMAL, containerIdArray)
                        }
                    }
                    else
                    {
                        if (containerList.size() == 1)
                        {
                            request = new TiTrackOutRequest("", NORMAL, container.getId())
                        }
                        else
                        {
                            def containerIdList = new ArrayList()
                            containerList.forEach {eachContainer ->
                                {
                                    containerIdList.add(eachContainer.getId())
                                }
                            }
                            String[] containerIdArray = containerIdList.toArray(new String[containerList.size()]) as String[]
                            request = new TiTrackOutRequest("", NORMAL, containerIdArray)
                        }
                    }
                    request.getInputData().setTrackOutQty("0")
                    def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
                    if (operatorId.trim().length() == 0)
                    {
                        def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERWIPMAINTRACKOUT_ERROR_MESSAGE)
                        throw new DeoExecutionException(errorMessage)
                    }

                    request.getInputData().setEmployee(operatorId)
                    def response = camstarService.trackOut(request)
                    if (!response.isSuccessful())
                    {
                        String errorDescription = response.getExceptionData().getErrorDescription()
                        logger.error(errorDescription)
                        throw new DeoExecutionException(errorDescription)
                    }

                    def responseData = response.getResponseData()
                    def successMessage = responseData.getCompletionMsg().replace("Track Out", "Track Out 0 Qty")
                    def message = TiUtils.createSuccessMessage(messageManager, successMessage, processJob)
                    messageManager.addMessage(message)
                    if (message.toString().split("@\\*@").length > 1)
                    {
                        pacUiPopup.setPopupMessage("Alert Message", message.toString().replaceAll("@\\*@", "<br>"), PacUIPopup.MessageType.INFO)
                    }
                }
            }

        }
        else
        {
            TiTrackOutRequest request
            if (wipOpByMainContainer)
            {
                def mainContainer = processJob.getMainContainer().get()
                def containers = processJob.getContainers()
                if (containers.size() > 1)
                {
                    def containerNameList = TiUtils.getContainerNameList(processJob)
                    if (isEquipment)
                    {
                        request = new TiTrackOutRequest(equipment.getSystemId(), NORMAL, containerNameList)
                    }
                    else
                    {
                        request = new TiTrackOutRequest("", NORMAL, containerNameList)
                    }
                    def isItemProcessing = mainContainer.isItemProcessing()
                    if (isItemProcessing)
                    {
                        containers.each {childContainer ->
                            {
                                def items = childContainer.getItems()
                                for (def item in items)
                                {
                                    if (new TiItemWrapper(item).isTrackInSelection())
                                    {
                                        def wafer = request.getInputData().getWafersDetails().addWafersDetailsItem()
                                        wafer.setContainer(childContainer.getId())
                                        wafer.setWaferScribeNumber(item.getScribeId())
                                    }
                                }
                            }
                        }
                    }
                    else
                    {
                        def qty = mainContainer.qty
                        // Return qty to track out based on shop floor or track in qty
                        if (mainContainer.isRequiredTrackInQty())
                        {
                            qty = mainContainer.getTrackOutQty()
                        }
                        request.getInputData().setTrackOutQty(qty + "")
                    }
                }
                else
                {
                    if (isEquipment)
                    {
                        request = new TiTrackOutRequest(equipment.getSystemId(), NORMAL, mainContainer.getId())
                    }
                    else
                    {
                        request = new TiTrackOutRequest("", NORMAL, mainContainer.getId())
                    }
                    def size = mainContainer.getValidateStripCount("TrackOut")
                    request.setNumberOfStrips(size + "")
                    def reelCount = mainContainer.getFullReelQty()
                    if (reelCount > 0)
                    {
                        request.setReelCount(reelCount +"")
                    }
                    def items = mainContainer.getItems()
                    def isItemProcessing = mainContainer.isItemProcessing()
                    if (isItemProcessing && items.size() > 0)
                    {
                        for (def item in items)
                        {
                            if (new TiItemWrapper(item).isTrackInSelection())
                            {
                                def wafer = request.getInputData().getWafersDetails().addWafersDetailsItem()
                                wafer.setWaferScribeNumber(item.getScribeId())
                            }
                        }
                    }
                    else
                    {
                        def qty = mainContainer.qty
                        // Return qty to track out based on shop floor or track in qty
                        if (mainContainer.isRequiredTrackInQty())
                        {
                            qty = mainContainer.getTrackOutQty()
                        }
                        if (qty == 0 && mainContainer.getAllowBinsInProcess())
                        {
                            if (mainContainer.getTNRTrackOutQty() > 0)
                            {
                                qty = mainContainer.getTNRTrackOutQty()
                            }
                        }
                        request.getInputData().setTrackOutQty(qty + "")
                    }
                }
            }
            else
            {
                def container = containerList.get(0)
                if (isEquipment)
                {
                    if (containerList.size() == 1)
                    {
                        request = new TiTrackOutRequest(equipment.getSystemId(), NORMAL, container.getId())
                    }
                    else
                    {
                        def containerIdList = new ArrayList()
                        containerList.forEach {eachContainer ->
                            {
                                containerIdList.add(eachContainer.getId())
                            }
                        }
                        String[] containerIdArray = containerIdList.toArray(new String[containerList.size()]) as String[]
                        request = new TiTrackOutRequest(equipment.getSystemId(), NORMAL, containerIdArray)
                    }
                }
                else
                {
                    if (containerList.size() == 1)
                    {
                        request = new TiTrackOutRequest("", NORMAL, container.getId())
                    }
                    else
                    {
                        def containerIdList = new ArrayList()
                        containerList.forEach {eachContainer ->
                            {
                                containerIdList.add(eachContainer.getId())
                            }
                        }
                        String[] containerIdArray = containerIdList.toArray(new String[containerList.size()]) as String[]
                        request = new TiTrackOutRequest("", NORMAL, containerIdArray)
                    }
                }

                if (containerList.size() > 1)
                {
                    def size = 0
                    def qty = 0
                    containerList.forEach {eachContainer ->
                        {
                            size += Integer.parseInt(eachContainer.getValidateStripCount("TrackOut"))
                            if (eachContainer.isRequiredTrackInQty())
                            {
                                if (eachContainer.getTrackOutQty() == 0 && eachContainer.getAllowBinsInProcess())
                                {
                                    if (eachContainer.getTNRTrackOutQty() > 0)
                                    {
                                        qty += eachContainer.getTNRTrackOutQty()
                                    }
                                }
                                else {
                                    qty += eachContainer.getTrackOutQty()
                                }
                            }
                            else
                            {
                                qty += eachContainer.getQty()
                            }

                            def isItemProcessing = eachContainer.isItemProcessing()
                            if (isItemProcessing)
                            {
                                def items = eachContainer.getItems()
                                for (def item in items)
                                {
                                    if (new TiItemWrapper(item).isTrackInSelection())
                                    {
                                        def wafer = request.getInputData().getWafersDetails().addWafersDetailsItem()
                                        wafer.setContainer(eachContainer.getId())
                                        wafer.setWaferScribeNumber(item.getScribeId())
                                    }
                                }
                            }
                        }
                    }

                    request.setNumberOfStrips(size + "")
                    request.getInputData().setTrackOutQty(qty + "")
                }
                else
                {
                    def size = container.getValidateStripCount("TrackOut")
                    request.setNumberOfStrips(size + "")
                    def reelCount = container.getFullReelQty()
                    if (reelCount > 0)
                    {
                        request.setReelCount(reelCount +"")
                    }
                    def items = container.getItems()
                    def isItemProcessing = container.isItemProcessing()
                    if (isItemProcessing && items.size() > 0)
                    {
                        for (def item in items)
                        {
                            if (new TiItemWrapper(item).isTrackInSelection())
                            {
                                def wafer = request.getInputData().getWafersDetails().addWafersDetailsItem()
                                wafer.setWaferScribeNumber(item.getScribeId())
                            }
                        }
                    }
                    else
                    {
                        def qty = container.qty
                        // Return qty to track out based on shop floor or track in qty
                        if (container.isRequiredTrackInQty())
                        {
                            qty = container.getTrackOutQty()
                        }

                        if (qty == 0 && container.getAllowBinsInProcess())
                        {
                            if (container.getTNRTrackOutQty() > 0)
                            {
                                qty = container.getTNRTrackOutQty()
                            }
                        }
                        request.getInputData().setTrackOutQty(qty + "")
                    }
                }
            }

            def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
            if (operatorId.trim().length() == 0)
            {
                def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERWIPMAINTRACKOUT_ERROR_MESSAGE)
                throw new DeoExecutionException(errorMessage)
            }

            request.getInputData().setEmployee(operatorId)
            def response = camstarService.trackOut(request)
            if (!response.isSuccessful())
            {
                String errorDescription = response.getExceptionData().getErrorDescription()
                logger.error(errorDescription)
                throw new DeoExecutionException(errorDescription)
            }
            else
            {
                if (wipOpByMainContainer)
                {
                    def mainContainer = processJob.getMainContainer().get()
                    def containers = processJob.getContainers()
                    mainContainer.setState(TiContainerState.TRACKED_OUT)
                    containers.forEach {c ->
                        {
                            c.setState(TiContainerState.TRACKED_OUT)
                        }
                    }
                }
                else
                {
                    containerList.forEach {c ->
                        {
                            c.setState(TiContainerState.TRACKED_OUT)
                        }
                    }
                }
            }

            def responseData = response.getResponseData()
            def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), processJob)
            messageManager.addMessage(message)
            if (message.toString().split("@\\*@").length > 1)
            {
                def finalMessageDisplay = ""
                def messageList = message.toString().split("@\\*@")
                for (int i = 1; i < messageList.length; i++)
                {
                    if (messageList[i].contains("WIPMain_M0001"))
                    {
                        def containerId = messageList[i].split()[1]
                        def container = processJob.getContainerById(containerId).get()
                        if (container != null)
                        {
                            container.setWIPFlagSelection(0)
                            container.setState(TiContainerState.MOVED_OUT)
                        }
                    }
                    else if (!messageList[i].contains("WIPMain_M0001") || TiConfig.displayAutoMoveOutPopUp())
                    {
                        finalMessageDisplay = finalMessageDisplay + "<br>" + messageList[i]
                    }
                }
                if (finalMessageDisplay != "")
                {
                    pacUiPopup.setPopupMessage("Alert Message", finalMessageDisplay.substring(4), PacUIPopup.MessageType.INFO)
                }
            }
        }
    }
}