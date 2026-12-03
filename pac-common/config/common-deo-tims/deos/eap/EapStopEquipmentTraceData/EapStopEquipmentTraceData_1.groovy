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

package eap.EapStopEquipmentTraceData

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.TimsConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.mapping.MappingManager
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import de.znt.ti.scenario.TiOutbound_TIMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@CompileStatic
@Deo(description = '''
This DEO handles stopping trace data and sending end trace information, with delegation to appropriate outbound triggers.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Retrieves the trace report schema and locates the 'LotEnd' schema component to get the trace report name.</li>
    <li>Delegates the request to stop trace data to the <b>Equipment</b> outbound trigger.</li>
    <li>Prepares parameters for sending end trace information, including lot ID, log point, operation number, number of slices, device ID, process name, recipe, run count, batch machine ID, start and end epochs, employee ID, and run details.</li>
    <li>Delegates the request to send end trace command to the <b>TIMS</b> outbound trigger.</li>
    <li>Updates the state of the TIMS start lot and complete lot commands to 'COMPLETED'.</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S2F23_STOP_TRACE_DATA, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_TIMS.TRIGGER_SEND_END_TRACE, category = TiOutbound.CATEGORY_TIMS, provider = TiOutbound.PROVIDER)
    ])
class EapStopEquipmentTraceData_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    private TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoBinding(id = "TiOutbound_TIMS")
    private TiOutbound_TIMS tiOutboundTims

    @DeoBinding(id = "ProcessJob")
    private TiProcessJob processJob

    @DeoBinding
    Equipment equipment

    @DeoExecute(input = ["Equipment"])
    public void execute(Equipment equipment)
    {
        Optional<TiContainer> mainContainer = processJob.getMainContainer()
        if (!mainContainer.isPresent())
        {
            throw new DeoExecutionException(PacAllI18n.localize(TiCommonI18n.EAPSTARTEQUIPMENTTRACEDATA_FAILTOFINDCONTAINERIDERROR_MESSAGE, processJob.getId()))
        }

        def tiContainer = mainContainer.get()
        String lotId = tiContainer.getId()

        def traceReportName = null

        def epochTimeInMillis = TiUtils.getCurrentEpochTimeInMillis()
        def startEventEpoch = processJob.getTimsStartEpochTime()

        def traceReportSchema = mappingManager.getSchemaByName(TiMappingConstant.SCHEMA_NAME_TRACE_REPORT)
        if (traceReportSchema != null)
        {
            def schemaComponentsList = traceReportSchema.getSchemaComponents()

            outerLoop:
            for (def schemaComponent : schemaComponentsList)
            {
                def schemaComponentName = schemaComponent.getName()
                if (schemaComponentName == "LotEnd")
                {
                    def lotStartSchema = schemaComponent.getSchemaItems()

                    if (lotStartSchema.size() != 0)
                    {
                        traceReportName = lotStartSchema.get(0).getName()
                        break outerLoop
                    }
                }
            }

            if (traceReportName != null)
            {
                def equipmentWrapper = new TiEquipmentWrapper(equipment)
                def operatorId = equipmentWrapper.getOperatorId()
                Map<String, Object> parameters = new HashMap<>()
                parameters.put(DeoConstant.PARAM_REPORT_NAME, traceReportName)
                tiOutboundEQUIPMENT.handleS2F23StopTraceData(equipment.getId(), parameters)

                LocalDateTime currentDateTime = LocalDateTime.now()
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
                String currentFormatterDateTime = currentDateTime.format(formatter)

                parameters = new HashMap<>()
                parameters.put(TimsConstant.LOT_ID, lotId)
                parameters.put(TimsConstant.LOG_POINT, tiContainer.getStep())
                parameters.put(TimsConstant.OPN, tiContainer.getStep())
                if (TiConfig.getShopFloor().equals(TiConfig.ASSEMBLY))
                {
                    parameters.put(TimsConstant.NUM_WAFERS, tiContainer.getQty()) //AT
                }
                else
                {
                    parameters.put(TimsConstant.NUM_WAFERS, tiContainer.getQty2()) //BUMP
                }
                parameters.put(TimsConstant.DEVICE_ID, tiContainer.getProduct())
                parameters.put(TimsConstant.PROCESS_NAME, currentFormatterDateTime)
                parameters.put(TimsConstant.PROCESS_RECIPE, tiContainer.getRecipe())
                parameters.put(TimsConstant.PROCESS_RUN_COUNT, 0)
                parameters.put(TimsConstant.BATCH_MACHINE_ID, equipment.getSystemId())
                parameters.put(TimsConstant.BATCH_START_EPOCH, startEventEpoch)
                parameters.put(TimsConstant.BATCH_END_EPOCH, epochTimeInMillis)
                parameters.put(TimsConstant.BATCH_EMPLOYEE_ID, operatorId)
                parameters.put(TimsConstant.START_EPOCH_MACHINE_RUN, startEventEpoch)
                parameters.put(TimsConstant.END_EPOCH_MACHINE_RUN, epochTimeInMillis)
                parameters.put(TimsConstant.RUN_NUMBER_MACHINE_RUN, 1)
                parameters.put(TimsConstant.PROCESS_NAME_MACHINE_RUN, currentFormatterDateTime)
                parameters.put(TimsConstant.RUN_TYPE_MACHINE_RUN, null)

                tiOutboundTims.handleSendEndTrace(parameters)
            }
        }
    }
}