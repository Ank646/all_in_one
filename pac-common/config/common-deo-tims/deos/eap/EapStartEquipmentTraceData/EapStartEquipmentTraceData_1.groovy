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

package eap.EapStartEquipmentTraceData

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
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
This DEO starts equipment trace data and sending start trace information, with delegation to appropriate outbound triggers.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Extracts necessary details such as device ID, log point, step, number of slices, and recipe from the container.</li>
    <li>Fetches the trace report schema and finds the schema item for the trace report name.</li>
    <li>Constructs parameters with the trace report name and delegates the request to the <b>Equipment</b> outbound trigger to start trace data.</li>
    <li>Constructs parameters with lot details and delegates the request to the <b>TIMS</b> outbound trigger to send start trace data.</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S2F23_START_TRACE_DATA, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_TIMS.TRIGGER_SEND_START_TRACE, category = TiOutbound.CATEGORY_TIMS, provider = TiOutbound.PROVIDER)
    ])
class EapStartEquipmentTraceData_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    private TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager processJobManager

    @DeoBinding(id = "TiOutbound_TIMS")
    private TiOutbound_TIMS tiOutboundTims

    @DeoBinding
    Equipment equipment

    @DeoExecute(input = ["Equipment", "TiProcessJob"])
    public void execute(Equipment equipment, TiProcessJob processJob)
    {
        Optional<TiContainer> mainContainer = processJob.getMainContainer()
        if (mainContainer.isPresent())
        {
            def container = mainContainer.get()
            def traceReportName = null
            def lotId = container.getId()

            def epochTimeInMillis = TiUtils.getCurrentEpochTimeInMillis()
            processJob.setTimsStartEpochTime(epochTimeInMillis)

            def traceReportSchema = mappingManager.getSchemaByName(TiMappingConstant.SCHEMA_NAME_TRACE_REPORT)
            if (traceReportSchema != null)
            {
                def schemaComponentsList = traceReportSchema.getSchemaComponents()

                outerLoop:
                for (def schemaComponent : schemaComponentsList)
                {
                    def schemaComponentName = schemaComponent.getName()
                    if (schemaComponentName == TiMappingConstant.SCHEMA_COMPONENT_NAME_LOT_START)
                    {
                        def lotStartSchema = schemaComponent.getSchemaItems()

                        if (lotStartSchema.size() != 0)
                        {
                            traceReportName = lotStartSchema.get(0).getName()
                            logger.info("traceReportName : " + traceReportName);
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
                    tiOutboundEQUIPMENT.handleS2F23StartTraceData(equipment.getId(), parameters)

                    LocalDateTime currentDateTime = LocalDateTime.now()
                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
                    String currentFormatterDateTime = currentDateTime.format(formatter)

                    parameters = new HashMap<>()
                    parameters.put(TimsConstant.LOT_ID, lotId)
                    parameters.put(TimsConstant.LOG_POINT, container.getStep())
                    parameters.put(TimsConstant.OPN, container.getStep())
                    if (TiConfig.getShopFloor().equals(TiConfig.ASSEMBLY))
                    {
                        parameters.put(TimsConstant.NUM_WAFERS, container.getQty()) //AT
                    }
                    else
                    {
                        parameters.put(TimsConstant.NUM_WAFERS, container.getQty2()) //BUMP
                    }
                    parameters.put(TimsConstant.DEVICE_ID, container.getProduct())
                    parameters.put(TimsConstant.PROCESS_NAME, currentFormatterDateTime)
                    parameters.put(TimsConstant.PROCESS_RECIPE, container.getRecipe())
                    parameters.put(TimsConstant.PROCESS_RUN_COUNT, 0)
                    parameters.put(TimsConstant.BATCH_MACHINE_ID, equipment.getSystemId())
                    parameters.put(TimsConstant.BATCH_START_EPOCH, epochTimeInMillis)
                    parameters.put(TimsConstant.BATCH_END_EPOCH, null)
                    parameters.put(TimsConstant.BATCH_EMPLOYEE_ID, operatorId)
                    parameters.put(TimsConstant.START_EPOCH_MACHINE_RUN, epochTimeInMillis)
                    parameters.put(TimsConstant.END_EPOCH_MACHINE_RUN, null)
                    parameters.put(TimsConstant.RUN_NUMBER_MACHINE_RUN, 1)
                    parameters.put(TimsConstant.PROCESS_NAME_MACHINE_RUN, currentFormatterDateTime)
                    parameters.put(TimsConstant.RUN_TYPE_MACHINE_RUN, null)

                    tiOutboundTims.handleSendStartTrace(parameters)
                }
            }
        }
        else
        {
            String localizedMessage = PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.COMMONUI_NOCONTAINER_ERROR, processJob.getId())
            throw new DeoExecutionException(localizedMessage)
        }
    }
}