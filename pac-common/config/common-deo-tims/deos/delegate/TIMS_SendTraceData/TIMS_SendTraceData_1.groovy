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

package delegate.TIMS_SendTraceData

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TimsConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound_TIMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to send trace data to the <b>TIMS</b> outbound trigger
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_TIMS.TRIGGER_SEND_TRACE_DATA, category = TiOutbound_TIMS.CATEGORY_TIMS, provider = TiOutbound_TIMS.PROVIDER)
    ])
class TIMS_SendTraceData_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "TiOutbound_TIMS")
    private TiOutbound_TIMS tiOutboundTims

    @DeoBinding(id = "TraceName1")
    private String traceName1 = "Test1"

    @DeoBinding(id = "TraceName2")
    private String traceName2 = "Test2"

    @DeoBinding(id = "TracesPointVal1")
    private Float tracesPointVal1 = 10.5

    @DeoBinding(id = "TracesPointVal2")
    private Float tracesPointVal2 = 30.5

    @DeoBinding(id = "TraceType1")
    private String traceType1 = "float"

    @DeoBinding(id = "TraceType2")
    private String traceType2 = "float"

    @DeoBinding(id = "StartEpoch")
    private Long startEpoch = 1712030113000

    @DeoBinding(id = "MachineId")
    private String machineId = "CME508-R"

    @DeoExecute
    public void execute()
    {
        Map<String, Object> parameters = new HashMap()
        parameters.put(TimsConstant.TRACE_DATA_COUNT, 2)
        parameters.put(TimsConstant.TRACE_DATA_ + "1", traceName1)
        parameters.put(TimsConstant.TRACE_DATA_ + "2", traceName2)
        parameters.put(TimsConstant.TRACE_DATA_VALUE_ + "1", tracesPointVal1)
        parameters.put(TimsConstant.TRACE_DATA_VALUE_ + "2", tracesPointVal2)
        parameters.put(TimsConstant.TRACE_DATA_TYPE_ + "1", traceType1)
        parameters.put(TimsConstant.TRACE_DATA_TYPE_ + "2", traceType2)
        parameters.put(TimsConstant.START_EPOCH, startEpoch)
        parameters.put(TimsConstant.MACHINE_ID, machineId)

        tiOutboundTims.handleSendTraceData(parameters)
    }
}