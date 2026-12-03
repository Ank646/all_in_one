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

package de.znt.pac.domainobject.material;

import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectType;

public class TiMaterial
    extends DomainObjectImpl
{
    public static final DomainObjectType TYPE = new DomainObjectType("TiMaterial");

    public TiMaterial()
    {
    }

    public TiMaterial(String materialPart, String materialPartRevision)
    {
        super(materialPart + "_" + System.currentTimeMillis(), TYPE);

        setMaterialPart(materialPart);
        setMaterialPartRevision(materialPartRevision);
    }

    public TiMaterial(String materialPart, String materialPartRevision, String consumeFactor, String alternateConsumeFactor)
    {
        super(materialPart + "_" + System.currentTimeMillis(), TYPE);

        setMaterialPart(materialPart);
        setMaterialPartRevision(materialPartRevision);
        setConsumeFactor(consumeFactor);
        setAlternateConsumeFactor(alternateConsumeFactor);
    }

    public void setMaterialName(String materialName)
    {
        getPropertyContainer().setString("MaterialName", materialName);
    }

    public String getMaterialName()
    {
        return getPropertyContainer().getString("MaterialName", "");
    }

    private void setMaterialPart(String materialPart)
    {
        getPropertyContainer().setString("MaterialPart", materialPart);
    }

    public String getMaterialPart()
    {
        return getPropertyContainer().getString("MaterialPart", "");
    }

    private void setMaterialPartRevision(String materialPartRevision)
    {
        getPropertyContainer().setString("MaterialPartRevision", materialPartRevision);
    }

    public String getMaterialPartRevision()
    {
        return getPropertyContainer().getString("MaterialPartRevision", "");
    }

    private void setConsumeFactor(String consumeFactor)
    {
        getPropertyContainer().setString("ConsumeFactor", consumeFactor);
    }

    public String getConsumeFactor()
    {
        return getPropertyContainer().getString("ConsumeFactor", "");
    }

    private void setAlternateConsumeFactor(String alternateConsumeFactor)
    {
        getPropertyContainer().setString("AlternateConsumeFactor", alternateConsumeFactor);
    }

    public String getAlternateConsumeFactor()
    {
        return getPropertyContainer().getString("AlternateConsumeFactor", "");
    }

    public void setUseRor(String useRor)
    {
        getPropertyContainer().setString("UseRor", useRor);
    }

    public String isUseRor()
    {
        return getPropertyContainer().getString("UseRor", "false");
    }

    public void setQty(String qty)
    {
        getPropertyContainer().setString("Qty", qty);
    }

    public String getQty()
    {
        return getPropertyContainer().getString("Qty", "");
    }

    public void setQty2(String qty2)
    {
        getPropertyContainer().setString("Qty2", qty2);
    }

    public String getQty2()
    {
        return getPropertyContainer().getString("Qty2", "");
    }

}
