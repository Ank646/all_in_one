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

package de.znt.discretemfg.domainobject.material;

import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectType;

public class TiLotWaferRing
        extends DomainObjectImpl
{
    private static final long serialVersionUID = 1L;
    public static final DomainObjectType TYPE = new DomainObjectType("LotWaferRing");

    private static String ATTR_ITEM_ID = "ItemId";
    private static String ATTR_ITEM_NUMBER = "ItemNumber";
    private static String ATTR_WAFER_RING = "WaferRing";

    public TiLotWaferRing()
    {
    }

    public TiLotWaferRing(String id)
    {
        super(id, TYPE);
    }

    public String getItemId()
    {
        return getPropertyContainer().getString(ATTR_ITEM_ID, "");
    }

    public void setItemId(String itemId)
    {
        logInfo("setItemId: '" + itemId);
        getPropertyContainer().setString(ATTR_ITEM_ID, itemId);
    }

    public String getItemNumber()
    {
        return getPropertyContainer().getString(ATTR_ITEM_NUMBER, "");
    }

    public void setItemNumber(String itemNumber)
    {
        logInfo("setItemNumber: '" + itemNumber);
        getPropertyContainer().setString(ATTR_ITEM_NUMBER, itemNumber);
    }

    public String getWaferRing()
    {
        return getPropertyContainer().getString(ATTR_WAFER_RING, "");
    }

    public void setWaferRing(String waferRing)
    {
        logInfo("setWaferRing: '" + waferRing);
        getPropertyContainer().setString(ATTR_WAFER_RING, waferRing);
    }
}
