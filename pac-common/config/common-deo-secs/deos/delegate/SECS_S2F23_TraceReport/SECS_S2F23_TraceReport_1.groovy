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

package delegate.SECS_S2F23_TraceReport

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.mapping.schema.TiMappingConstant
import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.mapping.MappingManager
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to generate and send trace data reports as per the S2F23 SECS message specification to the <b>Equipment</b> outbound trigger
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S2F23_STOP_TRACE_DATA, category = TiOutbound_EQUIPMENT.CATEGORY_EQUIPMENT, provider = TiOutbound_EQUIPMENT.PROVIDER),
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S2F23_START_TRACE_DATA, category = TiOutbound_EQUIPMENT.CATEGORY_EQUIPMENT, provider = TiOutbound_EQUIPMENT.PROVIDER)
    ])
class SECS_S2F23_TraceReport_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    TiOutbound_EQUIPMENT tiOutbound

    @DeoBinding(id = "MappingManager")
    private MappingManager mappingManager

    @DeoBinding
    Equipment equipment

    @DeoExecute
    public void execute()
    {
        def schemaComponent = mappingManager.getSchemaComponentByName(TiMappingConstant.SCHEMA_NAME_TRACE_REPORT, TiMappingConstant.SCHEMA_COMPONENT_NAME_GENERAL_TRACE_DATA)
        def traceReportList = schemaComponent == null ? null : schemaComponent.getSchemaItems()

        if (traceReportList != null)
        {
            traceReportList.each {
                Map<String, Object> parameters = new HashMap<>()
                parameters.put(DeoConstant.PARAM_REPORT_NAME, it.getName())

                tiOutbound.handleS2F23StopTraceData(equipment.getId(), parameters)
                tiOutbound.handleS2F23StartTraceData(equipment.getId(), parameters)
            }
        }
    }
}