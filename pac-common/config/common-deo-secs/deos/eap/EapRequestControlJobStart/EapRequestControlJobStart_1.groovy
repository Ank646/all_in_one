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

package eap.EapRequestControlJobStart

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiErrorHandler
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.DeoConstant
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.ti.scenario.TiOutbound_EQUIPMENT
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO delegates the request to the <b>Equipment</b> outbound trigger to handle the control job command.<br/><br/>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EQUIPMENT.TRIGGER_S16F27_CONTROL_JOB_COMMAND, category = TiOutbound_EQUIPMENT.CATEGORY_EQUIPMENT, provider = TiOutbound_EQUIPMENT.PROVIDER)
    ])
class EapRequestControlJobStart_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EQUIPMENT")
    private TiOutbound_EQUIPMENT tiOutboundEQUIPMENT

    @DeoBinding
    Equipment equipment

    @DeoBinding
    TiProcessJob tiProcessJob

    @DeoExecute
    public void execute()
    {
        def controlJobId = tiProcessJob.getControlJobId()

        Map<String, Object> parameters = new HashMap<>()
        parameters.put(DeoConstant.PARAM_JOB_ID, controlJobId)
        parameters.put(DeoConstant.PARAM_CMD, (short) 1)

        tiOutboundEQUIPMENT.handleS16F27ControlJobCommand(equipment.getId(), parameters)

        if (TiConfig.doLotHoldOnExceptionAfterStart() || TiConfig.isRemoveTrackOutZeroAfterStart())
        {
            tiProcessJob.getContainers().each {container ->
                container.removeErrorHandler(TiErrorHandler.EXCEPTION_ACTION_MES_TRACK_OUT_ZERO)
                if (TiConfig.doLotHoldOnExceptionAfterStart())
                {
                    container.addErrorHandler(TiErrorHandler.EXCEPTION_ACTION_MES_LOT_HOLD)
                }
            }
        }
    }
}