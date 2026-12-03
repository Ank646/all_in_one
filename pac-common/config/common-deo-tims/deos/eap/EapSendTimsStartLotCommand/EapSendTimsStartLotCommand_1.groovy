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

package eap.EapSendTimsStartLotCommand

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TimsConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.util.TiUtils
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_TIMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import java.text.SimpleDateFormat

@CompileStatic
@Deo(description = '''
This DEO delegates the request to the <b>TIMS</b> outbound trigger to handle the start lot process.<br/><br/>
It constructs a parameters map with the lot ID, log point, operation name, number of slices, device ID, process name, process recipe, process run count, batch machine ID, batch start and end epochs, and batch employee ID.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_TIMS.TRIGGER_SEND_START_LOT, category = TiOutbound.CATEGORY_TIMS, provider = TiOutbound.PROVIDER)
    ])
class EapSendTimsStartLotCommand_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_TIMS")
    private TiOutbound_TIMS tiOutboundTims

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "TiContainer")
    TiContainer tiContainer

    @DeoExecute
    public void execute()
    {
        def batchStartEpoch = TiUtils.getCurrentEpochTimeInMillis()
        def batchEndEpoch = 0
        def processName = new SimpleDateFormat("YYYYMMddHHmmss").format(new Date())
        def processRunCount = 0
        TiEquipmentWrapper tiEquipmentWrapper = new TiEquipmentWrapper(equipment)
        def batchEmployeeId = tiEquipmentWrapper.getOperatorId()

        Map<String, Object> parameters = new HashMap()
        parameters.put(TimsConstant.CONTAINER_LIST, [tiContainer])
        parameters.put(TimsConstant.PROCESS_NAME, processName)
        parameters.put(TimsConstant.PROCESS_RECIPE, tiContainer.getRecipe())
        parameters.put(TimsConstant.PROCESS_RUN_COUNT, processRunCount)
        parameters.put(TimsConstant.BATCH_MACHINE_ID, equipment.getSystemId())
        parameters.put(TimsConstant.BATCH_START_EPOCH, batchStartEpoch)
        parameters.put(TimsConstant.BATCH_END_EPOCH, batchEndEpoch)
        parameters.put(TimsConstant.BATCH_EMPLOYEE_ID, batchEmployeeId)

        tiOutboundTims.handleSendStartLot(parameters)
    }
}