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

package de.znt.ti.scenario

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.pac.domainobject.event.EquipmentEvent

@DeoParameterRegistration(name = TiOutbound_OEU.NAME, type = TiOutbound_OEU.class)
class TiOutbound_OEU
    extends TiOutbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME = "TI-Outbound_OEU"

    public static final String TRIGGER_SEND_EVENT_DETAILS         = "SendEventDetails"
    public static final String TRIGGER_SEND_OFFLINE_EVENT_DETAILS = "SendOfflineEventDetails"
    public static final String TRIGGER_SEND_ALARM_DETAILS         = "SendAlarmDetails"

    @DeoTrigger(id = TRIGGER_SEND_EVENT_DETAILS, category = CATEGORY_OEU, sortSequence = 1000,
        description = "This DEO trigger should be used when a monitored equipment event occurs for sending the event details to OEU",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
            @DeoParameter(id = BINDING_EQUIPMENT_EVENT, type = EquipmentEvent.class)
        ])
    public void handleSendEventDetails(Equipment equipment, EquipmentEvent equipmentEvent)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_EQUIPMENT, equipment)
        bindingMap.put(BINDING_EQUIPMENT_EVENT, equipmentEvent)

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OEU, TRIGGER_SEND_EVENT_DETAILS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SEND_OFFLINE_EVENT_DETAILS, category = CATEGORY_OEU, sortSequence = 1001,
        description = "This DEO trigger should be used to send event details to OEU when the equipment goes offline",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class)
        ])
    public void handleSendOfflineEventDetails(Equipment equipment)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_EQUIPMENT, equipment)

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OEU, TRIGGER_SEND_OFFLINE_EVENT_DETAILS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SEND_ALARM_DETAILS, category = CATEGORY_OEU, sortSequence = 1002,
        description = "This DEO trigger should be used when a monitored equipment alarm occurs for sending the alarm details to OEU",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
            @DeoParameter(id = BINDING_EQUIPMENT_EVENT, type = EquipmentEvent.class)
        ])
    public void handleSendAlarmDetails(Equipment equipment, EquipmentEvent equipmentEvent)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_EQUIPMENT, equipment)
        bindingMap.put(BINDING_EQUIPMENT_EVENT, equipmentEvent)

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OEU, TRIGGER_SEND_ALARM_DETAILS, bindingMap)
    }
}
