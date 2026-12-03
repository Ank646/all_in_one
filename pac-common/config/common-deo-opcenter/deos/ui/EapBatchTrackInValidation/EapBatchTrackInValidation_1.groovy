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

package ui.EapBatchTrackInValidation

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource
import de.znt.pac.EAPConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.deo.trigger.DeoEventDispatcher
import de.znt.pac.domainobject.DomainObjects
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.uiflow.pages.TiBatchMemberRegistrationPage
import de.znt.pac.uiflow.pages.TiOperatorMainPage
import de.znt.ti.scenario.TiScenario
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles batch track-in validation for multiple lot carriers provided as a comma-separated string.
''')
class EapBatchTrackInValidation_1
{
    private final String PORT_TRANSFER_STATE = "PortTransferState"
    private final String CURRENT_LOT = "CurrentLot"

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Equipment equipment

    @DeoBinding
    String lotCarriers

    @DeoBinding
    TiProcessJobManager tiProcessJobManager

    @DeoBinding
    DeoEventDispatcher deoEventDispatcher

    @DeoBinding
    TiScenario tiScenario

    @DeoBinding
    Boolean enforceSingleBatch

    @DeoExecute(result = "Boolean")
    public Map execute()
    {
        if (tiProcessJobManager.getProcessJobs().size() > 0 && enforceSingleBatch)
        {
            throw new DeoExecutionException("Equipment can only allow single batch and job already exist")
        }

        def lotCarrierList = lotCarriers.split(",").collect { (it as String).trim() }.findAll { it }

        LinkedHashMap<EquipmentPortResource, Map<String, String>> availablePortResources = new LinkedHashMap<>()
        TiProcessJob tiProcessJob = null

        for (int i = 0; i < lotCarrierList.size(); i++)
        {
            def lotId = resolveLotId(lotCarrierList[i])

            if (i == 0)
            {
                def jobExistOptional = tiProcessJobManager.getProcessJob(lotId)
                if (jobExistOptional.isPresent())
                {
                    throw new DeoExecutionException("Job already exist for lot $lotId")
                }

                EquipmentPortResource portResourceSet = null
                if (TiConfig.getEquipmentProcessType() == "ByPort")
                {
                    availablePortResources = getAvailablePortResources(lotId)
                    if (availablePortResources.size() <= 0)
                    {
                        throw new DeoExecutionException("All equipment ports are occupied, unable to start new lot")
                    }
                    def firstAvailablePortResource = availablePortResources.entrySet().first()
                    portResourceSet = firstAvailablePortResource.getKey()
                    setPortResource(portResourceSet, lotId)
                }

                tiProcessJob = new TiProcessJob(lotId)
                def tiEquipmentWrapper = new TiEquipmentWrapper(equipment)
                String operatorId = tiEquipmentWrapper.getOperatorId()
                TiContainer tiContainer = tiProcessJob.addContainer(lotId)
                tiContainer.setOperatorId(operatorId)

                try
                {
                    tiScenario.handlePreProcessValidation(equipment, tiProcessJob, tiContainer)
                }
                catch (Exception e)
                {
                    clearPortResource(portResourceSet)
                    throw e
                }
                clearPortResource(portResourceSet)
            }
            else
            {
                addContainerToParent(lotId, tiProcessJob)
            }
        }

        def replyMap = new HashMap<>()
        replyMap.put(EAPConstant.EAP_PAYLOAD_COMMAND_RESULT, "Lot / Carrier validation passed")
        replyMap.put(EAPConstant.EAP_PAYLOAD_COMMAND_STATUS, true)
        if (!availablePortResources.isEmpty())
        {
            replyMap.put(EAPConstant.EAP_PAYLOAD_AVAILABLE_PORTS, availablePortResources.keySet().collect { EquipmentPortResource p -> p.getPropertyContainer().getString("SystemId", p.getSystemId()) })
            replyMap.put(EAPConstant.EAP_PAYLOAD_AVAILABLE_PORTSTATES, availablePortResources.values().collect { Map<String, String> m -> m.get(PORT_TRANSFER_STATE) })
        }
        return replyMap
    }

    void addContainerToParent(String lotId, TiProcessJob tiProcessJob)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put("LotId", lotId)
        bindingMap.put("ProcessJob", tiProcessJob)
        deoEventDispatcher.notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, TiBatchMemberRegistrationPage.DEO_TRIGGER_CATEGORY, TiBatchMemberRegistrationPage.DEO_TRIGGER_ID_ADD_CONTAINER, bindingMap)
    }

    String resolveLotId(def carrierId)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_USER_INPUT, carrierId)
        return (String) deoEventDispatcher.notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, TiOperatorMainPage.DEO_TRIGGER_CATEGORY, TiOperatorMainPage.DEO_TRIGGER_RESOLVE_LOT_ID, bindingMap)
    }

    LinkedHashMap<EquipmentPortResource, Map<String, String>> getAvailablePortResources(String lotId)
    {
        def result = new LinkedHashMap<EquipmentPortResource, Map<String, String>>()
        def validPortTransferStates = Arrays.asList(TiConfig.getValidateLotCarrierValidPortTransferStates().split(","))
        for (portResource in equipment.getPortResources())
        {
            def currentLot = portResource.getCurrentContainerId()
            def portTransferState = portResource.getPropertyContainer().getString("PortTransferState", "UNKNOWN").toUpperCase()
            if (validPortTransferStates.size() > 0)
            {
                if (validPortTransferStates.contains(portTransferState))
                {
                    def portResourceMap = new HashMap<String, String>()
                    portResourceMap.put(PORT_TRANSFER_STATE, portTransferState)
                    portResourceMap.put(CURRENT_LOT, currentLot)
                    result.put(portResource, portResourceMap)
                }
            }
            else if (currentLot.length() <= 0)
            {
                def portResourceMap = new HashMap<String, String>()
                portResourceMap.put(PORT_TRANSFER_STATE, portTransferState)
                portResourceMap.put(CURRENT_LOT, currentLot)
                result.put(portResource, portResourceMap)
            }
        }
        return result
    }

    static void setPortResource(EquipmentPortResource portResource, String lotId)
    {
        if (portResource != null)
        {
            def currentLot = portResource.getCurrentContainerId()
            DomainObjects.access(() -> {
                portResource.setCurrentContainerId(lotId)
                portResource.getPropertyContainer().setString("PreTrackInValidationLot", currentLot)
            })
        }
    }

    static void clearPortResource(EquipmentPortResource portResource)
    {
        if (portResource != null)
        {
            def currentLot = portResource.getPropertyContainer().getString("PreTrackInValidationLot","")
            DomainObjects.access(() -> {
                portResource.setCurrentContainerId(currentLot)
                portResource.getPropertyContainer().setString("PreTrackInValidationLot", "")
            })
        }
    }
}
