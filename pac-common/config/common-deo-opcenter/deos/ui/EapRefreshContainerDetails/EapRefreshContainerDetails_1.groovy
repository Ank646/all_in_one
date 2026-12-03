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

package ui.EapRefreshContainerDetails

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO refreshes the details of a specified container by delegating tasks to the <b>Opcenter</b> outbound trigger.<br/><br/>
It uses the provided <b>TiContainer</b> object and <b>TiOutbound_OPCENTER</b> instance to perform the following operations:
<ul>
  <li>Delegate query container details</li>
  <li>Delegate query equipment setup details</li>
  <li>Delegate query material setup details</li>
  <li>Delegate get lot data</li>
  <li>Delegate query WIP data setup details</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_QUERY_CONTAINER_DETAILS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_GET_LOT_DATA, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_QUERY_EQUIPMENT_SETUP_DETAILS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_QUERY_MATERIAL_SETUP_DETAILS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_OPCENTER.TRIGGER_QUERY_WIP_DATA_SETUP_DETAILS, category = TiOutbound.CATEGORY_OPCENTER, provider = TiOutbound.PROVIDER)
    ])
class EapRefreshContainerDetails_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob processJob

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "TiOutbound_OPCENTER")
    TiOutbound_OPCENTER tiOutbound

    @DeoBinding
    TiProcessJobManager processJobManager

    @DeoBinding(id = "WipOpByMainContainer")
    Boolean wipOpByMainContainer

    @DeoExecute
    public void execute()
    {
        if (wipOpByMainContainer)
        {
            def containers = processJob.getContainers()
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
                    }
//                    tiOutbound.handleQueryWipDataSetupDetails(container) Query when user perform WIP operation

                    if (container.getWIPFlag().equals("TrackIn") && container.getTrackInQty() == 0)
                    {
                        def tiProcessJob = processJobManager.getProcessJobByContainerId(container.getId())
                        if (tiProcessJob.isPresent())
                        {
                            container.setState(TiContainerState.REMOVED)

                            def processJob = tiProcessJob.get()
                            processJobManager.removeProcessJob(processJob)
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
            }
//            tiOutbound.handleQueryWipDataSetupDetails(container) Query when user perform WIP operation

            if (container.getWIPFlag().equals("TrackIn") && container.getTrackInQty() == 0)
            {
                def tiProcessJob = processJobManager.getProcessJobByContainerId(container.getId())
                if (tiProcessJob.isPresent())
                {
                    container.setState(TiContainerState.REMOVED)

                    def processJob = tiProcessJob.get()
                    processJobManager.removeProcessJob(processJob)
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
        }
    }
}