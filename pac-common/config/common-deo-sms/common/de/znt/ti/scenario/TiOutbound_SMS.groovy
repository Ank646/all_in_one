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

import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan
import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.RequiresDeoEventDispatcher
import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.pac.deo.error.DeoExecutionException

@DeoParameterRegistration(name = Name, type = TiOutbound_SMS.class)
class TiOutbound_SMS
        extends TiOutbound implements RequiresDeoEventDispatcher {
    public static final String Name = "TI-Outbound_SMS"
    public static final String BINDING_PARAMETERS = "Parameters"
    public static final String BINDING_SMS_SERVICE = "SmsService"
    public static final String BINDING_RESULTS = "Results"

    public static final String TRIGGER_LOGIN = "SmsLogin"
    public static final String TRIGGER_LOGOUT = "SmsLogout"
    public static final String TRIGGER_QUERY_LOT_INFO = "GetLotInfo"
    public static final String TRIGGER_QUERY_SPEC_LOT = "GetSpecLot"
    public static final String TRIGGER_QUERY_ENTITY_INFO = "GetEntityInfo"
    public static final String TRIGGER_QUERY_MACH_INFO = "GetMachInfo"
    public static final String TRIGGER_QUERY_RESOLVE_KPARM = "ResolveKparm"
    public static final String TRIGGER_QUERY_RESOLVE_SINGLE_KPARM = "ResolveSingleKparm"
    public static final String TRIGGER_QUERY_TEMPLATE = "GetTemplate"
    public static final String TRIGGER_QUERY_BIG_DATA_UPLOAD = "RequestBigDataUpload"
    public static final String TRIGGER_QUERY_DATA_UPLOAD = "RequestDataUpload"
    public static final String TRIGGER_QUERY_MULTI_SQC = "DoMultiSqc"
    public static final String TRIGGER_QUERY_UNLOG = "CancelSmsLogin"
    public static final String TRIGGER_W17 = "PerformLotHold"
    public static final String TRIGGER_SMS_COMMENT = "SetSmsComment"
    public static final String TRIGGER_SMF05 = "GetDeviceInfo_SMF05"
    public static final String TRIGGER_SMF06 = "GetDeviceInfo_SMF06"
    public static final String TRIGGER_FUTURE_HOLD = "PerformLotFutureHold"
    public static final String TRIGGER_QUERY_MISTI_STATUS = "GetEquipmentStatus"
    public static final String TRIGGER_MISTI_CHANGE_STATUS = "SetSmsMachineState"
    public static final String TRIGGER_MOVE_PREV_LOGPOINT = "PerformLotMove"

    @DeoTrigger(id = TRIGGER_QUERY_LOT_INFO, category = CATEGORY_SMS, sortSequence = 1000, description = "This trigger should be used when requesting lot info from SMS",
            input = [@DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)])
    public void handleLotInfoRequest(TiContainer container) {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_QUERY_LOT_INFO, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LOGIN, category = CATEGORY_SMS, sortSequence = 1001, description = "This trigger should be used when requesting lot login to SMS",
            input = [@DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PROCESS_JOB, type = TiProcessJob.class),
                    @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)])
    public void handleLogin(Equipment equipment, TiProcessJob processJob, TiContainer container) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT)  : equipment,
                                               (BINDING_PROCESS_JOB): processJob,
                                               (BINDING_CONTAINER)  : container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_LOGIN, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LOGOUT, category = CATEGORY_SMS, sortSequence = 1002, description = "This trigger should be used when requesting lot logout from SMS",
            input = [@DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PROCESS_JOB, type = TiProcessJob.class),
                    @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)])
    public void handleLotLogout(Equipment equipment, TiProcessJob processJob, TiContainer container) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT)  : equipment,
                                               (BINDING_PROCESS_JOB): processJob,
                                               (BINDING_CONTAINER)  : container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_LOGOUT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_SPEC_LOT, category = CATEGORY_SMS, sortSequence = 1003, description = "This trigger should be used when requesting do=speclot from SMS",
            input = [@DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)])
    public void handleSpecLot(TiContainer container) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_QUERY_SPEC_LOT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_ENTITY_INFO, category = CATEGORY_SMS, sortSequence = 1004, description = "This trigger should be used when requesting do=entityinfo from SMS",
            input = [@DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleEntityInfo(Equipment equipment, Map<String, Object> parameters) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT) : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_QUERY_ENTITY_INFO, bindingMap) as Map
    }

    @DeoTrigger(id = TRIGGER_QUERY_MACH_INFO, category = CATEGORY_SMS, sortSequence = 1005, description = "This trigger should be used when requesting do=machinfo from SMS",
            input = [@DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleMachInfo(Equipment equipment, Map<String, Object> parameters) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT) : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_QUERY_MACH_INFO, bindingMap) as Map
    }

    @DeoTrigger(id = TRIGGER_QUERY_RESOLVE_KPARM, category = CATEGORY_SMS, sortSequence = 1006, description = "This trigger should be used when requesting do=resolvekparm from SMS",
            input = [@DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
                    @DeoParameter(id = "ItemType", type = String.class),
                    @DeoParameter(id = "KparmSchemaName", type = String.class)])
    public void handleResolveKparm(TiContainer container, String itemType, String kparmSchemaName) {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container, ("ItemType"): itemType, ("KparmSchemaName"): kparmSchemaName]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_QUERY_RESOLVE_KPARM, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_RESOLVE_SINGLE_KPARM, category = CATEGORY_SMS, sortSequence = 1006, description = "This trigger should be used when requesting do=resolvekparm from SMS",
            input = [@DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
                    @DeoParameter(id = "ItemType", type = String.class),
                    @DeoParameter(id = "Kparm", type = String.class)],
            result = @DeoParameter(id = "Result", type = List.class))
    public List<String> handleResolveSingleKparm(TiContainer container, String itemType, String kparm) {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container, ("ItemType"): itemType, ("Kparm"): kparm]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_QUERY_RESOLVE_SINGLE_KPARM, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_TEMPLATE, category = CATEGORY_SMS, sortSequence = 1007, description = "This trigger should be used when requesting do=template from SMS",
            input = [@DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
                    @DeoParameter(id = "TemplateID", type = String.class),
                    @DeoParameter(id = "TemplateRevision", type = String.class)])
    public void handleQueryTemplate(TiContainer container, String templateId, String templateRevision) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container, ("TemplateID"): templateId, ("TemplateRevision"): templateRevision]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_QUERY_TEMPLATE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_BIG_DATA_UPLOAD, category = CATEGORY_SMS, sortSequence = 1008, description = "This trigger should be used when requesting do=bigdataupload from SMS",
            input = [@DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleBigDataUpload(Equipment equipment, Map<String, Object> parameters) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT) : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_QUERY_BIG_DATA_UPLOAD, bindingMap) as Map
    }

    @DeoTrigger(id = TRIGGER_QUERY_DATA_UPLOAD, category = CATEGORY_SMS, sortSequence = 1009, description = "This trigger should be used when requesting do=data-upload from SMS",
            input = [@DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
                    @DeoParameter(id = BINDING_DATA_COLLECTION_PLAN, type = DataCollectionPlan.class)])
    public void handleDataUpload(TiContainer container, DataCollectionPlan dataCollectionPlan) {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container, (BINDING_DATA_COLLECTION_PLAN): dataCollectionPlan]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_QUERY_DATA_UPLOAD, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_MULTI_SQC, category = CATEGORY_SMS, sortSequence = 1010, description = "This trigger should be used when requesting do=multisqc from SMS",
            input = [@DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleMultiSqc(Equipment equipment, Map<String, Object> parameters) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT) : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_QUERY_MULTI_SQC, bindingMap) as Map
    }

    @DeoTrigger(id = TRIGGER_MISTI_CHANGE_STATUS, category = CATEGORY_SMS, sortSequence = 1011, description = "This trigger should be used when requesting machine status change from Factory API",
            input = [@DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)])
    public void handleUpdateMachineState(Equipment equipment, Map<String, Object> parameters) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT) : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_MISTI_CHANGE_STATUS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_UNLOG, category = CATEGORY_SMS, sortSequence = 1012, description = "This trigger should be used when requesting do=unlog from SMS",
            input = [@DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PROCESS_JOB, type = TiProcessJob.class),
                    @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)])
    public void handleUnlog(Equipment equipment, TiProcessJob processJob, TiContainer container) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT)  : equipment,
                                               (BINDING_PROCESS_JOB): processJob,
                                               (BINDING_CONTAINER)  : container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_QUERY_UNLOG, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_W17, category = CATEGORY_SMS, sortSequence = 1013, description = "This trigger should be used when requesting do=W17 from SMS",
            input = [@DeoParameter(id = BINDING_PARAMETERS, type = Map.class)])
    public void handleW17(Map<String, Object> parameters) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_W17, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SMS_COMMENT, category = CATEGORY_SMS, sortSequence = 1014, description = "This trigger should be used when requesting do=sms_comment from SMS",
            input = [@DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleSmsComment(Equipment equipment, Map<String, Object> parameters) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT) : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_SMS_COMMENT, bindingMap) as Map
    }

    @DeoTrigger(id = TRIGGER_SMF05, category = CATEGORY_SMS, sortSequence = 1015, description = "This trigger should be used when requesting do=SMF05 from SMS",
            input = [@DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)])
    public void handleGetDeviceInfo(TiContainer container, Map<String, Object> parameters) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters,
                                               (BINDING_CONTAINER) : container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_SMF05, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SMF06, category = CATEGORY_SMS, sortSequence = 1016, description = "This trigger should be used when requesting do=SMF06 from SMS",
            input = [@DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)], result = @DeoParameter(id = BINDING_RESULTS, type = Map.class))
    public Map handleGetDeviceInfo_SMF06(Equipment equipment, Map<String, Object> parameters) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_EQUIPMENT) : equipment,
                                               (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_SMF06, bindingMap) as Map
    }

    @DeoTrigger(id = TRIGGER_FUTURE_HOLD, category = CATEGORY_SMS, sortSequence = 1017, description = "This trigger should be used when requesting future hold from SMS",
            input = [@DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
                    @DeoParameter(id = "HoldComment", type = String.class),
                    @DeoParameter(id = "Logpoint", type = String.class),
                    @DeoParameter(id = "Operation", type = String.class)])
    public void handleFutureHold(TiContainer container, String holdComment, String logpoint, String operation) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container,
                                               ("HoldComment"): holdComment,
                                               ("Logpoint"): logpoint,
                                               ("Operation"): operation,]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_FUTURE_HOLD, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_MISTI_STATUS, category = CATEGORY_SMS, sortSequence = 1018, description = "This DEO trigger should be used to get the equipment state in SMS",
            input = [])
    public void handleGetEquipmentStatus() {
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_QUERY_MISTI_STATUS, new HashMap<String, Object>())
    }

    @DeoTrigger(id = TRIGGER_MOVE_PREV_LOGPOINT, category = CATEGORY_SMS, sortSequence = 1019, description = "This trigger should be used when requesting SMW12 from SMS",
            input = [@DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)])
    public void handleMoveLotToPreviousLogpoint(TiContainer container) throws DeoExecutionException {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_SMS, TRIGGER_MOVE_PREV_LOGPOINT, bindingMap)
    }
}
