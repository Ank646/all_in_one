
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

import de.znt.camstar.custom.service.dto.ValidateCarrierRequestDto;

import java.util.List;

public class ValidateCarrierRequest
extends ValidateCarrierRequestDto<ValidateCarrierResponse>
{
    public ValidateCarrierRequest(String containerId, List<String> carrierList,  List<String> waferRingList, Integer wipMainTxn)
    {
        getInputData().getContainer().setName(containerId);
        getInputData().setWIPMainTxn(wipMainTxn.toString());

        for(int i = 0; i < carrierList.size(); i++)
        {
            getInputData().getCarriersToValidate().addCarriersToValidateItem().setName(carrierList.get(i));
        }
        for(int i = 0; i < waferRingList.size(); i++)
        {
            getInputData().getTIWaferRingsToValidate().addTIWaferRingsToValidateItem().setName(waferRingList.get(i));
        }
    }
}
