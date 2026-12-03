package de.znt.ti.scenario

import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger

@DeoParameterRegistration(name = TiInbound_EPC.Name, type = TiInbound_EPC.class)
class TiInbound_EPC
        extends TiInbound
{
    public static final String Name                             = "TI-Inbound_EPC"

    public static final String TRIGGER_EMAP_ENABLER_INFO        = "EMAPENABLERINFO"

    public static final String TRIGGER_CHK_USER                 = "CHKUSER"

    public static final String TRIGGER_WISH_ENABLER_INFO         = "WISHENABLERINFO"

    public static final String TRIGGER_INFORM_RECIPE_DOWNLOAD    = "INFORMRECIPEDOWNLOAD"

    @DeoTrigger(id = TRIGGER_EMAP_ENABLER_INFO, category = CATEGORY_EPC, sortSequence = 1000, description = "This trigger should be used when host is checking the emap flag for a particular lot",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = String.class))
    public String handleEmapEnablerInfo(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EPC, TRIGGER_EMAP_ENABLER_INFO, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_CHK_USER, category = CATEGORY_EPC, sortSequence = 1001, description = "This trigger should be used for epc user validation",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = String.class))
    public String handleChkUser(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EPC, TRIGGER_CHK_USER, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WISH_ENABLER_INFO, category = CATEGORY_EPC, sortSequence = 1002, description = "This trigger should be used when host is checking the wish enabler info flag for a particular lot",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = String.class))
    public String handleWishEnablerInfo(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EPC, TRIGGER_WISH_ENABLER_INFO, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_INFORM_RECIPE_DOWNLOAD, category = CATEGORY_EPC, sortSequence = 1003, description = "This trigger should be used when host informs about recipe download status",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = String.class))
    public String handleInformRecipeDownload(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EPC, TRIGGER_INFORM_RECIPE_DOWNLOAD, bindingMap)
    }
}
