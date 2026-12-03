package de.znt.ti.scenario

import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.discretemfg.domainobject.resource.Equipment

@DeoParameterRegistration(name = TiInbound_EAP.Name, type = TiInbound_EAP.class)
class TiInbound_EAP
        extends TiInbound
{
    public static final String Name                             = "TI-Inbound_EAP"
    public static final String BINDING_PARAMETERS               = "Parameters"
    public static final String BINDING_KAFKA_MESSAGE            = "KafkaMessage"

    public static final String TRIGGER_VALIDATE_LOT_CARRIER              = "ValidateLotCarrier"
    public static final String TRIGGER_TRACK_IN                          = "TrackIn"
    public static final String TRIGGER_TRACK_OUT                         = "TrackOut"
    public static final String TRIGGER_QUERY_EQUIPMENT_VARIABLES         = "QueryEquipmentVariables"
    public static final String TRIGGER_HOST_COMMAND                      = "HostCommand"
    public static final String TRIGGER_TOOL_COMMAND                      = "ToolCommand"
    public static final String TRIGGER_CUSTOM_ACTION                     = "CustomAction"

    @DeoTrigger(id = TRIGGER_VALIDATE_LOT_CARRIER, category = CATEGORY_EAP, sortSequence = 1000, description = "This trigger should be used when receive kafka validate lot / carrier request",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_KAFKA_MESSAGE, type = String)
            ])
    public void handleValidateLot( Equipment equipment,String kafkaMessage)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment,
                                               (BINDING_KAFKA_MESSAGE): kafkaMessage]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EAP, TRIGGER_VALIDATE_LOT_CARRIER, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_TRACK_IN, category = CATEGORY_EAP, sortSequence = 1001, description = "This trigger should be used when receive kafka track in request",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_KAFKA_MESSAGE, type = String)
            ])
    public void handleTrackIn( Equipment equipment,String kafkaMessage)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment,
                                               (BINDING_KAFKA_MESSAGE): kafkaMessage]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EAP, TRIGGER_TRACK_IN, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_TRACK_OUT, category = CATEGORY_EAP, sortSequence = 1002, description = "This trigger should be used when receive kafka track out request",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_KAFKA_MESSAGE, type = String)
            ])
    public void handleTrackOut( Equipment equipment,String kafkaMessage)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment,
                                               (BINDING_KAFKA_MESSAGE): kafkaMessage]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EAP, TRIGGER_TRACK_OUT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_EQUIPMENT_VARIABLES, category = CATEGORY_EAP, sortSequence = 1003, description = "This trigger should be used when receive kafka query equipment variables request",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_KAFKA_MESSAGE, type = String)
            ])
    public void handleQueryEquipmentVariables( Equipment equipment,String kafkaMessage)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment,
                                               (BINDING_KAFKA_MESSAGE): kafkaMessage]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EAP, TRIGGER_QUERY_EQUIPMENT_VARIABLES, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_HOST_COMMAND, category = CATEGORY_EAP, sortSequence = 1004, description = "This trigger should be used when receive kafka host command request",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_KAFKA_MESSAGE, type = String)
            ])
    public void handleSendRemoteCommand( Equipment equipment,String kafkaMessage)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment,
                                               (BINDING_KAFKA_MESSAGE): kafkaMessage]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EAP, TRIGGER_HOST_COMMAND, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_TOOL_COMMAND, category = CATEGORY_EAP, sortSequence = 1005, description = "This trigger should be used when receive kafka tool command request",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_KAFKA_MESSAGE, type = String)
            ])
    public void handleToolCommand( Equipment equipment,String kafkaMessage)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment,
                                               (BINDING_KAFKA_MESSAGE): kafkaMessage]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EAP, TRIGGER_TOOL_COMMAND, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_CUSTOM_ACTION, category = CATEGORY_EAP, sortSequence = 1006, description = "This trigger should be used when receive kafka custom action request",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_KAFKA_MESSAGE, type = String)
            ])
    public void handleCustomAction( Equipment equipment,String kafkaMessage)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment,
                                               (BINDING_KAFKA_MESSAGE): kafkaMessage]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EAP, TRIGGER_CUSTOM_ACTION, bindingMap)
    }
}
