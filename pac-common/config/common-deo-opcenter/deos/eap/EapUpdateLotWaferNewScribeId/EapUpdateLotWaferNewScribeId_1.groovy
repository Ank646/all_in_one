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

package eap.EapUpdateLotWaferNewScribeId

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.wrapper.TiItemWrapper
import de.znt.ti.scenario.TiOutbound_OPCENTER
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class EapUpdateLotWaferNewScribeId_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_OPCENTER tiOutbound

    @DeoBinding
    EquipmentEvent equipmentEvent

    @DeoBinding
    TiProcessJobManager tiProcessJobManager

    @DeoExecute
    public void execute()
    {
        /*def newId = "TI005-02"
        def oldId = "TI005-02x"
        def newItem = new Item(newId)
        newItem.getPropertyContainer().setString("OldItemId", oldId)
        newItem.setItemNumber("02")
        def newContainer = new TiContainer("TI005")
        newContainer.addItem(newItem)
        def newProcessJob = new TiProcessJob("TI005")
        newProcessJob.addContainer(newContainer)
        tiProcessJobManager.addProcessJob(newProcessJob)

        def container = newProcessJob.getMainContainer().get()
        def itemById = container.getItemById(newId)
        def item = itemById.get()
        def waferScribeId = item.getPropertyContainer().getString("OldItemId", "")
        def waferNumber = item.getItemNumber()
        def newWaferScribeId = item.getId()

        def parameters = new HashMap()
        parameters.put(DeoConstant.PARAM_CONTAINER_ID, container.getId())
        parameters.put(DeoConstant.PARAM_WAFER_SCRIBE_NUMBER, waferScribeId)
        parameters.put(DeoConstant.PARAM_WAFER_NUMBER, waferNumber)
        parameters.put(DeoConstant.PARAM_NEW_WAFER_SCRIBE_NUMBER, newWaferScribeId)

        tiOutbound.handleLotModifyWafers(parameters)*/

        def stripId = equipmentEvent.getStringValueFromAssignedReports("StripID")
        def lotId = equipmentEvent.getStringValueFromAssignedReports("CurrentLotID")
        def tiProcessJobs = tiProcessJobManager.getProcessJobsByItemId(stripId as String)
        tiProcessJobs.stream().forEach {job ->
            {
                def container = job.getContainerById(lotId).get()
                def itemById = container.getItemById(stripId)
                def item = itemById.get()
                TiItemWrapper tiItemWrapper = new TiItemWrapper(item)
                def waferScribeId = tiItemWrapper.getOldItemId()
//                def waferNumber = item.getItemNumber()
                def newWaferScribeId = item.getId()

                def parameters = new HashMap()
                parameters.put(DeoConstant.PARAM_CONTAINER_ID, container.getId())
                parameters.put(DeoConstant.PARAM_WAFER_SCRIBE_NUMBER, waferScribeId)
//                parameters.put(DeoConstant.PARAM_WAFER_NUMBER, waferNumber)
                parameters.put(DeoConstant.PARAM_NEW_WAFER_SCRIBE_NUMBER, newWaferScribeId)
                parameters.put(DeoConstant.PARAM_ACTION, "UpdateWaferScribeId")

                tiOutbound.handleLotModifyWafers(parameters)
            }
        }
    }
}