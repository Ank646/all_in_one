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

import de.znt.camstar.custom.service.dto.TiLotCarriersSetupRequestDto;

import java.util.List;

public class TiLotCarriersSetupRequest
        extends TiLotCarriersSetupRequestDto<TiLotCarriersSetupResponse>
{
    public TiLotCarriersSetupRequest()
    {

    }

    /**
     * Retrieve current loaded carriers in the lot
     * @param containerId
     */
    public TiLotCarriersSetupRequest(String containerId)
    {
        getInputData().removeChildNode("Carriers");
        getInputData().removeParameter("Container");
        removeExecute();

        getInputData().setSelectionId(containerId);
    }

    /**
     * Set list of carrier into the lot
     * @param containerId
     * @param carrierList list of carrier Id in string
     */
    public TiLotCarriersSetupRequest(String containerId, List<String> carrierList)
    {
        removePerform();
        getRequestData().removeParameter("CurrentLotCarriers");
        getInputData().setContainer(containerId);
        getInputData().setSelectionId(containerId);

        for(int i = 0; i < carrierList.size(); i++)
        {
            getInputData().getCarriers().addCarriersItem().setName(carrierList.get(i));
        }
    }
}
