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

package delegate.Opcenter_WIPMainTrackOutForFrontEnd

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.material.TiErrorHandler
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class Opcenter_WIPMainTrackOutForFrontEnd_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiProcessJobManager processJobManager

    @DeoBinding
    TiOutbound_OPCENTER tiOutbound

    @DeoBinding
    TiProcessJob tiProcessJob

    @DeoBinding
    Equipment equipment

    @DeoBinding
    Boolean validateWaferProcessCount = true

    @DeoBinding
    Boolean proceedTrackOutOnWaferCountError = false

    @DeoExecute
    public void execute()
    {
        def containers = tiProcessJob.getContainers()

        if (validateWaferProcessCount)
        {
            def waferProcessError = false
            containers.each { container ->
                def waferCountMismatch = false
                def waferUnprocessedList = ""
                container.getItems().each { wafer ->
                    if (wafer.getDOState() != TiContainerState.COMPLETED)
                    {
                        waferUnprocessedList = waferUnprocessedList + "," + wafer.getItemNumber()
                        waferCountMismatch = true
                    }
                }
                if (waferCountMismatch)
                {
                    waferProcessError = true
                    def holdComment = "Wafer " + waferUnprocessedList.substring(1) + " error during process"
                    if (proceedTrackOutOnWaferCountError)
                    {
                        def parameters = new HashMap()
                        parameters.put(DeoConstant.PARAM_CONTAINER, container.getId())
                        parameters.put(DeoConstant.PARAM_REASON, TiConfig.getWaferProcessCountMismatchHoldReason())
                        parameters.put(DeoConstant.PARAM_COMMENT, holdComment)
                        tiOutbound.handleLotOnHold(parameters)
                    }
                    else
                    {
                        container.addErrorHandler(TiErrorHandler.EXCEPTION_ACTION_MES_LOT_HOLD)
                        container.getErrorHandler(TiErrorHandler.EXCEPTION_ACTION_MES_LOT_HOLD).get().getPropertyContainer().setString(DeoConstant.PARAM_REASON, TiConfig.getWaferProcessCountMismatchHoldReason())
                        container.getErrorHandler(TiErrorHandler.EXCEPTION_ACTION_MES_LOT_HOLD).get().getPropertyContainer().setString(DeoConstant.PARAM_COMMENT,holdComment)
                    }
                }
            }
            if (waferProcessError && !proceedTrackOutOnWaferCountError)
            {
                throw new DeoExecutionException("Error during wafer process")
            }
        }

        tiOutbound.handleWIPMainTrackOut(tiProcessJob, containers, false)
        equipment.getSubResources().each {chamber ->
            def chamberId = chamber.getId()
            def qty = tiProcessJob.getEquipmentThruputQty(chamberId)
            def qty2 = tiProcessJob.getEquipmentThruputQty2(chamberId)
            if (qty > 0 || qty2 > 0)
            {
                tiOutbound.handleIncreaseEquipmentThruput(chamberId, qty, qty2)
            }
        }

        tiProcessJob.setDOState(TiContainerState.TRACKED_OUT)

        containers.each { container ->
            {
                container.setState(TiContainerState.TRACKED_OUT)

                def isMovedOut = false
                if (container.getWIPFlagSelection() == 0)
                {
                    isMovedOut = true
                    container.setState(TiContainerState.MOVED_OUT)
                }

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
                }

                if (isMovedOut)
                {
                    container.setWIPFlagSelection(0)
                }
                if (container.getWIPFlag().equals("TrackIn") && container.getTrackInQty() == 0) {
                    def tiProcessJob = processJobManager.getProcessJobByContainerId(container.getId())
                    if (tiProcessJob.isPresent()) {
                        container.setState(TiContainerState.REMOVED)

                        def processJob = tiProcessJob.get()
                        processJobManager.removeProcessJob(processJob)
                    }
                }
            }
        }
        def allContainersMovedOut = true
        tiProcessJob.getContainers().each {container ->
            if (container.getDOState() != TiContainerState.MOVED_OUT)
            {
                allContainersMovedOut = false
            }
        }
        if (allContainersMovedOut)
        {
            tiProcessJob.setDOState(TiContainerState.MOVED_OUT)
            tiProcessJob.notifyListeners()
        }
    }
}