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

package de.znt.services.emap.operation.schema;

import java.util.List;

public class LotInfo
{
    private String lot;
    private List<StripInfo> strips;
    private Integer stripCount;

    public String getLot()
    {
        return lot;
    }

    public void setLot(String lot)
    {
        this.lot = lot;
    }

    public List<StripInfo> getStrips()
    {
        return strips;
    }

    public void setStrips(List<StripInfo> strips)
    {
        this.strips = strips;
    }

    public Integer getStripCount()
    {
        return stripCount;
    }

    public void setStripCount(Integer stripCount)
    {
        this.stripCount = stripCount;
    }
}
