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

package de.znt.ti.scenario

import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.pac.domainobject.event.EquipmentEvent

@DeoParameterRegistration(name = TiOutbound_TIMS.NAME, type = TiOutbound_TIMS.class)
class TiOutbound_TIMS
    extends TiOutbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME = "TI-Outbound_TIMS"

    public static final String TRIGGER_SEND_EVENT_DETAILS = "SendEventDetails"
    public static final String TRIGGER_SEND_ALARM_DETAILS = "SendAlarmDetails"
    public static final String TRIGGER_SEND_START_TRACE   = "SendStartTrace"
    public static final String TRIGGER_SEND_START_LOT     = "SendStartLot"
    public static final String TRIGGER_SEND_START_BATCH   = "SendStartBatch"
    public static final String TRIGGER_SEND_END_TRACE     = "SendEndTrace"
    public static final String TRIGGER_SEND_END_LOT       = "SendEndLot"
    public static final String TRIGGER_SEND_END_BATCH     = "SendEndBatch"
    public static final String TRIGGER_SEND_TRACE_DATA    = "SendTraceData"

    @DeoTrigger(id = TRIGGER_SEND_EVENT_DETAILS, category = CATEGORY_TIMS, sortSequence = 1000,
        description = "This DEO trigger should be used when a monitored equipment event occurs for sending the event details to TIMS",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
            @DeoParameter(id = BINDING_EQUIPMENT_EVENT, type = EquipmentEvent.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = LinkedHashMap.class)
        ])
    public void handleSendEventDetails(Equipment equipment, EquipmentEvent equipmentEvent, LinkedHashMap<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT)      : equipment,
                                               (BINDING_EQUIPMENT_EVENT): equipmentEvent,
                                               (BINDING_PARAMETERS)     : parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TIMS, TRIGGER_SEND_EVENT_DETAILS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SEND_ALARM_DETAILS, category = CATEGORY_TIMS, sortSequence = 1001,
        description = "This DEO trigger should be used when a monitored equipment alarm occurs for sending the alarm details to TIMS",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
            @DeoParameter(id = BINDING_EQUIPMENT_EVENT, type = EquipmentEvent.class)
        ])
    public void handleSendAlarmDetails(Equipment equipment, EquipmentEvent equipmentEvent)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment, (BINDING_EQUIPMENT_EVENT): equipmentEvent]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TIMS, TRIGGER_SEND_ALARM_DETAILS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SEND_START_TRACE, category = CATEGORY_TIMS, sortSequence = 1002,
        description = "This DEO trigger should be used when sending a specific command to TIMS is required",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleSendStartTrace(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TIMS, TRIGGER_SEND_START_TRACE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SEND_START_LOT, category = CATEGORY_TIMS, sortSequence = 1003,
        description = "This DEO trigger should be used when lot start process in the equipment",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleSendStartLot(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TIMS, TRIGGER_SEND_START_LOT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SEND_START_BATCH, category = CATEGORY_TIMS, sortSequence = 1004,
        description = "This DEO trigger should be used when batch start process in the equipment",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleSendStartBatch(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TIMS, TRIGGER_SEND_START_BATCH, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SEND_END_TRACE, category = CATEGORY_TIMS, sortSequence = 1005,
        description = "This DEO trigger should be used when sending a specific command to TIMS is required",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleSendEndTrace(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TIMS, TRIGGER_SEND_END_TRACE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SEND_END_LOT, category = CATEGORY_TIMS, sortSequence = 1006,
        description = "This DEO trigger should be used when lot complete process in the equipment",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleSendEndLot(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TIMS, TRIGGER_SEND_END_LOT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SEND_END_BATCH, category = CATEGORY_TIMS, sortSequence = 1007,
        description = "This DEO trigger should be used when batch complete process in the equipment",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleSendEndBatch(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TIMS, TRIGGER_SEND_END_BATCH, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SEND_TRACE_DATA, category = CATEGORY_TIMS, sortSequence = 1008,
        description = "This DEO trigger should be used when equipment reports trace data",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleSendTraceData(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TIMS, TRIGGER_SEND_TRACE_DATA, bindingMap)
    }

}
