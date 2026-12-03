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

package delegate.TIMS_SendAlarmDetails

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.pac.domainobject.wrapper.TiEquipmentEventWrapper
import de.znt.secs.AlarmInfo
import de.znt.secs.events.EQAlarmChangedEvent
import de.znt.ti.scenario.TiOutbound_TIMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the request to send alarm details to the <b>TIMS</b> outbound trigger
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_TIMS.TRIGGER_SEND_ALARM_DETAILS, category = TiOutbound_TIMS.CATEGORY_TIMS, provider = TiOutbound_TIMS.PROVIDER)
    ])
class TIMS_SendAlarmDetails_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "TiOutbound_TIMS")
    private TiOutbound_TIMS tiOutboundTims

    @DeoBinding(id = "AlarmName")
    private String alarmName = "TestAlarm"

    @DeoBinding(id = "AlarmCode")
    private byte alarmCode = (byte) 0

    @DeoBinding(id = "AlarmMessage")
    private String alarmMessage = "Alarm Message Test"

    @DeoBinding(id = "AlarmTime")
    private long alarmTime = 1712052728

    @DeoExecute
    public void execute()
    {
        def alarmInfo = new AlarmInfo(1, alarmName, alarmCode, alarmMessage, alarmTime)
        def source = 123
        def secsAlarm = new EQAlarmChangedEvent(source, alarmInfo);
        def event = new EquipmentEvent("AlarmEvent")
        event.setExternalEventTime(new Date())
        def tiEquipmentEventWrapper = new TiEquipmentEventWrapper(event);
        tiEquipmentEventWrapper.setAlarmInfo(secsAlarm)

        tiOutboundTims.handleSendAlarmDetails(equipment, event)
    }
}