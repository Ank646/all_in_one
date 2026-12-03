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

package delegate.DelegateTimsOutboundForRecordingEvent

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.triggerprovider.secs.SecsEvent
import de.znt.pac.domainobject.event.EquipmentEventFactory
import de.znt.pac.domainobject.event.EquipmentEventManager
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_TIMS
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This Delegation DEO delegates the handling of received equipment events to specific <b>TIMS</b> outbound trigger for TIMS event recording purpose
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_TIMS.TRIGGER_SEND_EVENT_DETAILS, category = TiOutbound.CATEGORY_TIMS, provider = TiOutbound.PROVIDER)
    ])
class DelegateTimsOutboundForRecordingEvent_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SecsEvent")
    SecsEvent secsEvent

    @DeoBinding(id = "Equipment")
    Equipment equipment

    @DeoBinding(id = "TiOutbound")
    private TiOutbound_TIMS tiOutbound

    @DeoBinding(id = "EquipmentEventManager")
    EquipmentEventManager equipmentEventManager

    @DeoExecute
    public void execute()
    {
        def event = EquipmentEventFactory.createEquipmentEvent(secsEvent, equipment)
        tiOutbound.handleSendEventDetails(equipment, event, null)
        equipmentEventManager.removeEquipmentEvent(event)
    }
}