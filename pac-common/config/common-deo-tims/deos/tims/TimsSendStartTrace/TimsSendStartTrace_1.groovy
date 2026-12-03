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

package tims.TimsSendStartTrace

import de.znt.discretemfg.domainobject.material.Item
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.PacAllConfig
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.TimsConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.services.tims.TimsService
import de.znt.services.tims.eventrequest.TimsRunStartEventRequest
import de.znt.services.tims.schema.*
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external TIMS service to send a run start event.<br/><br/>
It constructs a <b>TimsRunStartEventRequest</b> with parameters such as lot ID, log point, operation number, number of slices, device ID, process name, process recipe, process run count, batch machine ID, batch start and end epochs, batch employee ID, machine run start and end epochs, run number, process name, and run type. 
The constructed request is sent to the TIMS service topic via Kafka. 
If the response indicates a failure, an exception is thrown. 
If successful, an information message is logged indicating the successful sending of the start lot event.
''')
class TimsSendStartTrace_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    private Map<String, Object> parameters

    @DeoBinding(id = "TimsService")
    private TimsService timsService

    @DeoExecute
    public void execute()
    {
        List<MachineBatchLots> timsLotsList = new ArrayList<>()
        List<TiContainer> containerList = parameters.get(TimsConstant.CONTAINER_LIST) as List<TiContainer>
        containerList.forEach {container ->
            {
                String lotId = container.getId()
                String logpt = container.getStep()
                String opn = container.getStep()
                Integer numWafers = 0
                String deviceId = container.getProduct()
                if (TiConfig.getShopFloor().equals(TiConfig.ASSEMBLY))
                {
                    numWafers = container.getQty().intValue() //AT
                }
                else
                {
                    numWafers = container.getQty2().intValue() //BUMP
                }

                MachineBatchLots timsLotsRequest = new MachineBatchLots(lotId, logpt, opn, numWafers, deviceId)

                timsLotsList.add(timsLotsRequest)
            }
        }

        String processName = parameters.get(TimsConstant.PROCESS_NAME)
        String processRecipe = parameters.get(TimsConstant.PROCESS_RECIPE)
        Integer processRunCount = parameters.get(TimsConstant.PROCESS_RUN_COUNT) as Integer
        String batchMachineId = parameters.get(TimsConstant.BATCH_MACHINE_ID)
        Long batchStartEpoch = parameters.get(TimsConstant.BATCH_START_EPOCH) as Long
        Long batchEndEpoch = parameters.get(TimsConstant.BATCH_END_EPOCH) as Long
        String batchEmployeeId = parameters.get(TimsConstant.BATCH_EMPLOYEE_ID)
        Long startEpochMachineRun = parameters.get(TimsConstant.START_EPOCH_MACHINE_RUN) as Long
        Long endEpochMachineRun = parameters.get(TimsConstant.END_EPOCH_MACHINE_RUN) as Long
        Integer runNumberMachineRun = parameters.get(TimsConstant.RUN_NUMBER_MACHINE_RUN) as Integer
        String processNameMachineRun = parameters.get(TimsConstant.PROCESS_NAME_MACHINE_RUN)
        String runTypeMachineRun = parameters.get(TimsConstant.RUN_TYPE_MACHINE_RUN)
        Item item = parameters.get(TimsConstant.ITEM) as Item
        String topic = parameters.get(TimsConstant.TOPIC)

        MachineBatchProcesses processes = new MachineBatchProcesses(new MachineBatchProcess(processName, processRecipe), processRunCount)

        MachineBatch timsBatchLoadEvent = new MachineBatch(batchMachineId, batchStartEpoch, batchEndEpoch, timsLotsList, batchEmployeeId, processes)

        MachineRun machineRun = new MachineRun(startEpochMachineRun, endEpochMachineRun, runNumberMachineRun, timsBatchLoadEvent, processNameMachineRun, runTypeMachineRun, "Started")

        if (item != null)
        {
            def lotWafers = new LinkedHashMap<String, Object>()
            def wafer = new LinkedHashMap<String, Object>()
            wafer.put("position", item.getItemNumber().toInteger())
            wafer.put("id", item.getId())
            lotWafers.put((item.getDOParent() as TiContainer).getId(), wafer)
            machineRun.setLotWafers(lotWafers)
        }

        TimsRunStartEventRequest timsRunStartEventRequest = new TimsRunStartEventRequest(machineRun); //, timsBatchLoadEvent);

        def timsTopic = TiConfig.getTimsServiceTopic()
        if (topic == null)
        {
            timsTopic = timsTopic + PacAllConfig.getStringProperty("PacService","")
        }
        else
        {
            timsTopic = timsTopic + topic
        }

        def response = timsService.sendRunStartEvent(timsTopic, timsRunStartEventRequest)

        if (!response.isSuccess())
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.TIMSSENDSTARTTRACE_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }
        else
        {
            logger.info("TIMS service successfully sent start trace event message.")
        }
    }
}