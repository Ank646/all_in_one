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

import de.znt.pac.deo.annotations.DeoCategory
import de.znt.pac.deo.annotations.DeoProvider
import groovy.transform.CompileStatic

@CompileStatic
@DeoProvider(id = TiOutbound.PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
    categories = [
        @DeoCategory(id = TiOutbound.CATEGORY_EQUIPMENT, sortSequence = 4241),
        @DeoCategory(id = TiOutbound.CATEGORY_OPCENTER, sortSequence = 4242),
        @DeoCategory(id = TiOutbound.CATEGORY_RMS, sortSequence = 4243),
        @DeoCategory(id = TiOutbound.CATEGORY_TIMS, sortSequence = 4244),
        @DeoCategory(id = TiOutbound.CATEGORY_OEU, sortSequence = 4245),
        @DeoCategory(id = TiOutbound.CATEGORY_WISH, sortSequence = 4246),
        @DeoCategory(id = TiOutbound.CATEGORY_EMAP, sortSequence = 4247),
        @DeoCategory(id = TiOutbound.CATEGORY_AMHS, sortSequence = 4248),
        @DeoCategory(id = TiOutbound.CATEGORY_FILE, sortSequence = 4249),
        @DeoCategory(id = TiOutbound.CATEGORY_SSH, sortSequence = 4250),
        @DeoCategory(id = TiOutbound.CATEGORY_SMTP, sortSequence = 42410),
        @DeoCategory(id = TiOutbound.CATEGORY_TESTWARE, sortSequence = 42411),
        @DeoCategory(id = TiOutbound.CATEGORY_NONTESTWARE, sortSequence = 42412),
        @DeoCategory(id = TiOutbound.CATEGORY_MFA, sortSequence = 42413),
        @DeoCategory(id = TiOutbound.CATEGORY_SFC_BRIDGE, sortSequence = 42414),
        @DeoCategory(id = TiOutbound.CATEGORY_MVDB, sortSequence = 42415),
        @DeoCategory(id = TiOutbound.CATEGORY_ATWISH, sortSequence = 42416),
        @DeoCategory(id = TiOutbound.CATEGORY_MCMC, sortSequence = 42417),
        @DeoCategory(id = TiOutbound.CATEGORY_CMS, sortSequence = 42418)
    ])
public class TiOutbound
    extends TiScenario
{

    public static final String PROVIDER             = "TI-Outbound"
    public static final String CATEGORY_EQUIPMENT   = "Equipment"
    public static final String CATEGORY_OPCENTER    = "Opcenter"
    public static final String CATEGORY_RMS         = "RMS"
    public static final String CATEGORY_TIMS        = "TIMS"
    public static final String CATEGORY_OEU         = "OEU"
    public static final String CATEGORY_WISH        = "WISH"
    public static final String CATEGORY_EMAP        = "eMap"
    public static final String CATEGORY_AMHS        = "AMHS"
    public static final String CATEGORY_FILE        = "FILE"
    public static final String CATEGORY_SSH              = "SSH"
    public static final String CATEGORY_SMTP              = "SMTP"
    public static final String CATEGORY_TESTWARE         = "TestWare"
    public static final String CATEGORY_NONTESTWARE      = "NonTestWare"
    public static final String CATEGORY_MFA              = "MFA"
    public static final String CATEGORY_SFC_BRIDGE       = "SfcBridge"
    public static final String CATEGORY_MVDB             = "MVDB"
    public static final String CATEGORY_ATWISH           = "ATWISH"
    public static final String CATEGORY_MCMC             = "MCMC"
    public static final String CATEGORY_SMS              = "SMS"
    public static final String CATEGORY_CMS              = "CMS"
    public static final String CATEGORY_SAPLabel         = "SAPLabel"

    public static final String BINDING_TOOL_LIST            = "ToolList"
    public static final String BINDING_MATERIAL             = "Material"
    public static final String BINDING_MATERIAL_LIST        = "MaterialList"
    public static final String BINDING_MATERIAL_LOT_ID      = "MaterialLotId"
    public static final String BINDING_CARRIER_ID           = "CarrierId"
    public static final String BINDING_LOT_ID               = "LotId"
    public static final String BINDING_LOT_LIST             = "LotList"
    public static final String BINDING_DATA_COLLECTION_PLAN = "DataCollectionPlan"
    public static final String BINDING_MAGANIZE_LIST        = "MaganizeList"
    public static final String BINDING_WAFERRING_LIST       = "WaferRingList"
    public static final String BINDING_LOSS_REASON_LIST     = "LossReasonList"
    public static final String BINDING_REJECT_CATEGORY_LIST = "RejectCategoryList"
    public static final String BINDING_REJECT_TYPE_LIST     = "RejectTypeList"
    public static final String BINDING_PARAMETERS           = "Parameters"
    public static final String BINDING_RESULT               = "Result"
    public static final String BINDING_SECS_SERVICE_NAME    = "SecsServiceName"
    public static final String BINDING_WIP_MAIN_TXN         = "WIPMainTxn"
    public static final String BINDING_POPUP_ON_UI          = "PopupOnUI"
    public static final String BINDING_EQUIPMENT_RECIPE     = "EquipmentRecipe"
    public static final String BINDING_EQUIPMENT_RECIPE_REV = "EquipmentRecipeRev"
    public static final String BINDING_QTY                  = "Qty"
    public static final String BINDING_QTY2                 = "Qty2"
    public static final String BINDING_MAINTENANCE_REQ      = "MaintenanceReq"
    public static final String BINDING_INCREMENT_USAGE      = "IncrementUsage"
    public static final String BINDING_USAGE_COUNT_ADJUST   = "UsageCountAdjust"
    public static final String BINDING_CANCEL_WIP_TRACKING  = "CancelWIPTracking"
    public static final String BINDING_REWORK_REASON        = "ReworkReason"
    public static final String BINDING_TO_STEP_TYPE         = "ToStepType"
    public static final String BINDING_TO_WORKFLOW_STEP     = "ToWorkflowStep"
    public static final String BINDING_SPLIT_BINS           = "SplitBins"
    public static final String BINDING_TRIGGER_MOVE_IN      = "TriggerMoveIn"
    public static final String BINDING_YIELD_OFF_REJECTS    = "YieldOffRejects"
}