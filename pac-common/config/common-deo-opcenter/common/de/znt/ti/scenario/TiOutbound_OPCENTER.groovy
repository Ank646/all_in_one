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

import de.znt.camstar.custom.service.dto.TiLotCarriersSetupResponseDto.ResponseData.CurrentLotCarriers.CurrentLotCarriersItem
import de.znt.discretemfg.domainobject.datacollection.DataCollectionPlan
import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.Carrier
import de.znt.discretemfg.domainobject.material.Item
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.deo.RequiresDeoEventDispatcher
import de.znt.pac.deo.annotations.DeoParameter
import de.znt.pac.deo.annotations.DeoParameterRegistration
import de.znt.pac.deo.annotations.DeoTrigger
import de.znt.pac.domainobject.material.TiMaterial

@DeoParameterRegistration(name = TiOutbound_OPCENTER.NAME, type = TiOutbound_OPCENTER.class)
class TiOutbound_OPCENTER
    extends TiOutbound
    implements RequiresDeoEventDispatcher
{
    // Adapt Name (must be unique from other deo providers) so it can be found by the deo event dispatcher
    public static final String NAME = "TI-Outbound_OPCENTER"

    public static final String TRIGGER_QUERY_CONTAINER_DETAILS       = "QueryContainerDetails"
    public static final int    SORT_SEQUENCE_QUERY_CONTAINER_DETAILS = 1000

    public static final String TRIGGER_QUERY_EQUIPMENT_SETUP_DETAILS       = "QueryEquipmentSetupDetails"
    public static final int    SORT_SEQUENCE_QUERY_EQUIPMENT_SETUP_DETAILS = 1001

    public static final String TRIGGER_QUERY_MATERIAL_SETUP_DETAILS       = "QueryMaterialSetupDetails"
    public static final int    SORT_SEQUENCE_QUERY_MATERIAL_SETUP_DETAILS = 1002

    public static final String TRIGGER_QUERY_WIP_DATA_SETUP_DETAILS       = "QueryWipDataSetupDetails"
    public static final int    SORT_SEQUENCE_QUERY_WIP_DATA_SETUP_DETAILS = 1003

    public static final String TRIGGER_GET_LOT_FOR_CARRIER       = "GetLotForCarrier"
    public static final int    SORT_SEQUENCE_GET_LOT_FOR_CARRIER = 1004

    public static final String TRIGGER_GET_LOT_DATA       = "GetLotData"
    public static final int    SORT_SEQUENCE_GET_LOT_DATA = 1005

    public static final String TRIGGER_GET_LOT_WAFERS       = "GetLotWafers"
    public static final int    SORT_SEQUENCE_GET_LOT_WAFERS = 1006

    public static final String TRIGGER_WIP_MAIN_MOVE_IN       = "WIPMainMoveIn"
    public static final int    SORT_SEQUENCE_WIP_MAIN_MOVE_IN = 1007

    public static final String TRIGGER_EQUIPMENT_SETUP       = "EquipmentSetup"
    public static final int    SORT_SEQUENCE_EQUIPMENT_SETUP = 1008

    public static final String TRIGGER_MATERIAL_SETUP       = "MaterialSetup"
    public static final int    SORT_SEQUENCE_MATERIAL_SETUP = 1009

    public static final String TRIGGER_WIP_MAIN_TRACK_IN       = "WIPMainTrackIn"
    public static final int    SORT_SEQUENCE_WIP_MAIN_TRACK_IN = 1010

    public static final String TRIGGER_WIP_MAIN_TRACK_OUT       = "WIPMainTrackOut"
    public static final int    SORT_SEQUENCE_WIP_MAIN_TRACK_OUT = 1011

    public static final String TRIGGER_WIP_MAIN_MOVE_OUT       = "WIPMainMoveOut"
    public static final int    SORT_SEQUENCE_WIP_MAIN_MOVE_OUT = 1012

    public static final String TRIGGER_WIP_MAIN_TRACK_OUT_0       = "WIPMainTrackOut_0"
    public static final int    SORT_SEQUENCE_WIP_MAIN_TRACK_OUT_0 = 1013

    public static final String TRIGGER_WIP_MAIN_MOVE_NON_STANDARD       = "WIPMainMoveNonStandard"
    public static final int    SORT_SEQUENCE_WIP_MAIN_MOVE_NON_STANDARD = 1014

    public static final String TRIGGER_SUBMIT_WIP_DATA       = "SubmitWIPData"
    public static final int    SORT_SEQUENCE_SUBMIT_WIP_DATA = 1015

    public static final String TRIGGER_LOT_CARRIER_SETUP       = "LotCarrierSetup"
    public static final int    SORT_SEQUENCE_LOT_CARRIER_SETUP = 1016

    public static final String TRIGGER_QUERY_CARRIER_SLOT_MAP       = "QueryCarrierSlotMap"
    public static final int    SORT_SEQUENCE_QUERY_CARRIER_SLOT_MAP = 1017

    public static final String TRIGGER_QUERY_ITEM_REJECTS_LOSS_REASON       = "QueryItemRejectsLossReason"
    public static final int    SORT_SEQUENCE_QUERY_ITEM_REJECTS_LOSS_REASON = 1018

    public static final String TRIGGER_QUERY_ITEM_REJECTS_CATEGORY       = "QueryItemRejectsCategory"
    public static final int    SORT_SEQUENCE_QUERY_ITEM_REJECTS_CATEGORY = 1019

    public static final String TRIGGER_QUERY_ITEM_REJECTS_TYPE       = "QueryItemRejectsType"
    public static final int    SORT_SEQUENCE_QUERY_ITEM_REJECTS_TYPE = 1020

    public static final String TRIGGER_SUBMIT_LOT_REJECTS       = "SubmitLotRejects"
    public static final int    SORT_SEQUENCE_SUBMIT_LOT_REJECTS = 1021

    public static final String TRIGGER_SUBMIT_ADHOC_WIP_DATA       = "SubmitAdhocWipData"
    public static final int    SORT_SEQUENCE_SUBMIT_ADHOC_WIP_DATA = 1022

    public static final String TRIGGER_SET_LOT_COMMENT       = "SetLotComment"
    public static final int    SORT_SEQUENCE_SET_LOT_COMMENT = 1023

    public static final String TRIGGER_WIP_MAIN_VALIDATION       = "WIPMainValidation"
    public static final int    SORT_SEQUENCE_WIP_MAIN_VALIDATION = 1024

    public static final String TRIGGER_GET_CARRIER           = "GetLotCarrier"
    public static final int    SORT_SEQUENCE_GET_LOT_CARRIER = 1025

    public static final String TRIGGER_LOT_ON_HOLD       = "LotOnHold"
    public static final int    SORT_SEQUENCE_LOT_ON_HOLD = 1026

    public static final String TRIGGER_SET_EQUIPMENT_STATE       = "SetEquipmentState"
    public static final int    SORT_SEQUENCE_SET_EQUIPMENT_STATE = 1027

    public static final String TRIGGER_GET_EQUIPMENT_STATE       = "GetEquipmentState"
    public static final int    SORT_SEQUENCE_GET_EQUIPMENT_STATE = 1028

    public static final String TRIGGER_ADD_MATERIAL_SETUP       = "AddMaterialSetup"
    public static final int    SORT_SEQUENCE_ADD_MATERIAL_SETUP = 1029

    public static final String TRIGGER_START_WAFER_EXCHANGER       = "TiWfrExchStart"
    public static final int    SORT_SEQUENCE_START_WAFER_EXCHANGER = 1030

    public static final String TRIGGER_COMPLETE_WAFER_EXCHANGER       = "TiWfrExchComplete"
    public static final int    SORT_SEQUENCE_COMPLETE_WAFER_EXCHANGER = 1031

    public static final String TRIGGER_WAFER_EXCHANGER_CONTAINER_QUERY       = "TiWfrExchContainerQuery"
    public static final int    SORT_SEQUENCE_WAFER_EXCHANGER_CONTAINER_QUERY = 1032

    public static final String TRIGGER_WAFER_EXCHANGER_SELECTION_TYPE_QUERY       = "TiWfrExchSelectionTypeQuery"
    public static final int    SORT_SEQUENCE_WAFER_EXCHANGER_SELECTION_TYPE_QUERY = 1033

    public static final String TRIGGER_WAFER_EXCHANGER_SPLIT_DETAIL_QUERY       = "TiWfrExchSplitDetailQuery"
    public static final int    SORT_SEQUENCE_WAFER_EXCHANGER_SPLIT_DETAIL_QUERY = 1034

    public static final String TRIGGER_WAFER_EXCHANGER_ITEM_DETAIL_QUERY       = "TiWfrExchItemDetailQuery"
    public static final int    SORT_SEQUENCE_WAFER_EXCHANGER_ITEM_DETAIL_QUERY = 1035

    public static final String TRIGGER_START_SCHEDULE_PLAN       = "TiStartSchedulePlan"
    public static final int    SORT_SEQUENCE_START_SCHEDULE_PLAN = 1036

    public static final String TRIGGER_LOT_MODIFY_ATTRIBUTES       = "LotModifyAttributes"
    public static final int    SORT_SEQUENCE_LOT_MODIFY_ATTRIBUTES = 1037

    public static final String TRIGGER_USER_QUERY       = "UserQuery"
    public static final int    SORT_SEQUENCE_USER_QUERY = 1038

    public static final String TRIGGER_QUERY_LOT_COUNT_VARIANCE       = "QueryLotCountVariance"
    public static final int    SORT_SEQUENCE_QUERY_LOT_COUNT_VARIANCE = 1039

    public static final String TRIGGER_LOT_COUNT_VARIANCE       = "LotCountVariance"
    public static final int    SORT_SEQUENCE_LOT_COUNT_VARIANCE = 1040

    public static final String TRIGGER_LOT_MODIFY_WAFERS       = "LotModifyWafers"
    public static final int    SORT_SEQUENCE_LOT_MODIFY_WAFERS = 1041

    public static final String TRIGGER_GET_LOT_WIP_FLAG_DATA       = "GetLotWIPFlagData"
    public static final int    SORT_SEQUENCE_GET_LOT_WIP_FLAG_DATA = 1042

    public static final String TRIGGER_SUBMIT_CONSUME_MATERIAL_BY_ITEM       = "SubmitConsumeMaterialByItem"
    public static final int    SORT_SEQUENCE_SUBMIT_CONSUME_MATERIAL_BY_ITEM = 1043

    public static final String TRIGGER_ONLINE_QUERY       = "OnlineQuery"
    public static final int    SORT_SEQUENCE_ONLINE_QUERY = 1044

    public static final String TRIGGER_QUERY_LOT_MODIFY_WAFERS       = "QueryLotModifyWafers"
    public static final int    SORT_SEQUENCE_QUERY_LOT_MODIFY_WAFERS = 1045

    public static final String TRIGGER_VALIDATE_CARRIER       = "ValidateCarrier"
    public static final int    SORT_SEQUENCE_VALIDATE_CARRIER = 1046

    public static final String DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER = "WipOpByMainContainer"
    public static final String DEO_PARAMETER_VALIDATE_ONLY            = "ValidateOnly"

    public static final String TRIGGER_QUERY_LOT_TOTAL_DIES       = "QueryLotTotalDies"
    public static final int    SORT_SEQUENCE_QUERY_LOT_TOTAL_DIES = 1047

    public static final String TRIGGER_QUERY_DOCUMENT_SET       = "QueryDocumentSet"
    public static final int    SORT_SEQUENCE_QUERY_DOCUMENT_SET = 1048

    public static final String TRIGGER_GET_LOT_DOCUMENT_SET       = "GetLotDocumentSet"
    public static final int    SORT_SEQUENCE_GET_LOT_DOCUMENT_SET = 1049

    public static final String TRIGGER_ASSIGN_CARRIER_SLOT_MAP       = "AssignCarrierSlotMap"
    public static final int    SORT_SEQUENCE_ASSIGN_CARRIER_SLOT_MAP = 1050

    public static final String TRIGGER_QUERY_WAFER_CARRIER_SLOT_MAP       = "QueryWaferCarrierSlotMap"
    public static final int    SORT_SEQUENCE_QUERY_WAFER_CARRIER_SLOT_MAP = 1051

    public static final String TRIGGER_QUERY_EQUIPMENT_RECIPE       = "QueryEquipmentRecipe"
    public static final int    SORT_SEQUENCE_QUERY_EQUIPMENT_RECIPE = 1052

    public static final String TRIGGER_INCREASE_EQUIPMENT_THRUPUT       = "IncreaseEquipmentThruput"
    public static final int    SORT_SEQUENCE_INCREASE_EQUIPMENT_THRUPUT = 1053

    public static final String TRIGGER_ADJUST_EQUIPMENT_USAGE       = "AdjustEquipmentUsage"
    public static final int    SORT_SEQUENCE_ADJUST_EQUIPMENT_USAGE = 1054

    public static final String TRIGGER_GET_MAINTENANCE_STATUSES       = "GetMaintenanceStatuses"
    public static final int    SORT_SEQUENCE_GET_MAINTENANCE_STATUSES = 1055

    public static final String TRIGGER_IS_EQUIPMENT_PAST_DUE_MAINTENANCE       = "IsEquipmentPastDueMaintenance"
    public static final int    SORT_SEQUENCE_IS_EQUIPMENT_PAST_DUE_MAINTENANCE = 1056

    public static final String TRIGGER_LOT_SPLIT_BY_WAFERS       = "LotSplitByWafers"
    public static final int    SORT_SEQUENCE_LOT_SPLIT_BY_WAFERS = 1057

    public static final String TRIGGER_LOT_COMBINE_BY_WAFERS       = "LotCombineByWafers"
    public static final int    SORT_SEQUENCE_LOT_COMBINE_BY_WAFERS = 1058

    public static final String TRIGGER_QUERY_EMPLOYEE       = "QueryEmployee"
    public static final int    SORT_SEQUENCE_QUERY_EMPLOYEE = 1059

    public static final String TRIGGER_NEW_CARRIER      = "NewCarrier"
    public static final int    SORT_SEQUENCE_NEW_CARRIER = 1060

    public static final String TRIGGER_LOT_WAFER_RING_SETUP      = "TILotWaferRingsSetup"
    public static final int    SORT_SEQUENCE_LOT_WAFER_RING_SETUP = 1061

    public static final String TRIGGER_GET_LOT_FACTORY_PROCESS_DATA       = "GetLotFactoryProcess"
    public static final int    SORT_SEQUENCE_GET_LOT_FACTORY_PROCESS_DATA = 1062

    public static final String TRIGGER_LOT_REWORK       = "LotRework"
    public static final int    SORT_SEQUENCE_LOT_REWORK = 1063

    public static final String TRIGGER_3WAY_BUYOFF_LABEL        = "TI3WayBuyOffLabel"
    public static final int    SORT_SEQUENCE_3WAY_BUYOFF_LABEL = 1064

    public static final String TRIGGER_LOT_BINS_IN_PROCESS      = "LotBinsInProcess"
    public static final int SORT_SEQUENCE_LOT_BINS_IN_PROCESS   = 1065

    public static final String TRIGGER_QUERY_LOT_BINS_IN_PROCESS      = "QueryLotBinsInProcess"
    public static final int SORT_SEQUENCE_QUERY_LOT_BINS_IN_PROCESS   = 1066

    public static final String TRIGGER_DISASSOCIATE_MULTI_LOT_CARRIER_SETUP          = "DisAssociateMultiLotCarrierSetup"
    public static final int SORT_SEQUENCE_DISASSOCIATE_MULTI_LOT_CARRIER_SETUP       = 1067

    @DeoTrigger(id = TRIGGER_QUERY_CONTAINER_DETAILS, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_CONTAINER_DETAILS,
        description = "This DEO trigger should be used to query container details from Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)
        ])
    public void handleQueryContainerDetails(TiContainer container)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_CONTAINER_DETAILS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_EQUIPMENT_SETUP_DETAILS, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_EQUIPMENT_SETUP_DETAILS,
        description = "This DEO trigger should be used to query equipment setup details from Opcenter",
        input = [
        ])
    public void handleQueryEquipmentSetupDetails()
    {
        def bindingMap = (HashMap<String, ?>) []
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_EQUIPMENT_SETUP_DETAILS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_MATERIAL_SETUP_DETAILS, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_MATERIAL_SETUP_DETAILS,
        description = "This DEO trigger should be used to query material setup details from Opcenter",
        input = [
        ])
    public void handleQueryMaterialSetupDetails()
    {
        def bindingMap = (HashMap<String, ?>) []
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_MATERIAL_SETUP_DETAILS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_WIP_DATA_SETUP_DETAILS, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_WIP_DATA_SETUP_DETAILS,
        description = "This DEO trigger should be used to query WIP data setup details from Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)
        ])
    public void handleQueryWipDataSetupDetails(TiContainer container)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_WIP_DATA_SETUP_DETAILS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_LOT_FOR_CARRIER, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_GET_LOT_FOR_CARRIER,
        description = "This DEO trigger should be used to get lot information for a carrier from Opcenter",
        input = [
            @DeoParameter(id = BINDING_CARRIER_ID, type = String.class)
        ], result = @DeoParameter(id = BINDING_LOT_ID, type = String.class))
    public String handleGetLotForCarrier(String carrierId)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CARRIER_ID): carrierId]
        def lotId = getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_GET_LOT_FOR_CARRIER, bindingMap)

        return lotId
    }

    @DeoTrigger(id = TRIGGER_GET_LOT_DATA, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_GET_LOT_DATA,
        description = "This DEO trigger should be used to retrieve lot data from Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)
        ])
    public void handleGetLotData(TiContainer container)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_GET_LOT_DATA, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_LOT_WAFERS, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_GET_LOT_WAFERS,
        description = "This DEO trigger should be used to retrieve lot wafers from Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)
        ])
    public void handleGetLotWafers(TiContainer container)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_GET_LOT_WAFERS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WIP_MAIN_MOVE_IN, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_WIP_MAIN_MOVE_IN,
        description = "This DEO trigger should be used to initiate a move-in operation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)
        ])
    public void handleWIPMainMoveIn(TiContainer container)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_WIP_MAIN_MOVE_IN, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_EQUIPMENT_SETUP, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_EQUIPMENT_SETUP,
        description = "This DEO trigger should be used to set up equipment in Opcenter",
        input = [
            @DeoParameter(id = BINDING_TOOL_LIST, type = ArrayList.class)
        ])
    public void handleEquipmentSetup(List<String> toolList)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_TOOL_LIST): toolList]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_EQUIPMENT_SETUP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_MATERIAL_SETUP, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_MATERIAL_SETUP,
        description = "This DEO trigger should be used to set up material in Opcenter",
        input = [
            @DeoParameter(id = BINDING_MATERIAL_LIST, type = ArrayList.class)
        ])
    public void handleMaterialSetup(List<TiMaterial> materialList)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_MATERIAL_LIST): materialList]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_MATERIAL_SETUP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_ADD_MATERIAL_SETUP, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_ADD_MATERIAL_SETUP,
        description = "This DEO trigger should be used to add material in domain object",
        input = [
            @DeoParameter(id = BINDING_MATERIAL_LOT_ID, type = String.class)
        ], result = @DeoParameter(id = BINDING_MATERIAL_LIST, type = List.class))
    public List<TiMaterial> handleAddMaterialSetup(String materialLotId)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_MATERIAL_LOT_ID): materialLotId]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_ADD_MATERIAL_SETUP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WIP_MAIN_TRACK_IN, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_WIP_MAIN_TRACK_IN,
        description = "This DEO trigger should be used to initiate a track in lot operation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = BINDING_CONTAINER_LIST, type = List.class),
            @DeoParameter(id = DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, type = Boolean.class),
            @DeoParameter(id = BINDING_EQUIPMENT_LIST, type = List.class),
            @DeoParameter(id = DEO_PARAMETER_VALIDATE_ONLY, type = Boolean.class)
        ])
    public void handleWIPMainTrackIn(TiProcessJob processJob, List containerList, boolean wipOpByMainContainer, List childEquipmentList, boolean validateOnly)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PROCESS_JOB): processJob, (BINDING_CONTAINER_LIST): containerList, (DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER): wipOpByMainContainer, (BINDING_EQUIPMENT_LIST): childEquipmentList, (DEO_PARAMETER_VALIDATE_ONLY): validateOnly]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_WIP_MAIN_TRACK_IN, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WIP_MAIN_TRACK_OUT, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_WIP_MAIN_TRACK_OUT,
        description = "This DEO trigger should be used to initiate a track out lot operation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = BINDING_CONTAINER_LIST, type = List.class),
            @DeoParameter(id = DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, type = Boolean.class)
        ])
    public void handleWIPMainTrackOut(TiProcessJob processJob, List containerList, boolean wipOpByMainContainer)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PROCESS_JOB): processJob, (BINDING_CONTAINER_LIST): containerList, (DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER): wipOpByMainContainer]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_WIP_MAIN_TRACK_OUT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WIP_MAIN_MOVE_OUT, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_WIP_MAIN_MOVE_OUT,
        description = "This DEO trigger should be used to initiate a move out operation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)
        ])
    public void handleWIPMainMoveOut(TiContainer container)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_WIP_MAIN_MOVE_OUT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WIP_MAIN_TRACK_OUT_0, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_WIP_MAIN_TRACK_OUT_0,
        description = "This DEO trigger should be used to initiate a track out 0 quantity operation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = BINDING_CONTAINER_LIST, type = List.class),
            @DeoParameter(id = DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, type = Boolean.class)
        ])
    public void handleWIPMainCancelOperation(TiProcessJob processJob, List containerList, boolean wipOpByMainContainer)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PROCESS_JOB): processJob, (BINDING_CONTAINER_LIST): containerList, (DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER): wipOpByMainContainer]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_WIP_MAIN_TRACK_OUT_0, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WIP_MAIN_MOVE_NON_STANDARD, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_WIP_MAIN_MOVE_NON_STANDARD,
        description = "This DEO trigger should be used to initiate a non-standard move operation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)
        ])
    public void handleWIPMainMoveNonStandard(TiContainer container)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_WIP_MAIN_MOVE_NON_STANDARD, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SUBMIT_WIP_DATA, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_SUBMIT_WIP_DATA,
        description = "This DEO trigger should be used to submit WIP data to Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = BINDING_DATA_COLLECTION_PLAN, type = DataCollectionPlan.class)
        ])
    public void handleSubmitWipData(TiContainer container, DataCollectionPlan dataCollectionPlan)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container, (BINDING_DATA_COLLECTION_PLAN): dataCollectionPlan]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_SUBMIT_WIP_DATA, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LOT_CARRIER_SETUP, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_LOT_CARRIER_SETUP,
        description = "This DEO trigger should be used to set up the lot carrier in Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = BINDING_MAGANIZE_LIST, type = ArrayList.class),
            @DeoParameter(id = BINDING_POPUP_ON_UI, type = Boolean)
        ])
    public void handleLotCarrierSetup(TiContainer container, List<Carrier> maganizeList, Boolean popupOnUI)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container, (BINDING_MAGANIZE_LIST): maganizeList, (BINDING_POPUP_ON_UI): popupOnUI]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_LOT_CARRIER_SETUP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_CARRIER_SLOT_MAP, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_CARRIER_SLOT_MAP,
        description = "This DEO trigger should be used to query the carrier slot map from Opcenter",
        input = [
            @DeoParameter(id = BINDING_CARRIER_ID, type = String.class)
        ])
    public void handleQueryCarrierSlotMap(String carrierId)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CARRIER_ID): carrierId]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_CARRIER_SLOT_MAP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_ITEM_REJECTS_LOSS_REASON, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_ITEM_REJECTS_LOSS_REASON,
        description = "This DEO trigger should be used to query item rejects loss reason from Opcenter",
        input = [
            @DeoParameter(id = BINDING_LOT_ID, type = String.class)
        ], result = @DeoParameter(id = BINDING_LOSS_REASON_LIST, type = List.class))
    public List<String> handleQueryItemRejectsLossReason(String lotId)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_LOT_ID): lotId]
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_ITEM_REJECTS_LOSS_REASON, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_ITEM_REJECTS_CATEGORY, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_ITEM_REJECTS_CATEGORY,
        description = "This DEO trigger should be used to query item rejects category from Opcenter",
        result = @DeoParameter(id = BINDING_REJECT_CATEGORY_LIST, type = List.class))
    public List<String> handleQueryItemRejectsCategory()
    {
        def bindingMap = (HashMap<String, ?>) []
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_ITEM_REJECTS_CATEGORY, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_ITEM_REJECTS_TYPE, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_ITEM_REJECTS_TYPE,
        description = "This DEO trigger should be used to query item rejects type from Opcenter",
        result = @DeoParameter(id = BINDING_REJECT_TYPE_LIST, type = List.class))
    public List<String> handleQueryItemRejectsType()
    {
        def bindingMap = (HashMap<String, ?>) []
        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_ITEM_REJECTS_TYPE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SUBMIT_LOT_REJECTS, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_SUBMIT_LOT_REJECTS,
        description = "This DEO trigger should be used to submit lot rejects to Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
        ])
    public void handleSubmitLotRejects(TiContainer container)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_SUBMIT_LOT_REJECTS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SUBMIT_ADHOC_WIP_DATA, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_SUBMIT_ADHOC_WIP_DATA,
        description = "This DEO trigger should be used to submit ad-hoc WIP data to Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleSubmitAdhocWipData(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_SUBMIT_ADHOC_WIP_DATA, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SET_LOT_COMMENT, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_SET_LOT_COMMENT,
        description = "This DEO trigger should be used to set a comment on a lot in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleSetLotComment(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_SET_LOT_COMMENT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WIP_MAIN_VALIDATION, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_WIP_MAIN_VALIDATION,
        description = "This DEO trigger should be used to validate WIP main data in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PROCESS_JOB, type = TiProcessJob.class),
            @DeoParameter(id = BINDING_CONTAINER_LIST, type = List.class),
            @DeoParameter(id = DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER, type = Boolean.class),
            @DeoParameter(id = BINDING_EQUIPMENT_LIST, type = List.class),
            @DeoParameter(id = DEO_PARAMETER_VALIDATE_ONLY, type = Boolean.class)
        ])
    public void handleWIPMainValidation(TiProcessJob processJob, List<TiContainer> container, boolean wipOpByMainContainer, List<String> childEquipmentList, boolean validateOnly)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PROCESS_JOB): processJob, (BINDING_CONTAINER_LIST): container, (DEO_PARAMETER_WIP_OP_BY_MAIN_CONTAINER): wipOpByMainContainer, (BINDING_EQUIPMENT_LIST): childEquipmentList, (DEO_PARAMETER_VALIDATE_ONLY): validateOnly]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_WIP_MAIN_VALIDATION, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_CARRIER, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_GET_LOT_CARRIER,
        description = "This DEO trigger should be used to get the carrier information of a lot from Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
        ], result = @DeoParameter(id = BINDING_CARRIER_ID, type = Iterator.class))
    public Iterator<CurrentLotCarriersItem> handleGetLotCarrier(TiContainer container)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        return (Iterator<CurrentLotCarriersItem>) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_GET_CARRIER, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LOT_ON_HOLD, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_LOT_ON_HOLD,
        description = "This DEO trigger should be used to put a lot on hold in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleLotOnHold(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_LOT_ON_HOLD, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SET_EQUIPMENT_STATE, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_SET_EQUIPMENT_STATE,
        description = "This DEO trigger should be used to set the equipment state in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleSetEquipmentState(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_SET_EQUIPMENT_STATE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_EQUIPMENT_STATE, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_GET_EQUIPMENT_STATE,
        description = "This DEO trigger should be used to get the equipment state in Opcenter",
        input = [])
    public void handleGetEquipmentState()
    {
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_GET_EQUIPMENT_STATE, new HashMap<String, Object>())
    }

    @DeoTrigger(id = TRIGGER_START_WAFER_EXCHANGER, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_START_WAFER_EXCHANGER,
        description = "This DEO trigger should be used to initiate a start wafer exchanger operation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleStartWaferExchanger(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_START_WAFER_EXCHANGER, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_COMPLETE_WAFER_EXCHANGER, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_COMPLETE_WAFER_EXCHANGER,
        description = "This DEO trigger should be used to initiate a complete wafer exchanger operation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public Map handleCompleteWaferExchanger(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_COMPLETE_WAFER_EXCHANGER, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WAFER_EXCHANGER_CONTAINER_QUERY, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_WAFER_EXCHANGER_CONTAINER_QUERY,
        description = "This DEO trigger should be used to initiate a wafer exchanger container query in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleWaferExchangerContainerQuery(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_WAFER_EXCHANGER_CONTAINER_QUERY, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WAFER_EXCHANGER_SELECTION_TYPE_QUERY, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_WAFER_EXCHANGER_SELECTION_TYPE_QUERY,
        description = "This DEO trigger should be used to initiate a wafer exchanger selection type query in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleWaferExchangerSelectionTypeQuery(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_WAFER_EXCHANGER_SELECTION_TYPE_QUERY, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WAFER_EXCHANGER_SPLIT_DETAIL_QUERY, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_WAFER_EXCHANGER_SPLIT_DETAIL_QUERY,
        description = "This DEO trigger should be used to initiate a wafer exchanger split detail query in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleWaferExchangerSplitDetailQuery(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_WAFER_EXCHANGER_SPLIT_DETAIL_QUERY, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_WAFER_EXCHANGER_ITEM_DETAIL_QUERY, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_WAFER_EXCHANGER_ITEM_DETAIL_QUERY,
        description = "This DEO trigger should be used to initiate a wafer exchanger item detail query in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleWaferExchangerItemDetailQuery(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_WAFER_EXCHANGER_ITEM_DETAIL_QUERY, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_START_SCHEDULE_PLAN, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_START_SCHEDULE_PLAN,
        description = "This DEO trigger should be used to initiate a start schedule plan operation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleStartSchedulePlan(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_START_SCHEDULE_PLAN, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LOT_MODIFY_ATTRIBUTES, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_LOT_MODIFY_ATTRIBUTES,
        description = "This DEO trigger should be used to perform lot modify attributes operation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleLotModifyAttributes(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_LOT_MODIFY_ATTRIBUTES, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_USER_QUERY, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_USER_QUERY,
        description = "This DEO trigger should be used to initiate a user query in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleUserQuery(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_USER_QUERY, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_LOT_COUNT_VARIANCE, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_LOT_COUNT_VARIANCE,
        description = "This DEO trigger should be used to initiate a lot count variance query in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleQueryLotCountVariance(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_LOT_COUNT_VARIANCE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LOT_COUNT_VARIANCE, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_LOT_COUNT_VARIANCE,
        description = "This DEO trigger should be used to initiate a lot count variance operation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleLotCountVariance(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_LOT_COUNT_VARIANCE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LOT_MODIFY_WAFERS, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_LOT_MODIFY_WAFERS,
        description = "This DEO trigger should be used to initiate a lot modify wafers operation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleLotModifyWafers(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_LOT_MODIFY_WAFERS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_LOT_WIP_FLAG_DATA, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_GET_LOT_WIP_FLAG_DATA,
        description = "This DEO trigger should be used to retrive a lot WIP flag in Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)
        ])
    public void handleGetWIPFlag(TiContainer container)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_CONTAINER, container)

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_GET_LOT_WIP_FLAG_DATA, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_SUBMIT_CONSUME_MATERIAL_BY_ITEM, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_SUBMIT_CONSUME_MATERIAL_BY_ITEM,
        description = "This DEO trigger should be used to submit consume material by item to Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = BINDING_ITEM, type = Item.class),
            @DeoParameter(id = BINDING_MATERIAL, type = TiMaterial.class)
        ])
    public void handleSubmitConsumeMaterialByItem(TiContainer container, Item item, TiMaterial tiMaterial)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_CONTAINER, container)
        bindingMap.put(BINDING_ITEM, item)
        bindingMap.put(BINDING_MATERIAL, tiMaterial)

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_SUBMIT_CONSUME_MATERIAL_BY_ITEM, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_ONLINE_QUERY, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_ONLINE_QUERY,
        description = "This DEO trigger should be used to perform online query in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleOnlineQuery(Map<String, Object> parameters)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_PARAMETERS, parameters)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_ONLINE_QUERY, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_LOT_MODIFY_WAFERS, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_LOT_MODIFY_WAFERS,
        description = "This DEO trigger should be used to initiate a lot modify wafers query in Opcenter",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleQueryLotModifyItems(Map<String, Object> parameters)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_PARAMETERS): parameters]

        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_LOT_MODIFY_WAFERS, bindingMap) as Map
    }

    @DeoTrigger(id = TRIGGER_VALIDATE_CARRIER, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_VALIDATE_CARRIER,
        description = "This DEO trigger should be used to perform carrier validation in Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = BINDING_MAGANIZE_LIST, type = ArrayList.class),
            @DeoParameter(id = BINDING_WAFERRING_LIST, type = ArrayList.class),
            @DeoParameter(id = BINDING_WIP_MAIN_TXN, type = Integer),
            @DeoParameter(id = BINDING_POPUP_ON_UI, type = Boolean)
        ])
    public void handleValidateCarrier(TiContainer container, List<Carrier> magazineList, List<Carrier> waferRingList, Integer wipMainTxn, Boolean popupOnUI)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_CONTAINER, container)
        bindingMap.put(BINDING_MAGANIZE_LIST, magazineList)
        bindingMap.put(BINDING_WAFERRING_LIST, waferRingList)
        bindingMap.put(BINDING_WIP_MAIN_TXN, wipMainTxn)
        bindingMap.put(BINDING_POPUP_ON_UI, popupOnUI)

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_VALIDATE_CARRIER, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_ASSIGN_CARRIER_SLOT_MAP, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_ASSIGN_CARRIER_SLOT_MAP,
        description = "This DEO trigger should be used to perform wafer carrier slot map assignment in Opcenter",
        input = [
            @DeoParameter(id = BINDING_CARRIER_ID, type = Carrier.class),
            @DeoParameter(id = BINDING_LOT_LIST, type = ArrayList.class),
            @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
        ])
    public void handleAssignCarrierSlotMap(Carrier carrier, List<TiContainer> containerList, Map<String, Object> parameters)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_CARRIER_ID, carrier)
        bindingMap.put(BINDING_LOT_LIST, containerList)
        bindingMap.put(BINDING_PARAMETERS, parameters)

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_ASSIGN_CARRIER_SLOT_MAP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_WAFER_CARRIER_SLOT_MAP, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_WAFER_CARRIER_SLOT_MAP,
        description = "This DEO trigger should be used to query wafer carrier slot map information in Opcenter",
        input = [
            @DeoParameter(id = BINDING_CARRIER_ID, type = String.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleQueryWaferCarrierSlotMap(String carrierId)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_CARRIER_ID, carrierId)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_WAFER_CARRIER_SLOT_MAP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_LOT_TOTAL_DIES, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_LOT_TOTAL_DIES,
        description = "This DEO trigger should be used to initiate the total dies query in Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleQueryLotTotalDies(TiContainer container)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_CONTAINER, container)

        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_LOT_TOTAL_DIES, bindingMap) as Map
    }

    @DeoTrigger(id = TRIGGER_QUERY_DOCUMENT_SET, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_DOCUMENT_SET,
        description = "This DEO trigger should be used to initiate the document set query in Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleQueryDocumentSet(TiContainer container)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_CONTAINER, container)

        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_DOCUMENT_SET, bindingMap) as Map
    }

    @DeoTrigger(id = TRIGGER_GET_LOT_DOCUMENT_SET, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_GET_LOT_DOCUMENT_SET,
        description = "This DEO trigger should be used to retrieve lot document sets from Opcenter",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)
        ])
    public void handleGetLotDocumentSets(TiContainer container)
    {
        def bindingMap = (HashMap<String, ?>) [(BINDING_CONTAINER): container]
        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_GET_LOT_DOCUMENT_SET, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_EQUIPMENT_RECIPE, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_EQUIPMENT_RECIPE,
        description = "This DEO trigger should be used to retrieve the recipe from Opcenter given a lot and equipment",
        input = [
            @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
            @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleQueryEquipmentRecipe(TiContainer container, Equipment equipment)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_CONTAINER, container)
        bindingMap.put(BINDING_EQUIPMENT, equipment)

        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_EQUIPMENT_RECIPE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_INCREASE_EQUIPMENT_THRUPUT, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_INCREASE_EQUIPMENT_THRUPUT,
        description = "This DEO trigger should be used to increase the thruput of an equipment in Opcenter. Designed for incrementing thruput for chamber equipment.",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = String.class),
            @DeoParameter(id = BINDING_QTY, type = Integer.class),
            @DeoParameter(id = BINDING_QTY2, type = Integer.class)
        ])
    public void handleIncreaseEquipmentThruput(String equipmentId, Integer qty, Integer qty2)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_EQUIPMENT, equipmentId)
        bindingMap.put(BINDING_QTY, qty)
        bindingMap.put(BINDING_QTY2, qty2)

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_INCREASE_EQUIPMENT_THRUPUT, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_ADJUST_EQUIPMENT_USAGE, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_ADJUST_EQUIPMENT_USAGE,
            description = "This DEO trigger should be used to adjust / increment the usage of an equipment in Opcenter.",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = String.class),
                    @DeoParameter(id = BINDING_MAINTENANCE_REQ, type = String.class),
                    @DeoParameter(id = BINDING_INCREMENT_USAGE, type = Boolean.class),
                    @DeoParameter(id = BINDING_USAGE_COUNT_ADJUST, type = Double.class)
            ])
    public void handleAdjustEquipmentUsage(String equipmentId, String maintenanceReq, Boolean incrementUsage, Double usageCountAdjust)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_EQUIPMENT, equipmentId)
        bindingMap.put(BINDING_MAINTENANCE_REQ, maintenanceReq)
        bindingMap.put(BINDING_INCREMENT_USAGE, incrementUsage)
        bindingMap.put(BINDING_USAGE_COUNT_ADJUST, usageCountAdjust)

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_ADJUST_EQUIPMENT_USAGE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_MAINTENANCE_STATUSES, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_GET_MAINTENANCE_STATUSES,
        description = "This DEO trigger should be used to get the list of maintenance activated for an equipment.",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = String.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = List.class))
    public List<Map<String, Object>> handleGetMaintenanceStatuses(String equipmentId)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_EQUIPMENT, equipmentId)

        return (List<Map<String, Object>>) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_GET_MAINTENANCE_STATUSES, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_IS_EQUIPMENT_PAST_DUE_MAINTENANCE, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_IS_EQUIPMENT_PAST_DUE_MAINTENANCE,
        description = "This DEO trigger should be used check if there is any past due maintenance for an equipment.",
        input = [
            @DeoParameter(id = BINDING_EQUIPMENT, type = String.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = Boolean.class))
    public Boolean handleIsEquipmentPastDueMaintenance(String equipmentId)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_EQUIPMENT, equipmentId)

        return (Boolean) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_IS_EQUIPMENT_PAST_DUE_MAINTENANCE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LOT_SPLIT_BY_WAFERS, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_LOT_SPLIT_BY_WAFERS,
        description = "This DEO trigger handles lot split operation based on wafer list provided in the input.",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = LinkedHashMap.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = LinkedHashMap.class))
    public LinkedHashMap handleLotSplitByWafers(LinkedHashMap parameters)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_PARAMETERS, parameters)

        return (LinkedHashMap) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_LOT_SPLIT_BY_WAFERS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LOT_COMBINE_BY_WAFERS, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_LOT_COMBINE_BY_WAFERS,
        description = "This DEO trigger handles lot combine operation based on wafer list provided in the input.",
        input = [
            @DeoParameter(id = BINDING_PARAMETERS, type = LinkedHashMap.class)
        ], result = @DeoParameter(id = BINDING_RESULT, type = LinkedHashMap.class))
    public LinkedHashMap handleLotCombineByWafers(LinkedHashMap parameters)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_PARAMETERS, parameters)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_LOT_COMBINE_BY_WAFERS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_EMPLOYEE, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_EMPLOYEE,
            description = "This DEO trigger should be used to query employee setup from Opcenter",
            input = [
                    @DeoParameter(id = BINDING_EQUIPMENT, type = Equipment.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleQueryEmployee(Equipment equipment)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_EQUIPMENT, equipment)

        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_EMPLOYEE, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_NEW_CARRIER, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_NEW_CARRIER,
            description = "This DEO trigger new carrier based on carrier list provided in the input.",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = LinkedHashMap.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = LinkedHashMap.class))
    public LinkedHashMap handleNewCarrier(LinkedHashMap parameters)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_PARAMETERS, parameters)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_NEW_CARRIER, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LOT_WAFER_RING_SETUP, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_LOT_WAFER_RING_SETUP,
            description = "This DEO trigger lot wafer to ring setup based on the list provided in the input.",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = LinkedHashMap.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = LinkedHashMap.class))
    public LinkedHashMap handleLotWaferRingSetup(LinkedHashMap parameters)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_PARAMETERS, parameters)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_LOT_WAFER_RING_SETUP, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_GET_LOT_FACTORY_PROCESS_DATA, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_GET_LOT_FACTORY_PROCESS_DATA,
            description = "This DEO trigger should be used to retrieve a lot factory process value in Opcenter.",
            input = [
                    @DeoParameter(id = BINDING_LOT_ID, type = String.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = LinkedHashMap.class))
    public LinkedHashMap handleGetLotFactoryProcess(String lotId)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_LOT_ID, lotId)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_GET_LOT_FACTORY_PROCESS_DATA, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LOT_REWORK, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_LOT_REWORK,
            description = "This DEO trigger should be used to perform lot rework in Opcenter",
            input = [
                    @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
                    @DeoParameter(id = BINDING_CANCEL_WIP_TRACKING, type = Boolean.class),
                    @DeoParameter(id = BINDING_REWORK_REASON, type = String.class),
                    @DeoParameter(id = BINDING_TO_STEP_TYPE, type = String.class),
                    @DeoParameter(id = BINDING_TO_WORKFLOW_STEP, type = String.class),
                    @DeoParameter(id = BINDING_SPLIT_BINS, type = Boolean.class),
                    @DeoParameter(id = BINDING_TRIGGER_MOVE_IN, type = Boolean.class),
                    @DeoParameter(id = BINDING_YIELD_OFF_REJECTS, type = Boolean.class)
            ])
    public void handleLotRework(TiContainer container, Boolean cancelWIPTracking, String reworkReason, String toStepType, String toWorkflowStep, Boolean splitBins, Boolean triggerMoveIn, Boolean yieldOffRejects)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_CONTAINER, container)
        bindingMap.put(BINDING_CANCEL_WIP_TRACKING, cancelWIPTracking)
        bindingMap.put(BINDING_REWORK_REASON, reworkReason)
        bindingMap.put(BINDING_TO_STEP_TYPE, toStepType)
        bindingMap.put(BINDING_TO_WORKFLOW_STEP, toWorkflowStep)
        bindingMap.put(BINDING_SPLIT_BINS, splitBins)
        bindingMap.put(BINDING_TRIGGER_MOVE_IN, triggerMoveIn)
        bindingMap.put(BINDING_YIELD_OFF_REJECTS, yieldOffRejects)

        getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_LOT_REWORK, bindingMap)
    }

    public void handleLotRework(TiContainer container, Boolean cancelWIPTracking, String reworkReason, String toStepType, String toWorkflowStep)
    {
        handleLotRework(container, cancelWIPTracking, reworkReason, toStepType, toWorkflowStep, false, false, false)
    }

    @DeoTrigger(id = TRIGGER_3WAY_BUYOFF_LABEL, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_3WAY_BUYOFF_LABEL,
            description = "This DEO trigger 3 way buyoff label txn based on the list provided in the input.",
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = LinkedHashMap.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = LinkedHashMap.class))
    public LinkedHashMap handle3WayBuyoffLabel(LinkedHashMap parameters)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_PARAMETERS, parameters)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_3WAY_BUYOFF_LABEL, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_QUERY_LOT_BINS_IN_PROCESS, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_QUERY_LOT_BINS_IN_PROCESS,
            description = "This DEO trigger should be used to retrieve the bin in process given a lot and equipment",
            input = [
                    @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleQueryLotBinInProcess(TiContainer container)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_CONTAINER, container)

        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_QUERY_LOT_BINS_IN_PROCESS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_LOT_BINS_IN_PROCESS, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_LOT_BINS_IN_PROCESS,
            description = "This DEO trigger should be used to update the bin in process given a lot and equipment",
            input = [
                    @DeoParameter(id = BINDING_CONTAINER, type = TiContainer.class),
                    @DeoParameter(id = BINDING_PARAMETERS, type = Map.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = Map.class))
    public Map handleLotBinInProcess(TiContainer container)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_CONTAINER, container)
        return (Map) getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_LOT_BINS_IN_PROCESS, bindingMap)
    }

    @DeoTrigger(id = TRIGGER_DISASSOCIATE_MULTI_LOT_CARRIER_SETUP, category = CATEGORY_OPCENTER, sortSequence = SORT_SEQUENCE_DISASSOCIATE_MULTI_LOT_CARRIER_SETUP,
            input = [
                    @DeoParameter(id = BINDING_PARAMETERS, type = LinkedHashMap.class)
            ], result = @DeoParameter(id = BINDING_RESULT, type = LinkedHashMap.class))
    public LinkedHashMap handleDisassociateMultiLotCarrierSetup(LinkedHashMap parameters)
    {
        Map<String, Object> bindingMap = new HashMap<>()
        bindingMap.put(BINDING_PARAMETERS, parameters)

        return getDeoEventDispatcher().notifyEvent(PROVIDER, CATEGORY_OPCENTER, TRIGGER_DISASSOCIATE_MULTI_LOT_CARRIER_SETUP, bindingMap)
    }
}