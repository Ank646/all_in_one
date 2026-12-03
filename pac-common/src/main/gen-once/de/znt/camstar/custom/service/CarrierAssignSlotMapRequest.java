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

package de.znt.camstar.custom.service;

import de.znt.camstar.custom.service.dto.CarrierAssignSlotMapRequestDto;

import java.util.List;

public class CarrierAssignSlotMapRequest
    extends CarrierAssignSlotMapRequestDto<CarrierAssignSlotMapResponse>
{
    public CarrierAssignSlotMapRequest(String carrierId, List<String> containerList, List<String> slotNumberList, List<String> slotContainerList, List<String> slotWaferNumberList, List<String> slotWaferScribeList)
    {
        getInputData().getCarrier().setName(carrierId);
        getInputData().getContainer().setName(containerList.get(0));

        for (int i = 0; i < containerList.size(); i++)
        {
            getInputData().getContainers().addContainersItem().setName(containerList.get(i));
        }

        for (int i = 0; i < slotNumberList.size(); i++)
        {
            InputData.Details.DetailsItem slot = getInputData().getDetails().addDetailsItem();
            slot.setSlotNumber(slotNumberList.get(i));
            slot.setStatus("UP");
            String slotContainer = slotContainerList.get(i);
            if (slotContainer != null && !slotContainer.isEmpty())
            {
                slot.initLot().setName(slotContainer);
                slot.setWaferNumber(slotWaferNumberList.get(i));
                slot.setWaferScribeNumber(slotWaferScribeList.get(i));
            }
        }
    }
}
