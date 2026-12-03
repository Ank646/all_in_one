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

package de.znt.services.mvdb.operation;

import de.znt.services.mvdb.operation.schema.MaterialSetup;
import de.znt.services.restclient.operation.RestClientResponseBase;

import java.util.List;

public class UpdateMaterialSetupResponse
    extends RestClientResponseBase
{
    private String toolid;
    private String area;
    private List<MaterialSetup> materialsetups;

    public String getToolid()
    {
        return toolid;
    }

    public void setToolid(String toolid)
    {
        this.toolid = toolid;
    }

    public String getArea()
    {
        return area;
    }

    public void setArea(String area)
    {
        this.area = area;
    }

    public List<MaterialSetup> getMaterialsetups()
    {
        return materialsetups;
    }

    public void setMaterialsetups(List<MaterialSetup> materialsetups)
    {
        this.materialsetups = materialsetups;
    }
}
