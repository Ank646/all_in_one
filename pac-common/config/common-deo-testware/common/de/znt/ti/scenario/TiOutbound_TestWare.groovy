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
import de.znt.services.tw.operation.TwRunScriptResponse

@DeoParameterRegistration(name = TiOutbound_TestWare.NAME, type = TiOutbound_TestWare.class)
public class TiOutbound_TestWare
    extends TiOutbound
{
    public static final String NAME = "TI-Outbound_TestWare";

    public static final String TRIGGER_TW_BIN_SUM = "TwBinSum";
    public static final String TRIGGER_TW_LOGIN = "TwLogin";
    public static final String TRIGGER_TW_LOGOUT = "TwLogout";
    public static final String TRIGGER_TW_LOT_CLOSE = "TwLotClose";
    public static final String TRIGGER_TW_RUN_SCRIPT = "TwRunScript";
    public static final String TRIGGER_TW_RUN_SCRIPT_GET_CURRENT_WAFERS = "TwGetCurrentWafers"
    public static final String TRIGEGR_TW_RUN_SCRIPT_LOAD_PPO_DATA = "TwLoadPPOData"
    public static final String TRIGEGR_TW_RUN_SCRIPT_HOSI_ID = "TwHostID"
    public static final String TRIGEGR_TW_RUN_SCRIPT_PARSE_WAFERID = "TwParseWaferId"
    public static final String TRIGEGR_TW_RUN_SCRIPT_CONVERT_WAFER_MAP = "TwConvertWaferMap"
    public static final String TRIGEGR_TW_RUN_SCRIPT_AVI_WRAPPER = "TwAviWrapper"
    public static final String TRIGEGR_TW_RUN_SCRIPT_AVI_SHIFT_CHECK = "TwAviShiftCheck"
    public static final String TRIGEGR_TW_RUN_SCRIPT_GET_GECS = "TwGetGECS"
    public static final String TRIGEGR_TW_RUN_SCRIPT_GEN_AVI = "TwGenAvi"
    public static final String TRIGEGR_TW_RUN_SCRIPT_LOCK_LOT = "TwLockLot"
    public static final String TRIGEGR_TW_RUN_SCRIPT_GET_SETUP_CPW = "TwSetupCpw"

    @DeoTrigger(id = TRIGGER_TW_BIN_SUM, category = CATEGORY_TESTWARE, sortSequence = 1000,
        description = "This DEO trigger should be used to process bin summary data",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map<String, Object> handleTwBinSum(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGGER_TW_BIN_SUM, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_TW_LOGIN, category = CATEGORY_TESTWARE, sortSequence = 1001,
        description = "This DEO trigger should be used for login operations",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map<String, Object> handleTwLogin(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGGER_TW_LOGIN, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_TW_LOGOUT, category = CATEGORY_TESTWARE, sortSequence = 1002,
        description = "This DEO trigger should be used for logout operations",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map<String, Object> handleTwLogout(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGGER_TW_LOGOUT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_TW_LOT_CLOSE, category = CATEGORY_TESTWARE, sortSequence = 1003,
        description = "This DEO trigger should be used for lot close operations",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map<String, Object> handleTwLotClose(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGGER_TW_LOT_CLOSE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_TW_RUN_SCRIPT, category = CATEGORY_TESTWARE, sortSequence = 1004,
            description = "This DEO trigger should be used to execute scripts in TestWare",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map<String, Object> handleTwRunScript(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGGER_TW_RUN_SCRIPT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_TW_RUN_SCRIPT_GET_CURRENT_WAFERS, category = CATEGORY_TESTWARE, sortSequence = 1005,
            description = "This DEO trigger should be used to execute tw_get_current_wafers scripts in TestWare",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = TwRunScriptResponse.class))
    public TwRunScriptResponse handleTwGetCurrentWafers(Map<String, Object> parameters)
    {
        def bindingMap = (LinkedHashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGGER_TW_RUN_SCRIPT_GET_CURRENT_WAFERS, bindingMap)
    }

    @DeoTrigger(id = TRIGEGR_TW_RUN_SCRIPT_LOAD_PPO_DATA, category = CATEGORY_TESTWARE, sortSequence = 1006,
            description = "This DEO trigger should be used to execute load_ppo_data scripts in TestWare",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = TwRunScriptResponse.class))
    public TwRunScriptResponse handleTwLoadPPOData(Map<String, Object> parameters)
    {
        def bindingMap = (LinkedHashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGEGR_TW_RUN_SCRIPT_LOAD_PPO_DATA, bindingMap)
    }

    @DeoTrigger(id = TRIGEGR_TW_RUN_SCRIPT_HOSI_ID, category = CATEGORY_TESTWARE, sortSequence = 1007,
            description = "This DEO trigger should be used to execute tw_hostid scripts in TestWare",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = TwRunScriptResponse.class))
    public TwRunScriptResponse handleTwHostId(Map<String, Object> parameters)
    {
        def bindingMap = (LinkedHashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGEGR_TW_RUN_SCRIPT_HOSI_ID, bindingMap)
    }

    @DeoTrigger(id = TRIGEGR_TW_RUN_SCRIPT_PARSE_WAFERID, category = CATEGORY_TESTWARE, sortSequence = 1008,
            description = "This DEO trigger should be used to execute tw_parse_waferid in TestWare",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = TwRunScriptResponse.class))
    public TwRunScriptResponse handleTwParseWaferId(Map<String, Object> parameters)
    {
        def bindingMap = (LinkedHashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGEGR_TW_RUN_SCRIPT_PARSE_WAFERID, bindingMap)
    }

    @DeoTrigger(id = TRIGEGR_TW_RUN_SCRIPT_CONVERT_WAFER_MAP, category = CATEGORY_TESTWARE, sortSequence = 1009,
            description = "This DEO trigger should be used to execute convert_wafermap in TestWare",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = TwRunScriptResponse.class))
    public TwRunScriptResponse handleTwConvertWaferMap(Map<String, Object> parameters)
    {
        def bindingMap = (LinkedHashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGEGR_TW_RUN_SCRIPT_CONVERT_WAFER_MAP, bindingMap)
    }

    @DeoTrigger(id = TRIGEGR_TW_RUN_SCRIPT_AVI_WRAPPER, category = CATEGORY_TESTWARE, sortSequence = 1010,
            description = "This DEO trigger should be used to execute avi_wrapper in TestWare",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = TwRunScriptResponse.class))
    public TwRunScriptResponse handleTwAviWrapper(Map<String, Object> parameters)
    {
        def bindingMap = (LinkedHashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGEGR_TW_RUN_SCRIPT_AVI_WRAPPER, bindingMap)
    }

    @DeoTrigger(id = TRIGEGR_TW_RUN_SCRIPT_AVI_SHIFT_CHECK, category = CATEGORY_TESTWARE, sortSequence = 1011,
            description = "This DEO trigger should be used to execute avi_shift_check in TestWare",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = TwRunScriptResponse.class))
    public TwRunScriptResponse handleTwAviShiftCheck(Map<String, Object> parameters)
    {
        def bindingMap = (LinkedHashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGEGR_TW_RUN_SCRIPT_AVI_SHIFT_CHECK, bindingMap)
    }

    @DeoTrigger(id = TRIGEGR_TW_RUN_SCRIPT_GET_GECS, category = CATEGORY_TESTWARE, sortSequence = 1012,
            description = "This DEO trigger should be used to execute tw_get_gecs in TestWare",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = TwRunScriptResponse.class))
    public TwRunScriptResponse handleTwGetGECS(Map<String, Object> parameters)
    {
        def bindingMap = (LinkedHashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGEGR_TW_RUN_SCRIPT_GET_GECS, bindingMap)
    }

    @DeoTrigger(id = TRIGEGR_TW_RUN_SCRIPT_GEN_AVI, category = CATEGORY_TESTWARE, sortSequence = 1013,
            description = "This DEO trigger should be used to execute gen_avi in TestWare",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = TwRunScriptResponse.class))
    public TwRunScriptResponse handleTwGenAvi(Map<String, Object> parameters)
    {
        def bindingMap = (LinkedHashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGEGR_TW_RUN_SCRIPT_GEN_AVI, bindingMap)
    }
    @DeoTrigger(id = TRIGEGR_TW_RUN_SCRIPT_GET_SETUP_CPW, category = CATEGORY_TESTWARE, sortSequence = 1014,
            description = "This DEO trigger should be used to execute get_twsetup_cpw in TestWare",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = TwRunScriptResponse.class))
    public TwRunScriptResponse handleTwGetSetupCpw(Map<String, Object> parameters)
    {
        def bindingMap = (LinkedHashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGEGR_TW_RUN_SCRIPT_GET_SETUP_CPW, bindingMap)
    }

    @DeoTrigger(id = TRIGEGR_TW_RUN_SCRIPT_LOCK_LOT, category = CATEGORY_TESTWARE, sortSequence = 1015,
            description = "This DEO trigger should be used to execute lockLot in TestWare",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = TwRunScriptResponse.class))
    public TwRunScriptResponse handleTwLockLot(Map<String, Object> parameters)
    {
        def bindingMap = (LinkedHashMap<String, Object>) [(BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_TESTWARE, TRIGEGR_TW_RUN_SCRIPT_LOCK_LOT, bindingMap)
    }  
}
