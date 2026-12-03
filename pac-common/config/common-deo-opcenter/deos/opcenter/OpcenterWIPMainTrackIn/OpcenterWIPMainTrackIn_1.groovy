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

package opcenter.OpcenterWIPMainTrackIn

import de.znt.camstar.dto.base.CsNode
import de.znt.camstar.semisuite.service.dto.TiTrackInRequest
import de.znt.camstar.semisuite.service.dto.TrackInRequest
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
This DEO makes an API call to the external Opcenter service to perform a track-in operation for a given container.<br/><br/>
It constructs a <b>TiTrackInRequest</b> and sends the request to Opcenter. 
Iterates over the items in the container and adds each item's scribe ID to the request's wafer details. 
Optionally removes the execute node from the request if the removeExecuteNode flag is set. 
If the response is unsuccessful, it logs and throws a <b>DeoExecutionException</b> with the error description from the response.
''')
class OpcenterWIPMainTrackIn_1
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
    TiProcessJob processJob

    @DeoBinding
    List<TiContainer> containers

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "RemoveExecuteNode")
    Boolean removeExecuteNode = false

    @DeoBinding
    private Boolean wipOpByMainContainer

    @DeoBinding
    List<String> childEquipmentIds

    @DeoBinding
    Boolean validateOnly

    @DeoExecute
    public void execute()
    {
        def isEquipment = TiConfig.getIsEquipmentPAC()
        def request
        if (wipOpByMainContainer)
        {
            def mainContainer = processJob.getMainContainer().get()
            def containers = processJob.getContainers()
            if (containers.size() > 1)
            {
                def containerNameList = TiUtils.getContainerNameList(processJob)
                if (isEquipment)
                {
                    request = new TiTrackInRequest(equipment.getSystemId(), NORMAL, containerNameList)
                }
                else
                {
                    request = new TiTrackInRequest("", NORMAL, containerNameList)
                }

                if (mainContainer.isItemProcessing())
                {
                    containers.each {container ->
                        {
                            def items = container.getItems()
                            for (def item in items)
                            {
                                if (new TiItemWrapper(item).isTrackInSelection())
                                {
                                    def wafer = request.getInputData().getWafersDetails().addWafersDetailsItem()
                                    wafer.setContainer(container.getId())
                                    wafer.setWaferScribeNumber(item.getScribeId())
                                }
                            }
                        }
                    }
                }
                else
                {
                    if (mainContainer.isRequiredTrackInQty())
                    {
                        def qty = mainContainer.getTrackInQty()
                        request.getInputData().setTrackInQty(qty + "")
                    }
                }
            }
            else
            {
                if (isEquipment)
                {
                    request = new TiTrackInRequest(equipment.getSystemId(), NORMAL, mainContainer.getId())
                }
                else
                {
                    request = new TiTrackInRequest("", NORMAL, mainContainer.getId())
                }
                def size = mainContainer.getValidateStripCount("TrackIn")
                request.setNumberOfStrips(size + "")

                if (mainContainer.isItemProcessing())
                {
                    def items = mainContainer.getItems()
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
                    if (mainContainer.isRequiredTrackInQty())
                    {
                        def qty = mainContainer.getTrackInQty()
                        request.getInputData().setTrackInQty(qty + "")
                    }
                }
            }
        }
        else
        {
            def container = containers.get(0)
            if (isEquipment)
            {
                if (containers.size() > 1)
                {
                    List<String> containerIdList = new ArrayList<>()
                    containers.forEach {eachContainer ->
                        {
                            containerIdList.add(eachContainer.getId())
                        }
                    }
                    String[] containerArray = containerIdList.toArray(new String[containerIdList.size()])
                    request = new TiTrackInRequest(equipment.getSystemId(), NORMAL, containerArray)
                }
                else
                {
                    request = new TiTrackInRequest(equipment.getSystemId(), NORMAL, container.getId())
                }
            }
            else
            {
                request = new TiTrackInRequest("", NORMAL, container.getId())
            }
            def size = container.getValidateStripCount("TrackIn")
            request.setNumberOfStrips(size + "")

            if (containers.size() > 1)
            {
                containers.forEach {eachContainer ->
                    {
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
            }
            else
            {
                if (container.isItemProcessing())
                {
                    def items = container.getItems()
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
                    if (container.isRequiredTrackInQty())
                    {
                        def qty = container.getTrackInQty()
                        request.getInputData().setTrackInQty(qty + "")
                    }
                }
            }
        }

        def operatorId = new TiEquipmentWrapper(equipment).getOperatorId()
        if (operatorId.trim().length() == 0)
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.OPCENTERWIPMAINTRACKIN_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }
        request.getInputData().setEmployee(operatorId)

        if (childEquipmentIds != null && childEquipmentIds.size() > 0)
        {
            childEquipmentIds.each {childEquipmentId ->
                if (childEquipmentId.length() > 0)
                {
                    request.getTIChildEqpValidationList().addTIChildEqpValidationListItem().setEquipment(childEquipmentId)
                }
            }
        }

        request.setValidateOnly(validateOnly)
        request.setSkipCarrierValidation(validateOnly)

        def container = containers.get(0)
        if ((!removeExecuteNode || validateOnly) && (TiConfig.getShopFloor().equals(TiConfig.WAFER) || TiConfig.includePortForTrackIn()))
        {
            def optional = equipment.getPortByContainerId(container.getId())
            if (optional.isPresent())
            {
                def portResource = optional.get()
                def systemId = portResource.getPropertyContainer().getString("SystemId", "")
                def parameter = request.getInputData().initNameChildParameter("scsLoadPort")
                parameter.setValue(systemId)
            }
        }

        if (removeExecuteNode && !validateOnly)
        {
            request.removeExecute()
        }

        request.getRequestData().initChildNode("Containers")

        def response = camstarService.trackIn(request as TrackInRequest)
        if (!response.isSuccessful())
        {
            String errorDescription = response.getExceptionData().getErrorDescription()
            logger.error(errorDescription)
            throw new DeoExecutionException(errorDescription)
        }
        else
        {
            if (!removeExecuteNode) // For normal track in, set container state to Tracked In immediately
            {
                if (wipOpByMainContainer)
                {
                    def container1 = processJob.getMainContainer().get()
                    container1.setState(TiContainerState.TRACKED_IN)

                    processJob.notifyListeners()
                }
                else
                {
                    containers.forEach {eachContainer ->
                        {
                            eachContainer.setState(TiContainerState.TRACKED_IN)
                        }
                    }

                    processJob.notifyListeners()
                }
            }
        }

        if (container.isSourceLot())
        {
            def targetLotList = response.getResponseData().getListNodes("Containers").iterator()
            List<String> targetLots = new ArrayList<>()
            while (targetLotList.hasNext())
            {
                CsNode containerItem = (CsNode) targetLotList.next()
                def name = containerItem.getChildParameter("__name")
                targetLots.add(name.getValue())
            }

            container.setTargetLots(targetLots)
        }

        //  Do not display message when perform validation
        if (!removeExecuteNode)
        {
            def responseData = response.getResponseData()
            def message = TiUtils.createSuccessMessage(messageManager, responseData.getCompletionMsg(), processJob)
            messageManager.addMessage(message)
            if (message.toString().split("@\\*@").length > 1)
            {
                pacUiPopup.setPopupMessage("Alert Message", message.toString().replaceAll("@\\*@", "<br>"), PacUIPopup.MessageType.INFO)
            }
        }
    }
}