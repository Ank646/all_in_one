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

import de.znt.services.mvdb.operation.schema.MaterialSetupUpdate;
import de.znt.services.restclient.operation.RestClientRequestBase;

import jakarta.ws.rs.core.MediaType;
import java.util.List;

public class UpdateMaterialSetupRequest
    extends RestClientRequestBase
{
    private String toolId;
    private String area;
    private List<MaterialSetupUpdate> materialsetups;
    private String requestBody;

    public UpdateMaterialSetupRequest()
    {
        setMediaType(MediaType.APPLICATION_JSON_TYPE);
    }

    public String getToolId()
    {
        return toolId;
    }

    public void setToolId(String toolId)
    {
        this.toolId = toolId;
    }

    public String getArea()
    {
        return area;
    }

    public void setArea(String area)
    {
        this.area = area;
    }

    public List<MaterialSetupUpdate> getMaterialsetups()
    {
        return materialsetups;
    }

    public void setMaterialsetups(List<MaterialSetupUpdate> materialsetups)
    {
        this.materialsetups = materialsetups;
    }

    public void generateResourcePath()
    {
        if (toolId != null && area != null)
        {
            setResourcePath(String.format("/materialsetup/%s/%s", toolId, area));
        }
    }

    public String getRequestBody()
    {
        return requestBody;
    }

    public void setRequestBody(String requestBody)
    {
        this.requestBody = requestBody;
    }
}
