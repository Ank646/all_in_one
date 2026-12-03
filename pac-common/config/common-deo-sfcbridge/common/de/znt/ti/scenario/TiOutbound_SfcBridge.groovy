package de.znt.ti.scenario

import de.znt.pac.deo.RequiresDeoEventDispatcher
import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.pac.deo.error.DeoExecutionException

@DeoParameterRegistration(name = TiOutbound_SfcBridge.Name, type = TiOutbound_SfcBridge.class)
class TiOutbound_SfcBridge
        extends TiOutbound implements RequiresDeoEventDispatcher {
    public static final String Name = "TI-Outbound_SfcBridge"
    public static final String BINDING_PARAMETERS = "Parameters"
    public static final String BINDING_RESULTS = "Results"

    public static final String TRIGGER_VALIDATE = "Validate"
    public static final String TRIGGER_DALFCHECK = "LeadframeCheck"

    @DeoTrigger(id = TRIGGER_VALIDATE, category = CATEGORY_SFC_BRIDGE, sortSequence = 1000,
            description = "This trigger should be used when requesting validation control validation",
            input = [@DeoParameter(id = BINDING_PARAMETERS, type = Map.class)],
            result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleValidation(Map<String, Object> parameters) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SFC_BRIDGE, TRIGGER_VALIDATE, bindingMap) as Map
    }

    @DeoTrigger(id = TRIGGER_DALFCHECK, category = CATEGORY_SFC_BRIDGE, sortSequence = 1001,
            description = "This trigger should be used when requesting leadframe validation",
            input = [@DeoParameter(id = BINDING_PARAMETERS, type = Map.class)],
            result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleDALFCheck(Map<String, Object> parameters) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SFC_BRIDGE, TRIGGER_DALFCHECK, bindingMap) as Map
    }
}
