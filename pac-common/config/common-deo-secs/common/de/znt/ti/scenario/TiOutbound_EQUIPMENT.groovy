/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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
/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.services.secs.dto.S16F16ProcessJobMultiCreateWithCarriersAcknowledge
import de.znt.zsecs.SecsMessage

@DeoParameterRegistration(name = TiOutbound_EQUIPMENT.Name, type = TiOutbound_EQUIPMENT.class)
class TiOutbound_EQUIPMENT
    extends TiOutbound
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String Name = "TI-Outbound_EQUIPMENT"

    //E30 Generic Model for Communications and Control of Manufacturing Equipment (GEM)
    public static final String TRIGGER_S1F3_QUERY_VARIABLE_VALUE                      = "S1F3_QueryVariableValue"
    public static final String TRIGGER_S2F3x_SYNCHRONIZE_EVENT_REPORT                 = "S2Fx_SynchronizeEventReport"
    public static final String TRIGGER_S2F13_EQUIPMENT_CONSTANT_REQUEST               = "S2F13_EquipmentConstantRequest"
    public static final String TRIGGER_S2F15_SET_EQUIPMENT_CONSTANT                   = "S2F15_SetEquipmentConstant"
    public static final String TRIGGER_S2F21_SEND_REMOTE_COMMAND                      = "S2F21_SendRemoteCommand"
    public static final String TRIGGER_S2F23_START_TRACE_DATA                         = "S2F23_StartTraceData"
    public static final String TRIGGER_S2F23_STOP_TRACE_DATA                          = "S2F23_StopTraceData"
    public static final String TRIGGER_S2F31_SET_EQUIPMENT_TIME                       = "S2F31_SetEquipmentTime"
    public static final String TRIGGER_S2F41_SELECT_PROCESS_PROGRAM                   = "S2F41_SelectProcessProgram"
    public static final String TRIGGER_S2F41_START_EQUIPMENT                          = "S2F41_StartEquipment"
    public static final String TRIGGER_S2F41_STOP_EQUIPMENT                           = "S2F41_StopEquipment"
    public static final String TRIGGER_S2F41_RESET_STATISTIC                          = "S2F41_ResetStatistic"
    public static final String TRIGGER_S2F41_GENERAL_HOST_COMMAND                     = "S2F41_GeneralHostCommand"
    public static final String TRIGGER_S2F41_GENERAL_HOST_COMMAND_WITH_SECS_COMPONENT = "S2F41_GeneralHostCommandWithSecsComponent"
    public static final String TRIGGER_S2F41_GENERAL_HOST_COMMAND_WITH_RETURN_ACK     = "S2F41_GeneralHostCommandWithReturnAck"
    public static final String TRIGGER_S3Fx_DATA_SET_TRANSFERS                        = "S3Fx_DataSetTransfers"
    public static final String TRIGGER_S5F3_SYNCHRONIZE_ALARM                         = "S5F3_SynchronizeAlarm"
    public static final String TRIGGER_S7F1_PROCESS_PROGRAM_LOAD_INQUIRE              = "S7F1_ProcessProgramLoadInquire"
    public static final String TRIGGER_S7F3_DOWNLOAD_PROCESS_PROGRAM                  = "S7F3_DownloadProcessProgram"
    public static final String TRIGGER_S7F5_UPLOAD_PROCESS_PROGRAM                    = "S7F5_UploadProcessProgram"
    public static final String TRIGGER_S7F17_DELETE_PROCESS_PROGRAM                   = "S7F17_DeleteProcessProgram"
    public static final String TRIGGER_S7F19_REQUEST_PROCESS_PROGRAM_LIST             = "S7F19_RequestProcessProgramList"
    public static final String TRIGGER_S7F23_FORMATTED_PROCESS_PROGRAM_SEND           = "S7F23_FormattedProcessProgramSend"
    public static final String TRIGGER_S7F25_FORMATTED_PROCESS_PROGRAM_REQUEST        = "S7F25_FormattedProcessProgramRequest"
    public static final String TRIGGER_S10F3_SEND_TERMINAL_MESSAGE                    = "S10F3_SendTerminalMessage"
    public static final String TRIGGER_S10F5_SEND_TERMINAL_MESSAGE_MULTI_BLOCK        = "S10F5_SendTerminalMessageMultiBlock"

    //E40 Standard for Processing Management
    public static final String TRIGGER_S16F3_PROCESS_JOB_CREATE                     = "S16F3_ProcessJobCreate"
    public static final String TRIGGER_S16F5_PROCESS_JOB_COMMAND                    = "S16F5_ProcessJobCommand"
    public static final String TRIGGER_S16F11_PROCESS_JOB_CREATE_ENHANCE            = "S16F11_ProcessJobCreateEnhance"
    public static final String TRIGGER_S16F15_PROCESS_JOB_MULTI_CREATE_WITH_CARRIER = "S16F15_ProcessJobMultiCreateWithCarriers"
    public static final String TRIGGER_S16F15_PROCESS_JOB_MULTI_CREATE_WITH_CARRIER_RECIPE_PARAM = "S16F15_ProcessJobMultiCreateWithCarriersRecipeParam"
    public static final String TRIGGER_S16F17_PROCESS_JOB_DEQUEUE                   = "S16F17_ProcessJobDequeue"
    public static final String TRIGGER_S16F19_PROCESS_JOB_GET_ALL_JOBS              = "S16F19_ProcessJobGetAllJobs"
    public static final String TRIGGER_S16F21_PROCESS_JOB_GET_SPACE                 = "S16F21_ProcessJobGetSpace"
    public static final String TRIGGER_S14F1_GET_ATTR                               = "S14F1_GetAttr"

    //E87 Specification for Carrier Management (CMS)
    public static final String TRIGGER_S3F17_CARRIER_ACTION         = "S3F17_CarrierAction"
    public static final String TRIGGER_S3F17_PROCEED_WITH_CARRIER   = "S3F17_ProceedWithCarrier"
    public static final String TRIGGER_S3F17_CARRIER_RE_CREATE      = "S3F17_CarrierReCreate"
    public static final String TRIGGER_S3F17_CANCEL_CARRIER         = "S3F17_CancelCarrier"
    public static final String TRIGGER_S3F17_CANCEL_CARRIER_AT_PORT = "S3F17_CancelCarrierAtPort"
    public static final String TRIGGER_S3F25_RESERVE_AT_PORT        = "S3F25_ReserveAtPort"
    public static final String TRIGGER_S3F27_CHANGE_ACCESS          = "S3F27_ChangeAccess"

    //E90 Specification for Substrate Tracking
    public static final String TRIGGER_S14F9_CREATE_CONTROL_JOB      = "S14F9_CreateControlJob"
    public static final String TRIGGER_S14F19_PROCEED_WITH_SUBSTRATE = "S14F19_ProceedWithSubstrate"
    public static final String TRIGGER_S14F19_CANCEL_SUBSTRATE       = "S14F19_CancelSubstrate"

    //E94 Specification for Control Job Management
    public static final String TRIGGER_S16F27_CONTROL_JOB_COMMAND = "S16F27_ControlJobCommand"

    @DeoTrigger(id = TRIGGER_S1F3_QUERY_VARIABLE_VALUE, category = CATEGORY_EQUIPMENT, sortSequence = 1000,
        description = "This DEO trigger should be used to initiate the sending of a request for executing a query variable value",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleS1F3QueryVariableValue(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S1F3_QUERY_VARIABLE_VALUE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F3x_SYNCHRONIZE_EVENT_REPORT, category = CATEGORY_EQUIPMENT, sortSequence = 1001,
        description = "This DEO trigger should be used to synchronize equipment event reports",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS2F3xSynchronizeEventReport(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F3x_SYNCHRONIZE_EVENT_REPORT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F13_EQUIPMENT_CONSTANT_REQUEST, category = CATEGORY_EQUIPMENT, sortSequence = 1002,
        description = "This DEO trigger should be used to request equipment constants",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleS2F13EquipmentConstantRequest(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F13_EQUIPMENT_CONSTANT_REQUEST, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F15_SET_EQUIPMENT_CONSTANT, category = CATEGORY_EQUIPMENT, sortSequence = 1003,
        description = "This DEO trigger should be used to set equipment constants",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS2F15SetEquipmentConstant(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F15_SET_EQUIPMENT_CONSTANT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F21_SEND_REMOTE_COMMAND, category = CATEGORY_EQUIPMENT, sortSequence = 1004,
        description = "This DEO trigger should be used to send remote commands to the equipment",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS2F21SendRemoteCommand(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F21_SEND_REMOTE_COMMAND, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F23_START_TRACE_DATA, category = CATEGORY_EQUIPMENT, sortSequence = 1005,
        description = "This DEO trigger should be used to start trace data collection",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS2F23StartTraceData(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F23_START_TRACE_DATA, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F23_STOP_TRACE_DATA, category = CATEGORY_EQUIPMENT, sortSequence = 1006,
        description = "This DEO trigger should be used to stop trace data collection",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS2F23StopTraceData(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F23_STOP_TRACE_DATA, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F31_SET_EQUIPMENT_TIME, category = CATEGORY_EQUIPMENT, sortSequence = 1007,
        description = "This DEO trigger should be used to set the equipment time",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class)
        ])
    public void handleS2F31SetEquipmentTime(String serviceName)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F31_SET_EQUIPMENT_TIME, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F41_SELECT_PROCESS_PROGRAM, category = CATEGORY_EQUIPMENT, sortSequence = 1008,
        description = "This DEO trigger should be used to select a process program",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS2F41SelectProcessProgram(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F41_SELECT_PROCESS_PROGRAM, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F41_START_EQUIPMENT, category = CATEGORY_EQUIPMENT, sortSequence = 1008,
        description = "This DEO trigger should be used to start the equipment",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS2F41StartEquipment(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F41_START_EQUIPMENT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F41_STOP_EQUIPMENT, category = CATEGORY_EQUIPMENT, sortSequence = 1008,
        description = "This DEO trigger should be used to stop the equipment",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS2F41StopEquipment(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F41_STOP_EQUIPMENT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F41_RESET_STATISTIC, category = CATEGORY_EQUIPMENT, sortSequence = 1008,
        description = "This DEO trigger should be used to reset equipment statistics",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS2F41ResetStatistic(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F41_RESET_STATISTIC, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F41_GENERAL_HOST_COMMAND, category = CATEGORY_EQUIPMENT, sortSequence = 1008,
        description = "This DEO trigger should be used to send general host commands to the equipment",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS2F41GeneralHostCommand(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F41_GENERAL_HOST_COMMAND, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F41_GENERAL_HOST_COMMAND_WITH_SECS_COMPONENT, category = CATEGORY_EQUIPMENT, sortSequence = 1008,
        description = "This DEO trigger should be used to send general host commands to the equipment, the binding parameter are using SecsComponent",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS2F41GeneralHostCommandWithSecsComponent(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F41_GENERAL_HOST_COMMAND_WITH_SECS_COMPONENT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S2F41_GENERAL_HOST_COMMAND_WITH_RETURN_ACK, category = CATEGORY_EQUIPMENT, sortSequence = 1009,
            description = "This DEO trigger should be used to send general host commands to the equipment and return with the ACK from equipment",
            input = [
                    @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = Byte.class))
    public byte handleS2F41GeneralHostCommandWithReturnAck(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S2F41_GENERAL_HOST_COMMAND_WITH_RETURN_ACK, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S3Fx_DATA_SET_TRANSFERS, category = CATEGORY_EQUIPMENT, sortSequence = 1010,
        description = "This DEO trigger should be used to transfer data sets",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS3FxDataSetTransfers(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S3Fx_DATA_SET_TRANSFERS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S3F17_CARRIER_ACTION, category = CATEGORY_EQUIPMENT, sortSequence = 1011,
        description = "This DEO trigger should be used to trigger carrier action",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS3F17CarrierAction(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S3F17_CARRIER_ACTION, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S3F17_PROCEED_WITH_CARRIER, category = CATEGORY_EQUIPMENT, sortSequence = 1012,
        description = "This DEO trigger should be used to proceed with a carrier",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS3F17ProceedWithCarrier(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S3F17_PROCEED_WITH_CARRIER, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S3F17_CARRIER_RE_CREATE, category = CATEGORY_EQUIPMENT, sortSequence = 1013,
        description = "This DEO trigger should be used to recreate a carrier",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS3F17CarrierReCreate(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S3F17_CARRIER_RE_CREATE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S3F17_CANCEL_CARRIER, category = CATEGORY_EQUIPMENT, sortSequence = 1014,
        description = "This DEO trigger should be used to cancel a carrier",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS3F17CancelCarrier(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S3F17_CANCEL_CARRIER, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S3F17_CANCEL_CARRIER_AT_PORT, category = CATEGORY_EQUIPMENT, sortSequence = 1015,
        description = "This DEO trigger should be used to cancel a carrier at port",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS3F17CancelCarrierAtPort(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S3F17_CANCEL_CARRIER_AT_PORT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S3F25_RESERVE_AT_PORT, category = CATEGORY_EQUIPMENT, sortSequence = 1016,
        description = "This DEO trigger should be used to reserve a port",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS3F25ReserveAtPort(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S3F25_RESERVE_AT_PORT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S3F27_CHANGE_ACCESS, category = CATEGORY_EQUIPMENT, sortSequence = 1017,
        description = "This DEO trigger should be used to change access",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS3F27ChangeAccess(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S3F27_CHANGE_ACCESS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S5F3_SYNCHRONIZE_ALARM, category = CATEGORY_EQUIPMENT, sortSequence = 1018,
        description = "This DEO trigger should be used to synchronize alarms",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class)
        ])
    public void handleS5F3SynchronizeAlarm(String serviceName)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S5F3_SYNCHRONIZE_ALARM, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S7F1_PROCESS_PROGRAM_LOAD_INQUIRE, category = CATEGORY_EQUIPMENT, sortSequence = 1019,
        description = "This DEO trigger should be used to download a process program",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS7F1ProcessProgramLoadInquire(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S7F1_PROCESS_PROGRAM_LOAD_INQUIRE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S7F3_DOWNLOAD_PROCESS_PROGRAM, category = CATEGORY_EQUIPMENT, sortSequence = 1020,
        description = "This DEO trigger should be used to download a process program",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS7F3DownloadProcessProgram(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S7F3_DOWNLOAD_PROCESS_PROGRAM, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S7F5_UPLOAD_PROCESS_PROGRAM, category = CATEGORY_EQUIPMENT, sortSequence = 1021,
        description = "This DEO trigger should be used to upload a process program",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleS7F5UploadProcessProgram(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S7F5_UPLOAD_PROCESS_PROGRAM, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S7F17_DELETE_PROCESS_PROGRAM, category = CATEGORY_EQUIPMENT, sortSequence = 1022,
        description = "This DEO trigger should be used to delete a process program",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS7F17DeleteProcessProgram(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S7F17_DELETE_PROCESS_PROGRAM, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S7F19_REQUEST_PROCESS_PROGRAM_LIST, category = CATEGORY_EQUIPMENT, sortSequence = 1023,
        description = "This DEO trigger should be used to request the list of process programs",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleS7F19RequestProcessProgramList(String serviceName)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S7F19_REQUEST_PROCESS_PROGRAM_LIST, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S7F23_FORMATTED_PROCESS_PROGRAM_SEND, category = CATEGORY_EQUIPMENT, sortSequence = 1024,
            description = "This DEO trigger should be used to request a formatted process program",
            input = [
                    @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = LinkedHashMap.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public LinkedHashMap handleS7F23FormattedProcessProgramSend(String serviceName, LinkedHashMap<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S7F23_FORMATTED_PROCESS_PROGRAM_SEND, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S7F25_FORMATTED_PROCESS_PROGRAM_REQUEST, category = CATEGORY_EQUIPMENT, sortSequence = 1024,
        description = "This DEO trigger should be used to request a formatted process program",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = LinkedHashMap.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public LinkedHashMap handleS7F25FormattedProcessProgramRequest(String serviceName, LinkedHashMap<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S7F25_FORMATTED_PROCESS_PROGRAM_REQUEST, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S10F3_SEND_TERMINAL_MESSAGE, category = CATEGORY_EQUIPMENT, sortSequence = 1025,
        description = "This DEO trigger should be used to send a terminal message",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS10F3SendTerminalMessage(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S10F3_SEND_TERMINAL_MESSAGE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S10F5_SEND_TERMINAL_MESSAGE_MULTI_BLOCK, category = CATEGORY_EQUIPMENT, sortSequence = 1026,
        description = "This DEO trigger should be used to send a multi-block terminal message",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS10F5SendTerminalMessage(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S10F5_SEND_TERMINAL_MESSAGE_MULTI_BLOCK, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S14F9_CREATE_CONTROL_JOB, category = CATEGORY_EQUIPMENT, sortSequence = 1027,
        description = "This DEO trigger should be used to create a control job",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS14F9createControlJob(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S14F9_CREATE_CONTROL_JOB, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S14F19_PROCEED_WITH_SUBSTRATE, category = CATEGORY_EQUIPMENT, sortSequence = 1028,
        description = "This DEO trigger should be used to proceed with a substrate",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS14F19ProceedWithSubstrate(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S14F19_PROCEED_WITH_SUBSTRATE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S14F19_CANCEL_SUBSTRATE, category = CATEGORY_EQUIPMENT, sortSequence = 1029,
        description = "This DEO trigger should be used to cancel a substrate",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS14F19CancelSubstrate(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S14F19_CANCEL_SUBSTRATE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S16F3_PROCESS_JOB_CREATE, category = CATEGORY_EQUIPMENT, sortSequence = 1030,
        description = "This DEO trigger should be used to create a process job",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS16F3ProcessJobCreate(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S16F3_PROCESS_JOB_CREATE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S16F5_PROCESS_JOB_COMMAND, category = CATEGORY_EQUIPMENT, sortSequence = 1031,
        description = "This DEO trigger should be used to send a process job command",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS16F5ProcessJobCommand(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S16F5_PROCESS_JOB_COMMAND, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S16F11_PROCESS_JOB_CREATE_ENHANCE, category = CATEGORY_EQUIPMENT, sortSequence = 1032
        ,
        description = "This DEO trigger should be used to create process jobs with enhanced process job command",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PROCESS_JOB, type = TiProcessJob.class)
        ],
        result = @DeoParameter(id = BINDING_RESULT, type = LinkedHashMap.class))
    public LinkedHashMap handleS16F11ProcessJobCreateEnhanced(String serviceName, TiProcessJob tiProcessJob)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PROCESS_JOB): tiProcessJob]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S16F11_PROCESS_JOB_CREATE_ENHANCE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S16F15_PROCESS_JOB_MULTI_CREATE_WITH_CARRIER, category = CATEGORY_EQUIPMENT, sortSequence = 1033
        ,
        description = "This DEO trigger should be used to create multiple process jobs with carriers",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PROCESS_JOB, type = TiProcessJob.class)
        ],
        result = @DeoParameter(id = BINDING_RESULT, type = S16F16ProcessJobMultiCreateWithCarriersAcknowledge.class))
    public S16F16ProcessJobMultiCreateWithCarriersAcknowledge handleS16F15ProcessJobMultiCreateWithCarriers(String serviceName, TiProcessJob tiProcessJob)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PROCESS_JOB): tiProcessJob]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S16F15_PROCESS_JOB_MULTI_CREATE_WITH_CARRIER, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S16F17_PROCESS_JOB_DEQUEUE, category = CATEGORY_EQUIPMENT, sortSequence = 1034,
        description = "This DEO trigger should be used to dequeue a process job",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = ArrayList.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Boolean.class))
    public boolean handleS16F17ProcessJobDequeue(String serviceName, ArrayList parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S16F17_PROCESS_JOB_DEQUEUE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S16F19_PROCESS_JOB_GET_ALL_JOBS, category = CATEGORY_EQUIPMENT, sortSequence = 1035,
        description = "This DEO trigger should be used to get all process jobs",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleS16F19ProcessJobGetAllJobs(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S16F19_PROCESS_JOB_GET_ALL_JOBS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S16F21_PROCESS_JOB_GET_SPACE, category = CATEGORY_EQUIPMENT, sortSequence = 1036,
        description = "This DEO trigger should be used to get the available process job space",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Integer.class))
    public Integer handleS16F21ProcessJobGetSpace(String serviceName)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S16F21_PROCESS_JOB_GET_SPACE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S16F27_CONTROL_JOB_COMMAND, category = CATEGORY_EQUIPMENT, sortSequence = 1037,
        description = "This DEO trigger should be used to send a control job command",
        input = [
            @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleS16F27ControlJobCommand(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S16F27_CONTROL_JOB_COMMAND, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S16F15_PROCESS_JOB_MULTI_CREATE_WITH_CARRIER_RECIPE_PARAM, category = CATEGORY_EQUIPMENT, sortSequence = 1038
            ,
            description = "This DEO trigger should be used to create multiple process jobs with carriers and recipe parameters",
            input = [
                    @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
                    @DeoParameter(id = BINDING_PROCESS_JOB, type = TiProcessJob.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ],
            result = @DeoParameter(id = BINDING_RESULT, type = S16F16ProcessJobMultiCreateWithCarriersAcknowledge.class))
    public S16F16ProcessJobMultiCreateWithCarriersAcknowledge handleS16F15ProcessJobMultiCreateWithCarriersRecipeParam(String serviceName, TiProcessJob tiProcessJob, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PROCESS_JOB): tiProcessJob, (BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S16F15_PROCESS_JOB_MULTI_CREATE_WITH_CARRIER_RECIPE_PARAM, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_S14F1_GET_ATTR, category = CATEGORY_EQUIPMENT, sortSequence = 1039
            ,
            description = "This DEO trigger should be used to get the object attributes",
            input = [
                    @DeoParameter(id = BINDING_SECS_SERVICE_NAME, type = String.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ],
            result = @DeoParameter(id = BINDING_RESULT, type = SecsMessage.class))
    public SecsMessage handleS14F1GetAttr(String serviceName, Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_SECS_SERVICE_NAME): serviceName, (BINDING_PARAMETERS): parameters]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_EQUIPMENT, TRIGGER_S14F1_GET_ATTR, bindingMap)
    }
}
