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

package delegate.Opcenter_WIPMainTrackIn

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.material.TiErrorHandler
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.ProcessAutomationController
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.services.file.FileService
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to the <b>Opcenter</b> outbound trigger for WIP track in operation and updating lot latest information
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_WIP_MAIN_TRACK_IN, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_QUERY_CONTAINER_DETAILS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_GET_LOT_DATA, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_QUERY_EQUIPMENT_SETUP_DETAILS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_QUERY_MATERIAL_SETUP_DETAILS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_QUERY_WIP_DATA_SETUP_DETAILS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_GET_LOT_DOCUMENT_SET, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_LOT_BINS_IN_PROCESS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER)
    ])
class Opcenter_WIPMainTrackIn_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound")
    private TiOutbound_OPCENTER tiOutbound

    @DeoBinding
    TiProcessJobManager processJobManager

    @DeoBinding
    private TiProcessJob processJob

    @DeoBinding
    private TiContainer container

    @DeoBinding
    private Boolean wipOpByMainContainer

    @DeoBinding
    boolean trackInAllContainers = false
    // Applicable to FRONT-END equipment, track in all containers under the same process job

    @DeoBinding
    boolean validateOnly

    @DeoExecute
    public void execute()
    {
        if (trackInAllContainers)
        {
            def containers = processJob.getContainers()
            boolean trackInMainContainer = false
            trackInContainer(processJob, containers, trackInMainContainer)
        }
        else
        {
            trackInContainer(processJob, [container], wipOpByMainContainer)
        }
    }

    void trackInContainer(TiProcessJob tiProcessJob, List<TiContainer> tiContainers, boolean trackInMainContainer)
    {
        tiOutbound.handleWIPMainTrackIn(tiProcessJob, tiContainers, trackInMainContainer, tiProcessJob.getChildEquipmentIds(), validateOnly)
        if (TiConfig.doTrackOutZeroOnException())
        {
            tiContainers.each {
                it.addErrorHandler(TiErrorHandler.EXCEPTION_ACTION_MES_TRACK_OUT_ZERO)
            }
        }

        if (trackInMainContainer)
        {
            def containers = tiProcessJob.getContainers()
            containers.each {container ->
                {
                    tiOutbound.handleQueryContainerDetails(container)
                    tiOutbound.handleQueryEquipmentSetupDetails()
                    tiOutbound.handleQueryMaterialSetupDetails()
                    if (container.isOnHold())
                    {
                        container.setWIPFlagSelection(99)
                        container.setState(TiContainerState.ONHOLD)
                    }
                    else
                    {
                        try
                        {
                            tiOutbound.handleGetLotData(container)
                        }
                        catch (Exception e)
                        {
                            // Lot not in WIP
                            if (e.getMessage().contains("WIPMain_E0021"))
                            {
                                container.setWIPFlagSelection(98)
                            }
                            else
                            {
                                throw e
                            }
                        }
                        tiOutbound.handleQueryWipDataSetupDetails(container)
                        if (Boolean.parseBoolean(container.getAllowBinsInProcess()))
                        {
                            tiOutbound.handleQueryLotBinInProcess(container)
                        }
                    }
                    tiOutbound.handleGetLotDocumentSets(container)

                    if (container.getWIPFlag().equals("TrackIn") && container.getTrackInQty() == 0)
                    {
                        def optional = processJobManager.getProcessJobByContainerId(container.getId())
                        if (optional.isPresent())
                        {
                            container.setState(TiContainerState.REMOVED)

                            def pj = optional.get()
                            processJobManager.removeProcessJob(pj)
                        }
                    }
                    if (container.isState(TiContainerState.TRACKED_OUT))
                    {
                        // When lot track out partially, WIP flag will become track-in
                        if (container.getWIPDataServiceNameByWipFlag().equals("TrackInLot"))
                        {
                            container.setState(TiContainerState.MOVED_IN)
                        }
                    }
                    //        tiOutbound.handleGetLotWafers(container)
                }
            }
        }
        else
        {
            tiContainers.forEach {tiContainer ->
                {
                    tiOutbound.handleQueryContainerDetails(tiContainer)
                    tiOutbound.handleQueryEquipmentSetupDetails()
                    tiOutbound.handleQueryMaterialSetupDetails()
                    if (tiContainer.isOnHold())
                    {
                        tiContainer.setWIPFlagSelection(99)
                        tiContainer.setState(TiContainerState.ONHOLD)
                    }
                    else
                    {
                        try
                        {
                            tiOutbound.handleGetLotData(tiContainer)
                        }
                        catch (Exception e)
                        {
                            // Lot not in WIP
                            if (e.getMessage().contains("WIPMain_E0021"))
                            {
                                tiContainer.setWIPFlagSelection(98)
                            }
                            else
                            {
                                throw e
                            }
                        }
                        tiOutbound.handleQueryWipDataSetupDetails(tiContainer)
                        if (Boolean.parseBoolean(tiContainer.getAllowBinsInProcess()))
                        {
                            tiOutbound.handleQueryLotBinInProcess(tiContainer)
                        }
                    }
                    tiOutbound.handleGetLotDocumentSets(tiContainer)

                    if (tiContainer.getWIPFlag().equals("TrackIn") && tiContainer.getTrackInQty() == 0)
                    {
                        def optional = processJobManager.getProcessJobByContainerId(tiContainer.getId())
                        if (optional.isPresent())
                        {
                            tiContainer.setState(TiContainerState.REMOVED)

                            def pj = optional.get()
                            processJobManager.removeProcessJob(pj)
                        }
                    }
                    if (tiContainer.isState(TiContainerState.TRACKED_OUT))
                    {
                        // When lot track out partially, WIP flag will become track-in
                        if (tiContainer.getWIPDataServiceNameByWipFlag().equals("TrackInLot"))
                        {
                            tiContainer.setState(TiContainerState.MOVED_IN)
                        }
                    }
                }
            }
        }
    }
}