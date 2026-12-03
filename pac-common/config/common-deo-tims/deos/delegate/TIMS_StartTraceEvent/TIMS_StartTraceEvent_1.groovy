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

package delegate.TIMS_StartTraceEvent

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
This Delegation DEO delegates the request to handle the start of a trace event to the <b>TIMS</b> outbound trigger
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_TIMS.TRIGGER_SEND_START_TRACE, category = TiOutbound_TIMS.CATEGORY_TIMS, provider = TiOutbound_TIMS.PROVIDER)
    ])
class TIMS_StartTraceEvent_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "TiOutbound_TIMS")
    private TiOutbound_TIMS tiOutboundTims

    @DeoBinding(id = "LotId")
    private String lotId = "TI004"

    @DeoBinding(id = "Logpt")
    private String logpt = "logpt"

    @DeoBinding(id = "Opn")
    private String opn = "opn"

    @DeoBinding(id = "Numslice")
    private Integer numslice = 10

    @DeoBinding(id = "DeviceId")
    private String deviceId = "deviceId"

    @DeoBinding(id = "ProcessName")
    private String processName = "20240401225501"

    @DeoBinding(id = "ProcessRecipe")
    private String processRecipe = "WDUMMY.CAS"

    @DeoBinding(id = "ProcessRunCount")
    private Integer processRunCount = 0

    @DeoBinding(id = "BatchMachineId")
    private String batchMachineId = "TestMachineId"

    @DeoBinding(id = "BatchStartEpoch")
    private Long batchStartEpoch = 10000

    @DeoBinding(id = "BatchEndEpoch")
    private Long batchEndEpoch = 10000

    @DeoBinding(id = "BatchEmployeeId")
    private String batchEmployeeId = "CamstarAdmin"

    @DeoBinding(id = "startEpochMachineRun")
    private Long startEpochMachineRun = 1000

    @DeoBinding(id = "endEpochMachineRun")
    private Long endEpochMachineRun = 1000

    @DeoBinding(id = "RunNumberMachineRun")
    private Integer runNumberMachineRun = 10

    @DeoBinding(id = "ProcessNameMachineRun")
    private String processNameMachineRun = "ProcessNameTest"

    @DeoBinding(id = "RunTypeMachineRun")
    private String runTypeMachineRun = "RunTypeTest"

    @DeoExecute
    public void execute()
    {
        Map<String, Object> parameters = new HashMap()
        parameters.put(TimsConstant.LOT_ID, lotId)
        parameters.put(TimsConstant.LOG_POINT, logpt)
        parameters.put(TimsConstant.OPN, opn)
        parameters.put(TimsConstant.NUM_WAFERS, numslice)
        parameters.put(TimsConstant.DEVICE_ID, deviceId)
        parameters.put(TimsConstant.PROCESS_NAME, processName)
        parameters.put(TimsConstant.PROCESS_RECIPE, processRecipe)
        parameters.put(TimsConstant.PROCESS_RUN_COUNT, processRunCount)
        parameters.put(TimsConstant.BATCH_MACHINE_ID, batchMachineId)
        parameters.put(TimsConstant.BATCH_START_EPOCH, batchStartEpoch)
        parameters.put(TimsConstant.BATCH_END_EPOCH, batchEndEpoch)
        parameters.put(TimsConstant.BATCH_EMPLOYEE_ID, batchEmployeeId)
        parameters.put(TimsConstant.START_EPOCH_MACHINE_RUN, startEpochMachineRun)
        parameters.put(TimsConstant.END_EPOCH_MACHINE_RUN, endEpochMachineRun)
        parameters.put(TimsConstant.RUN_NUMBER_MACHINE_RUN, runNumberMachineRun)
        parameters.put(TimsConstant.PROCESS_NAME_MACHINE_RUN, processNameMachineRun)
        parameters.put(TimsConstant.RUN_TYPE_MACHINE_RUN, runTypeMachineRun)

        tiOutboundTims.handleSendStartTrace(parameters)
    }
}