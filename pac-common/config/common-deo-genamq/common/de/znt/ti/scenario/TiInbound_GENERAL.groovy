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

import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.services.jms.message.JmsMessage

@DeoParameterRegistration(name = TiInbound_GENERAL.NAME, type = TiInbound_GENERAL.class)
class TiInbound_GENERAL
    extends TiInbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME                         = "TI-Inbound_GENERAL"
    public static final String TRIGGER_EQUIPMENT_ASSIGNMENT = "EquipmentAssignment"
    public static final String TRIGGER_KNS_GLOBAL_PASSWORD  = "KnsGlobalPassword"
    public static final String BINDING_JMS_REQUEST          = "Request"
    public static final String BINDING_JMS_REPLY            = "Reply"

    @DeoTrigger(id = TRIGGER_EQUIPMENT_ASSIGNMENT, category = CATEGORY_GENERAL_AMQ, sortSequence = 1000,
        description = "This DEO trigger should be used for handling equipment assignment request",
        input = [
            @DeoParameter(id = BINDING_JMS_REQUEST, type = JmsMessage.class)
        ],
        result = @DeoParameter(id = BINDING_JMS_REPLY, type = JmsMessage.class))
    public JmsMessage handleEquipmentAssignment(JmsMessage jmsMessage)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_JMS_REQUEST, jmsMessage)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_GENERAL_AMQ, TRIGGER_EQUIPMENT_ASSIGNMENT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_KNS_GLOBAL_PASSWORD, category = CATEGORY_GENERAL_AMQ, sortSequence = 1001,
        description = "This DEO trigger should be used for handling KNS global password request",
        input = [
            @DeoParameter(id = BINDING_JMS_REQUEST, type = JmsMessage.class)
        ],
        result = @DeoParameter(id = BINDING_JMS_REPLY, type = JmsMessage.class))
    public JmsMessage handleKnsGlobalPassword(JmsMessage jmsMessage)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_JMS_REQUEST, jmsMessage)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_GENERAL_AMQ, TRIGGER_KNS_GLOBAL_PASSWORD, bindingMap)
    }

    public JmsMessage dispatchQueueSubject(String eventName, JmsMessage jmsMessage)
    {
        switch (eventName)
        {
            case TRIGGER_EQUIPMENT_ASSIGNMENT:
                return handleEquipmentAssignment(jmsMessage)

            case TRIGGER_KNS_GLOBAL_PASSWORD:
                return handleKnsGlobalPassword(jmsMessage)
            default:
                _logger.error("Fatal error, unknown queue name '" + eventName + "', the event will not be dispatched!")
                break
        }

        return null
    }

    public void dispatchTopicSubject(String eventName, JmsMessage jmsMessage)
    {
        switch (eventName)
        {
            default:
                _logger.error("Fatal error, unknown topic name '" + eventName + "', the event will not be dispatched!")
                break
        }
    }

}
