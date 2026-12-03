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

package de.znt.camstar.semisuite.service.dto;

import de.znt.pac.TiConfig;

public class TiMoveInRequest
    extends MoveInRequest
{
    public TiMoveInRequest()
    {
        if (TiConfig.getCrossShopFloor())
        {
            this.setServiceType("WIPMain");
        }
        else
        {
            this.setServiceType(TiConfig.getShopFloor() + "WIPMain");
        }
    }

    public TiMoveInRequest(String container, String processType)
    {
        this(new String[] {container}, processType);
        if (TiConfig.getCrossShopFloor())
        {
            this.setServiceType("WIPMain");
        }
        else
        {
            this.setServiceType(TiConfig.getShopFloor() + "WIPMain");
        }
    }

    public TiMoveInRequest(String[] containers, String processType)
    {
        super(containers, processType);
        if (TiConfig.getCrossShopFloor())
        {
            this.setServiceType("WIPMain");
        }
        else
        {
            this.setServiceType(TiConfig.getShopFloor() + "WIPMain");
        }
    }
}
