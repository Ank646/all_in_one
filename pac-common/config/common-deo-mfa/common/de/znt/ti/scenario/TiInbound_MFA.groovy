package de.znt.ti.scenario

import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.discretemfg.domainobject.resource.Equipment

@DeoParameterRegistration(name = TiInbound_MFA.Name, type = TiInbound_MFA.class)
class TiInbound_MFA
        extends TiInbound
{
    public static final String Name                             = "TI-Inbound_MFA"
    public static final String BINDING_PARAMETERS               = "Parameters"
    public static final String BINDING_KAFKA_MESSAGE            = "KafkaMessage"

    public static final String TRIGGER_CARRIER_PLACE_ON_TOOL_LOAD_PORT   = "CarrierPlaceOnToolLoadPort"

    @DeoTrigger(id = TRIGGER_CARRIER_PLACE_ON_TOOL_LOAD_PORT, category = CATEGORY_MFA, sortSequence = 1000, description = "This trigger should be used when receive kafka carrier place on tool load port report",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_KAFKA_MESSAGE, type = String)
            ])
    public void handleCarrierPlaceOnToolLoadPort( Equipment equipment,String kafkaMessage)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT): equipment,
                                               (BINDING_KAFKA_MESSAGE): kafkaMessage]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_MFA, TRIGGER_CARRIER_PLACE_ON_TOOL_LOAD_PORT, bindingMap)
    }

}
