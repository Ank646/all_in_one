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

package de.znt.pac.uiflow.model;

public class UiRecipeMatrixObject
{
    private String id;
    private String jobType;
    private String originalFactory;
    private String waferSize;
    private String waferThickness;
    private String waferSeparator;
    private String canisterType;
    private String foup1CassetteType;
    private String foup2CassetteType;
    private String recipe;

    public String getId()
    {
        return id;
    }

    public void setId(String id)
    {
        this.id = id;
    }

    public String getJobType()
    {
        return jobType;
    }

    public void setJobType(String jobType)
    {
        this.jobType = jobType;
    }

    public String getOriginalFactory()
    {
        return originalFactory;
    }

    public void setOriginalFactory(String originalFactory)
    {
        this.originalFactory = originalFactory;
    }

    public String getWaferSize()
    {
        return waferSize;
    }

    public void setWaferSize(String waferSize)
    {
        this.waferSize = waferSize;
    }

    public String getWaferThickness()
    {
        return waferThickness;
    }

    public void setWaferThickness(String waferThickness)
    {
        this.waferThickness = waferThickness;
    }

    public String getWaferSeparator()
    {
        return waferSeparator;
    }

    public void setWaferSeparator(String waferSeparator)
    {
        this.waferSeparator = waferSeparator;
    }

    public String getCanisterType()
    {
        return canisterType;
    }

    public void setCanisterType(String canisterType)
    {
        this.canisterType = canisterType;
    }

    public String getFoup1CassetteType()
    {
        return foup1CassetteType;
    }

    public void setFoup1CassetteType(String foup1CassetteType)
    {
        this.foup1CassetteType = foup1CassetteType;
    }

    public String getFoup2CassetteType()
    {
        return foup2CassetteType;
    }

    public void setFoup2CassetteType(String foup2CassetteType)
    {
        this.foup2CassetteType = foup2CassetteType;
    }

    public String getRecipe()
    {
        return recipe;
    }

    public void setRecipe(String recipe)
    {
        this.recipe = recipe;
    }
}
