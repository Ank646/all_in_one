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

import com.vaadin.flow.component.grid.dataview.GridListDataView;

public class UiRecipeMatrixObjectFilter
{
    private GridListDataView<UiRecipeMatrixObject> dataView;

    private String jobType;
    private String originalFactory;
    private String waferSize;
    private String waferThickness;
    private String waferSeparator;
    private String canisterType;
    private String foup1CassetteType;
    private String foup2CassetteType;
    private String recipe;

    public UiRecipeMatrixObjectFilter(GridListDataView<UiRecipeMatrixObject> dataView)
    {
        this.dataView = dataView;
        this.dataView.addFilter(this::test);
    }

    public boolean test(UiRecipeMatrixObject uiRecipeMatrixObject)
    {
        boolean matchesJobType = matches(uiRecipeMatrixObject.getJobType(), jobType);
        boolean matchesOriginalFactory = matches(uiRecipeMatrixObject.getOriginalFactory(), originalFactory);
        boolean matchesWaferSize = matches(uiRecipeMatrixObject.getWaferSize(), waferSize);
        boolean matchesWaferThickness = matches(uiRecipeMatrixObject.getWaferThickness(), waferThickness);
        boolean matchesWaferSeparator = matches(uiRecipeMatrixObject.getWaferSeparator(), waferSeparator);
        boolean matchesCanisterType = matches(uiRecipeMatrixObject.getCanisterType(), canisterType);
        boolean matchesFoup1CassetteType = matches(uiRecipeMatrixObject.getFoup1CassetteType(), foup1CassetteType);
        boolean matchesFoup2CassetteType = matches(uiRecipeMatrixObject.getFoup2CassetteType(), foup2CassetteType);
        boolean matchesRecipe = matches(uiRecipeMatrixObject.getRecipe(), recipe);

        return matchesJobType && matchesOriginalFactory && matchesWaferSize && matchesWaferThickness && matchesWaferSeparator && matchesCanisterType && matchesFoup1CassetteType && matchesFoup2CassetteType && matchesRecipe;
    }

    private boolean matches(String value, String searchTerm)
    {
        return searchTerm == null || searchTerm.isEmpty() || (value != null && value.toLowerCase().contains(searchTerm.toLowerCase()));
    }

    public void setJobType(String jobType)
    {
        this.jobType = jobType;
        dataView.refreshAll();
    }

    public void setOriginalFactory(String originalFactory)
    {
        this.originalFactory = originalFactory;
        dataView.refreshAll();
    }

    public void setWaferSize(String waferSize)
    {
        this.waferSize = waferSize;
        dataView.refreshAll();
    }

    public void setWaferThickness(String waferThickness)
    {
        this.waferThickness = waferThickness;
        dataView.refreshAll();
    }

    public void setWaferSeparator(String waferSeparator)
    {
        this.waferSeparator = waferSeparator;
        dataView.refreshAll();
    }

    public void setCanisterType(String canisterType)
    {
        this.canisterType = canisterType;
        dataView.refreshAll();
    }

    public void setFoup1CassetteType(String foup1CassetteType)
    {
        this.foup1CassetteType = foup1CassetteType;
        dataView.refreshAll();
    }

    public void setFoup2CassetteType(String foup2CassetteType)
    {
        this.foup2CassetteType = foup2CassetteType;
        dataView.refreshAll();
    }

    public void setRecipe(String recipe)
    {
        this.recipe = recipe;
        dataView.refreshAll();
    }
}
