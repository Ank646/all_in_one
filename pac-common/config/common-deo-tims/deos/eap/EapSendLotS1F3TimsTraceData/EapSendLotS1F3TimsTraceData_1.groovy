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

package eap.EapSendLotS1F3TimsTraceData

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.DeoConstant
import de.znt.pac.TimsConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.machine.EQMachineTraceReport
import de.znt.pac.mapping.MappingManager
import de.znt.pac.mapping.data.SchemaItem
import de.znt.pac.util.TiUtils
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import de.znt.ti.scenario.TiOutbound_TIMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO processes and sends trace data from equipment to TIMS while the container is in the processing state.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Retrieves the current container ID associated with the equipment and checks if it is valid.</li>
    <li>Checks if the container is present and in the `PROCESSING` state.</li>
    <li>Retrieves the trace report variable IDs (VIDs) using the `getTraceReportVids` method.</li>
    <li>Queries the variable values for each VID using the `queryVariableValue` method.</li>
    <li>For each trace report VID, collects the corresponding variable values and constructs a parameter map with details:</li>
    <ul>
        <li>Machine ID</li>
        <li>Start epoch time</li>
        <li>Trace data count</li>
        <li>Trace data VIDs, values, and types</li>
    </ul>
    <li>Delegates the trace data sending to the <b>TIMS</b> outbound trigger.</li>
</ul>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S1F3_QUERY_VARIABLE_VALUE, category = TiOutbound.CATEGORY_EQUIPMENT, provider = TiOutbound.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_TIMS.TRIGGER_SEND_TRACE_DATA, category = TiOutbound.CATEGORY_TIMS, provider = TiOutbound.PROVIDER)
    ])
class EapSendLotS1F3TimsTraceData_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_EQUIPMENT tiOutboundEquipment

    @DeoBinding
    TiOutbound_TIMS tiOutboundTIMS

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiProcessJobManager tiProcessJobManager

    @DeoExecute
    public void execute()
    {
        def equipmentWrapper = new TiEquipmentWrapper(equipment)
        def containerId = equipmentWrapper.getCurrentContainerId()
        if (containerId != null && containerId.length() > 0) {
            def container = tiProcessJobManager.getContainerByContainerId(containerId)
            if (container.isPresent()) {
                def schemaComponent = mappingManager.getSchemaComponentByName(TiMappingConstant.SCHEMA_NAME_TRACE_REPORT, "S1F3GeneralTraceID")
                def traceReportList = schemaComponent == null ? null : schemaComponent.getSchemaItems()

                def traceReportVids = TiUtils.getTraceReportVids(equipment.getId())
                traceReportVids.entrySet().forEach { it ->
                    def key = it.getKey()
                    def traceReport = equipmentWrapper.getDeviceCommunication().getTraceReport(key)
                    if (traceReportList.size() > 0)
                    {
                        def mapping = traceReportList.get(0)
                        if (traceReport.getId() == mapping.getName()) {
                            def vids = it.getValue()
                            def valueList = queryVariableValue(vids)

                            Map<String, Object> parameters = new HashMap<>()
                            parameters.put(TimsConstant.MACHINE_ID, equipment.getSystemId())
                            parameters.put(TimsConstant.START_EPOCH, TiUtils.getCurrentEpochTimeInMillis())
                            parameters.put(TimsConstant.TRACE_DATA_COUNT, vids.length)

                            int count = 0
                            vids.each { vid ->
                                def value = valueList.get(count)

                                parameters.put(TimsConstant.TRACE_DATA_ + count, vid)
                                parameters.put(TimsConstant.TRACE_DATA_VALUE_ + count, value)
                                parameters.put(TimsConstant.TRACE_DATA_TYPE_ + count, getValueType(value))

                                count++
                            }

                            tiOutboundTIMS.handleSendTraceData(parameters)
                        }
                    }
                    else
                    {
                        logger.warn("No trace data mapping, skip data submission.")
                    }
                }
            }
        }
    }

    private List queryVariableValue(String[] vids)
    {
        def parameters = new HashMap()
        parameters.put(DeoConstant.PARAM_VARIABLE_NAME_LIST, Arrays.asList(vids))

        def result = tiOutboundEquipment.handleS1F3QueryVariableValue(equipment.getId(), parameters)
        def valueList = result.get(DeoConstant.PARAM_VALUE_LIST) as ArrayList

        return valueList
    }

    def getValueType(def value)
    {
        if (value instanceof Long)
        {
            return "long"
        }
        else if (value instanceof Short)
        {
            return "short"
        }
        else if (value instanceof Integer)
        {
            return "integer"
        }
        else if (value instanceof Character)
        {
            return "char"
        }
        else if (value instanceof Float)
        {
            return "float"
        }
        else if (value instanceof Double)
        {
            return "double"
        }
        else if (value instanceof Byte)
        {
            return "byte"
        }
        else if (value instanceof String)
        {
            return "string"
        }
        else if (value instanceof Boolean)
        {
            return "boolean"
        }
        else
        {
            return "unknown"
        }
    }
}