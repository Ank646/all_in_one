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

import de.znt.discretemfg.domainobject.job.ProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.discretemfg.scenario.Scenario
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.event.EquipmentEvent
import de.znt.ti.scenario.context.TiContextProvider
import de.znt.zsecs.SecsMessage

public class TiScenario
    extends Scenario
{
    public static final String PROVIDER = "Ti-Scenario"

    public static final String CATEGORY_PREPARE_AND_START_LOT = "PrepareAndStartLot"
    public static final String TRIGGER_PRE_PROCESS_VALIDATION = "PreProcessValidation"
    public static final String TRIGGER_SETUP_PROCESS_JOB      = "SetupProcessJob"
    public static final String TRIGGER_START_PROCESS_JOB      = "StartProcessJob"

    public static final String CATEGORY_COMPLETE_LOT     = "CompleteLot"
    public static final String TRIGGER_COMPLETE_LOT_TASK = "CompleteLotTask"

    public static final String CATEGORY_EQUIPMENT                     = "Equipment"
    public static final String TRIGGER_S7F5_DOWNLOAD_RECIPE_EVENT     = "S7F5_DownloadRecipeEvent"
    public static final String TRIGGER_S12F15_GET_WAFER_MAP_EVENT     = "S12F15_GetWaferMapEvent"
    public static final String TRIGGER_S13Fx_DATA_SET_TRANSFERS_EVENT = "S13Fx_DataSetTransfersEvent"
    public static final String TRIGGER_S14F1_GET_ATTRIBUTES_EVENT     = "S14F1_GetAttributesEvent"
    public static final String TRIGGER_EQUIPMENT_OFFLINE_EVENT        = "EquipmentOfflineEvent"

    public static final String ICON_SCENARIO               = "de/znt/ti/resources/images/16x16_deoTriggerIcon.png"
    public static final String BINDING_TI_CONTEXT_PROVIDER = "TiContextProvider"

    public static final String BINDING_CARRIER_OR_CONTAINER_ID = "CarrierOrContainerId"
    public static final String BINDING_SECS_MESSAGE            = "SecsMessage"
    public static final String BINDING_RESULT                  = "Result"
    public static final String BINDING_LOT_ID                  = "LotId"
    public static final String BINDING_TRACE_REPORT            = "EquipmentTraceReport"
    public static final String BINDING_CONTAINER_LIST          = "ContainerList";
    public static final String BINDING_EQUIPMENT_LIST          = "EquipmentList";

    public String getProvider()
    {
        return PROVIDER
    }

    public void handlePreProcessValidation(Equipment equipment, TiProcessJob processJob, TiContainer container)
        throws DeoExecutionException
    {
    }

    public void handleSetupProcessJob(Equipment equipment, TiProcessJob processJob, TiContainer container)
        throws DeoExecutionException
    {
    }

    public void handleStartProcessJob(Equipment equipment, TiProcessJob processJob, TiContainer tiContainer)
        throws DeoExecutionException
    {
    }

    public SecsMessage handleS7F5_DownloadRecipe(SecsMessage secsMessage)
    {
    }

    public void handleS13Fx_DataSetTransfers(Equipment equipment, EquipmentEvent equipmentEvent, ProcessJob processJob)
    {
    }

    public SecsMessage handleS14F1_GetAttributes(SecsMessage secsMessage)
    {
    }

    public SecsMessage handleS12F3_MapDataRequest(SecsMessage secsMessage)
    {
    }

    public SecsMessage handleS12F15_MapDataRequest(SecsMessage secsMessage)
    {
    }

    public void handleAlarmHandling(Equipment equipment, EquipmentEvent equipmentEvent, TiContextProvider tiContextProvider)
    {
    }

    public void handleEquipmentOffline(Equipment equipment, EquipmentEvent equipmentEvent, ProcessJob processJob)
        throws DeoExecutionException
    {
    }

    public void handleCompleteLotTask(Equipment equipment, String CarrierOrContainerId)
        throws DeoExecutionException
    {
    }

}