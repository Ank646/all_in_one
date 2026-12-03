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

package de.znt.services.mvdb.operation.schema;

import java.util.List;

public class MaterialSetup
{
    private String displayName;
    private String name;
    private String occurrence;
    private SpecItems specItems;
    private List<String> value;
    private String order;
    private ValidationSetup validationSetup;

    public String getDisplayName()
    {
        return displayName;
    }

    public void setDisplayName(String displayName)
    {
        this.displayName = displayName;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public String getOccurrence()
    {
        return occurrence;
    }

    public void setOccurrence(String occurrence)
    {
        this.occurrence = occurrence;
    }

    public SpecItems getSpecItems()
    {
        return specItems;
    }

    public void setSpecItems(SpecItems specItems)
    {
        this.specItems = specItems;
    }

    public List<String> getValue()
    {
        return value;
    }

    public void setValue(List<String> value)
    {
        this.value = value;
    }

    public String getOrder()
    {
        return order;
    }

    public void setOrder(String order)
    {
        this.order = order;
    }

    public ValidationSetup getValidationSetup()
    {
        return validationSetup;
    }

    public void setValidationSetup(ValidationSetup validationSetup)
    {
        this.validationSetup = validationSetup;
    }
}
