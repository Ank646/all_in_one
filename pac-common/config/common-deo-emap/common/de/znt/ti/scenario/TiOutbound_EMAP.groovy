/*
 * Copyright (c) 2026 Texas Instruments Incorporated
 * All Rights Reserved.
 *
 * This software is the confidential and proprietary information of
 * Texas Instruments Incorporated ("Confidential Information").
 * You shall not disclose such Confidential Information and shall use
 * it only in accordance with the terms of the license agreement you
 * entered into with Texas Instruments.
 *
 * TEXAS INSTRUMENTS MAKES NO REPRESENTATIONS OR WARRANTIES ABOUT THE
 * SUITABILITY OF THE SOFTWARE, EITHER EXPRESS OR IMPLIED, INCLUDING
 * BUT NOT LIMITED TO THE IMPLIED WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE, OR NON-INFRINGEMENT.
 */

package de.znt.ti.scenario

import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.zsecs.SecsMessage

@DeoParameterRegistration(name = NAME, type = TiOutbound_EMAP.class)
public class TiOutbound_EMAP
    extends TiOutbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME                               = "TI-Outbound_EMAP"
    public static final String TRIGGER_GET_API_VERSION            = "GetApiVersion"
    public static final String TRIGGER_GET_STRIP_MAP_INFO         = "GetStripMapInfo"
    public static final String TRIGGER_GET_STRIP_MAP_INFO_BY_LOT  = "GetLotStripMapInfo"
    public static final String TRIGGER_GET_STRIP_BIN_CODES        = "GetStripBinCodes"
    public static final String TRIGGER_GET_STRIP_BIN_CODES_BY_LOT = "GetLotStripBinCodes"
    public static final String TRIGGER_GET_STRIP_MAP              = "GetStripMap"
    public static final String TRIGGER_UPLOAD_STRIP_MAP           = "UploadStripMap"
    public static final String TRIGGER_SPLIT_STRIP_MAP            = "SplitStripMap"
    public static final String TRIGGER_S6F11_UPLOAD_STRIPMAP      = "S6F11UploadStripMap"

    public static final String BINDING_PARAMETERS = "Parameters"
    public static final String BINDING_RESULTS    = "Results"

    @DeoTrigger(id = TRIGGER_S6F11_UPLOAD_STRIPMAP, category = CATEGORY_EMAP, sortSequence = 1008,
            description = "This DEO trigger should be used to handle S6F11 StripMap Upload",
            input = [
                    @DeoParameter(id = BINDING_SECS_MESSAGE, type = SecsMessage.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULTS, type = SecsMessage.class))
    public SecsMessage handleS6F11StripMapUpload(SecsMessage secsMessage, Map<String, Object> parameters)
    {
        def bindingMap = Map.of(
                BINDING_SECS_MESSAGE, secsMessage,
                BINDING_PARAMETERS, parameters
        )
        return (SecsMessage) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EMAP,
                TRIGGER_S6F11_UPLOAD_STRIPMAP, bindingMap)
    }


    @DeoTrigger(id = TRIGGER_SPLIT_STRIP_MAP, category = CATEGORY_EMAP, sortSequence = 1007,
        description = "This DEO trigger should be used to split a strip map",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleSplitStripMap(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EMAP, TRIGGER_SPLIT_STRIP_MAP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_UPLOAD_STRIP_MAP, category = CATEGORY_EMAP, sortSequence = 1006,
        description = "This DEO trigger should be used to upload a strip map",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleUploadStripMap(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EMAP, TRIGGER_UPLOAD_STRIP_MAP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_STRIP_MAP, category = CATEGORY_EMAP, sortSequence = 1005,
        description = "This DEO trigger should be used to get a strip map",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleGetStripMap(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EMAP, TRIGGER_GET_STRIP_MAP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_STRIP_BIN_CODES_BY_LOT, category = CATEGORY_EMAP, sortSequence = 1004,
        description = "This DEO trigger should be used to get strip bin codes by lot",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleGetLotStripBinCodes(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EMAP, TRIGGER_GET_STRIP_BIN_CODES_BY_LOT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_STRIP_BIN_CODES, category = CATEGORY_EMAP, sortSequence = 1003,
        description = "This DEO trigger should be used to get strip bin codes",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleGetStripBinCodes(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EMAP, TRIGGER_GET_STRIP_BIN_CODES, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_STRIP_MAP_INFO_BY_LOT, category = CATEGORY_EMAP, sortSequence = 1002,
        description = "This DEO trigger should be used to get strip map information by lot",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleGetLotStripMapInfo(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EMAP, TRIGGER_GET_STRIP_MAP_INFO_BY_LOT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_STRIP_MAP_INFO, category = CATEGORY_EMAP, sortSequence = 1001,
        description = "This DEO trigger should be used to get strip map information",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleGetStripMapInfo(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EMAP, TRIGGER_GET_STRIP_MAP_INFO, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_API_VERSION, category = CATEGORY_EMAP, sortSequence = 1000,
        description = "This DEO trigger should be used to get the API version",
        input = [
        ])
    public void handleGetApiVersion()
    {
        Map<String, Object> bindingMap = Collections.emptyMap()
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EMAP, TRIGGER_GET_API_VERSION, bindingMap)
    }
}
