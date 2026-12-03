/*
 * Copyright (c) 2026, by znt Zentren fuer Neue Technologien GmbH.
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

package de.znt.services.cms;

public class CmsConstant
{
    // Request parameter keys (CarrierCheckIn)
    public static final String EMP_ID      = "empId";
    public static final String LOCATION    = "location";
    public static final String CARRIER_ID  = "carrierId";

    // Request parameter keys (AssignOutgoingCarrier)
    public static final String API_COMMAND             = "apiCommand";
    public static final String TOOL_ID                 = "toolId";
    public static final String LOGPOINT                = "logpoint";
    public static final String EMPLOYEE_ID             = "employeeId";
    public static final String FACILITY                = "facility";
    public static final String RETAIN_PREV_CARRIER_LOC = "retainPrevCarrierLoc";
    public static final String LOT_ID                  = "lotId";
    public static final String CARRIER_LIST            = "carrierList";
    public static final String SUPER_CARRIER_ID        = "superCarrierId";

    // Response parameter keys (AssignOutgoingCarrier)
    public static final String MSG_REPLY        = "msgReply";
    public static final String STATUS_MSG_REPLY = "statusMsgReply";
    public static final String REPLY            = "reply";
    public static final String COMMENT          = "comment";
    public static final String COMMAND          = "command";

    // Result map keys
    public static final String IS_SUCCESSFUL  = "isSuccessful";
    public static final String ERROR_MESSAGE  = "errorMessage";
}
