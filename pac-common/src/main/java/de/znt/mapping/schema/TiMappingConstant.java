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

package de.znt.mapping.schema;

public interface TiMappingConstant
{
    //Schema Name
    public static final String SCHEMA_NAME_TRACE_REPORT           = "TraceReport";
    public static final String SCHEMA_NAME_ADHOC_WIP_DATA         = "AdhocWipData";
    public static final String SCHEMA_NAME_EVENT_CONTEXT          = "EventContext";
    public static final String SCHEMA_NAME_EVENT_LOGGING          = "EventLogging";
    public static final String SCHEMA_NAME_ALARM_LOGGING          = "AlarmLogging";
    public static final String SCHEMA_NAME_WIP_DATA               = "WipData";
    public static final String SCHEMA_NAME_EMAIL_NOTIFICATION     = "EmailNotification";
    public static final String SCHEMA_NAME_EQUIPMENT_CONSTANT     = "EquipmentConstant";
    public static final String SCHEMA_NAME_STATUS_VARIABLE        = "StatusVariable";
    public static final String SCHEMA_NAME_DATA_VARIABLE          = "DataVariable";
    public static final String SCHEMA_NAME_OEU                    = "OEU";
    public static final String SCHEMA_NAME_EAP                    = "EAP";
    public static final String SCHEMA_NAME_BPMS                   = "BPMS";
    public static final String SCHEMA_NAME_RESOLVE_KPARM          = "ResolveKparm";
    public static final String SCHEMA_NAME_SPEC_LOT               = "SpecLot";
    public static final String SCHEMA_NAME_SECS_EXCEPTION_HANDLER = "SecsExceptionHandler";
    public static final String SCHEMA_NAME_RMS                    = "RMS";

    //Schema Component Name
    public static final String SCHEMA_COMPONENT_NAME_GENERAL_TRACE_DATA = "GeneralTraceData";
    public static final String SCHEMA_COMPONENT_NAME_LOT_TRACE_DATA     = "LotTraceData";
    public static final String SCHEMA_COMPONENT_NAME_CHAMBER_TRACE_DATA = "ChamberTraceData";
    public static final String SCHEMA_COMPONENT_NAME_LOT_START          = "LotStart";
    public static final String SCHEMA_COMPONENT_NAME_EMAIL_HEADER       = "EmailHeader";
    public static final String SCHEMA_COMPONENT_NAME_EMAIL_BODY         = "EmailBody";
    public static final String SCHEMA_COMPONENT_NAME_EMAIL_SENDER       = "EmailSender";
    public static final String SCHEMA_COMPONENT_NAME_EMAIL_RECIPIENT    = "EmailRecipient";
    public static final String SCHEMA_COMPONENT_NAME_EVENT              = "Event";
    public static final String SCHEMA_COMPONENT_NAME_ALARM              = "Alarm";
    public static final String SCHEMA_COMPONENT_NAME_EQ_VARIABLE        = "EquipmentVariable";
    public static final String SCHEMA_COMPONENT_NAME_REMOTE_COMMAND     = "RemoteCommand";
    public static final String SCHEMA_COMPONENT_NAME_PHY                = "PHY";
    public static final String SCHEMA_COMPONENT_NAME_SPEC_LOT_KPARM     = "Kparm";
    public static final String SCHEMA_COMPONENT_NAME_SPEC_LOT_RECIPE    = "Recipe";

    //Schema Item Name - Equipment Event Content Identifier
    public static final String SCHEMA_ITEM_NAME_EVENT_ITEM_LOT_ID     = "LotId";
    public static final String SCHEMA_ITEM_NAME_EVENT_ITEM_CARRIER_ID = "CarrierId";
    public static final String SCHEMA_ITEM_NAME_EVENT_ITEM_WAFER_ID   = "WaferId";
    public static final String SCHEMA_ITEM_NAME_EVENT_ITEM_STRIP_ID   = "StripId";
    public static final String SCHEMA_ITEM_NAME_HEADER                = "Header";
    public static final String SCHEMA_ITEM_NAME_BODY                  = "Body";
    public static final String SCHEMA_ITEM_NAME_EMAIL                 = "Email";

}
