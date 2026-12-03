
package de.znt.camstar.custom.service;

/*
 * Copyright (c) 2020, by znt Zentren fuer Neue Technologien GmbH. 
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

import de.znt.camstar.custom.service.dto.TIEquipmentUsageAdjustRequestDto;

public class TIEquipmentUsageAdjustRequest
extends TIEquipmentUsageAdjustRequestDto<TIEquipmentUsageAdjustResponse>
{
    public TIEquipmentUsageAdjustRequest(String equipmentId, String maintenanceReq, Boolean incrementUsage, Double usageCountAdjust)
    {
        if (incrementUsage)
        {
            getInputData().setChangeType("INCREASE");
        }
        else
        {
            getInputData().setChangeType("ADJUST");
        }
        getInputData().getEquipment().setName(equipmentId);
        getInputData().getMaintenanceReq().setName(maintenanceReq);
        getInputData().getMaintenanceReq().setUseROR("true");
        getInputData().setUsageCountAdjust(usageCountAdjust.toString());
    }
}
