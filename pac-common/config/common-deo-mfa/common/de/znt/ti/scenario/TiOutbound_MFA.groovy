package de.znt.ti.scenario

import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.error.DeoExecutionException

@DeoParameterRegistration(name = TiOutbound_MFA.Name, type = TiOutbound_MFA.class)
class TiOutbound_MFA
        extends TiOutbound
{
    public static final String Name = "TI-Outbound_MFA"
    public static final String BINDING_PARAMETERS = "Parameters"

    public static final String TRIGGER_CARRIER_LOAD_REJECTED = "CarrierLoadRejectedOnToolPort"
    public static final String TRIGGER_REQUEST_LOT_DISPATCH = "RequestLotDispatch"
    public static final String TRIGGER_DEVICE_STATE_CHANGED = "DeviceStateChanged"
    public static final String TRIGGER_PORT_TRANSFER_STATE_CHANGED = "PortTransferStateChanged"
    public static final String TRIGGER_ACCESS_MODE_CHANGED = "AccessModeChanged"
    public static final String TRIGGER_EQUIPMENT_EVENT = "EquipmentEvent"

    @DeoTrigger(id = TRIGGER_CARRIER_LOAD_REJECTED, category = CATEGORY_MFA,sortSequence = 1000, description = "This trigger should be used when the carrier loading is rejected",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ])
    public void handleCarrierLoadRejected(Equipment equipment, Map<String, Object> parameters)
            throws DeoExecutionException
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT)  : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_MFA, TRIGGER_CARRIER_LOAD_REJECTED, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_REQUEST_LOT_DISPATCH,category = CATEGORY_MFA, sortSequence = 1001, description = "This trigger should be used for requesting a new lot to be dispatched",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ])
    public void handleRequestLotDispatch(Equipment equipment,Map<String, Object> parameters)
            throws DeoExecutionException
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT)  : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_MFA, TRIGGER_REQUEST_LOT_DISPATCH, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_DEVICE_STATE_CHANGED,category = CATEGORY_MFA, sortSequence = 1002, description = "This trigger should be used when equipment emits a device state event",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ])
    public void handleDeviceStateChanged(Equipment equipment,Map<String, Object> parameters)
            throws DeoExecutionException
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT)  : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_MFA, TRIGGER_DEVICE_STATE_CHANGED, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_PORT_TRANSFER_STATE_CHANGED,category = CATEGORY_MFA, sortSequence = 1003, description = "This trigger should be used when equipment emits an port transfer state event",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ])
    public void handlePortTransferStateChanged(Equipment equipment,Map<String, Object> parameters)
            throws DeoExecutionException
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT)  : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_MFA, TRIGGER_PORT_TRANSFER_STATE_CHANGED, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_ACCESS_MODE_CHANGED,category = CATEGORY_MFA, sortSequence = 1004, description = "This trigger should be used when equipment emits an port access mode event",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ])
    public void handleAccessModeChanged(Equipment equipment,Map<String, Object> parameters)
            throws DeoExecutionException
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT)  : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_MFA, TRIGGER_ACCESS_MODE_CHANGED, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_EQUIPMENT_EVENT,category = CATEGORY_MFA, sortSequence = 1005, description = "This trigger should be used for forwarding equipment events to MFA",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ])
    public void handleEquipmentEvent(Equipment equipment,Map<String, Object> parameters)
            throws DeoExecutionException
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT)  : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_MFA, TRIGGER_EQUIPMENT_EVENT, bindingMap)
    }
}
