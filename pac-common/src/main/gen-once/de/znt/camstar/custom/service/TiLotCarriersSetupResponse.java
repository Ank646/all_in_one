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

package de.znt.camstar.custom.service;

import de.znt.camstar.custom.service.dto.TiLotCarriersSetupResponseDto;
import de.znt.camstar.custom.service.dto.TiLotCarriersSetupResponseDto.ResponseData.CurrentLotCarriers.CurrentLotCarriersItem;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class TiLotCarriersSetupResponse
extends TiLotCarriersSetupResponseDto
{
    /**
     * Retrieve completion message
     * @return
     */
    public String getCompletionMsg()
    {
        return getResponseData().getCompletionMsg();
    }

    /**
     * Retrieve associated carrier list
     * @return
     */
    public List<String> getAssociatedCarrierList()
    {
        List<String> associatedCarrierList = new ArrayList<String>();

        if (getResponseData().getCurrentLotCarriers().getCurrentLotCarriersItems() != null)
        {
            Iterator<CurrentLotCarriersItem> currentLotCarrierItems = getResponseData().getCurrentLotCarriers().getCurrentLotCarriersItems();

            while (currentLotCarrierItems.hasNext())
            {
                ResponseData.CurrentLotCarriers.CurrentLotCarriersItem currentLotCarriers = currentLotCarrierItems.next();

                if(currentLotCarriers != null)
                {
                    associatedCarrierList.add(currentLotCarriers.getName());
                }
            }
        }

        return associatedCarrierList;
    }
}
