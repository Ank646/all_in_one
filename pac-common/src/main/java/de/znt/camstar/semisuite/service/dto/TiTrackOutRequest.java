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

import de.znt.camstar.dto.base.CsParameter;
import de.znt.pac.TiConfig;

public class TiTrackOutRequest
    extends TrackOutRequest
{
    public TiTrackOutRequest()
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

    public TiTrackOutRequest(String equipment, String processType, String container)
    {
        this(equipment, processType, new String[] {container});
        if (TiConfig.getCrossShopFloor())
        {
            this.setServiceType("WIPMain");
        }
        else
        {
            this.setServiceType(TiConfig.getShopFloor() + "WIPMain");
        }
    }

    public TiTrackOutRequest(String equipment, String processType, String[] containers)
    {
        super(equipment, processType, containers);
        if (TiConfig.getCrossShopFloor())
        {
            this.setServiceType("WIPMain");
        }
        else
        {
            this.setServiceType(TiConfig.getShopFloor() + "WIPMain");
        }
    }

    public void setNumberOfStrips(String numberOfStrips)
    {
        CsParameter numberOfStrips1 = getInputData().initChildParameter("NumberOfStrips");
        numberOfStrips1.setValue(numberOfStrips);
    }

    public void setReelCount(String reelCount)
    {
        CsParameter csReelCount = getInputData().initChildParameter("TI_ReelCount");
        csReelCount.setValue(reelCount);
    }
}
