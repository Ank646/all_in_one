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

package eap.EapReportEquipmentAlarm

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.ti.scenario.TiOutbound_TIMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO delegates the request to the <b>TIMS</b> outbound trigger to handle the sending of alarm details.<br/><br/>
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_TIMS.TRIGGER_SEND_ALARM_DETAILS, category = TiOutbound_TIMS.CATEGORY_TIMS, provider = TiOutbound_TIMS.PROVIDER),
    ])
class EapReportEquipmentAlarm_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_TIMS")
    private TiOutbound_TIMS tiOutboundTims

    @DeoExecute(input = ["Equipment", "EquipmentEvent"])
    public void execute(Equipment equipment, EquipmentEvent event)
    {
        tiOutboundTims.handleSendAlarmDetails(equipment, event)
    }
}