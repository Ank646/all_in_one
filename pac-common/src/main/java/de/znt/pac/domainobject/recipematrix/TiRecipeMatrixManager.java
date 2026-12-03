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

package de.znt.pac.domainobject.recipematrix;

import de.znt.util.exception.DuplicateItemException;
import de.znt.pac.domainobject.DomainObjectManager;
import de.znt.pac.domainobject.filter.FilterDomainObject;
import org.springframework.beans.factory.annotation.Autowired;

import jakarta.annotation.PostConstruct;
import java.util.List;

public class TiRecipeMatrixManager
{
    @Autowired(required = true)
    protected DomainObjectManager _domainObjectManager;

    @PostConstruct
    protected void initialize()
    {
        _domainObjectManager.addType(TiRecipeMatrixEntry.TYPE);
    }

    public void addRecipeMatrixEntry(TiRecipeMatrixEntry entry)
        throws DuplicateItemException
    {
        _domainObjectManager.add(entry);
    }

    public TiRecipeMatrixEntry removeRecipeMatrixEntry(TiRecipeMatrixEntry entry)
    {
        return entry != null ? _domainObjectManager.remove(entry) : null;
    }

    public List<TiRecipeMatrixEntry> getTiRecipeMatrixEntries(FilterDomainObject<TiRecipeMatrixEntry> filter)
    {
        return _domainObjectManager.getAll(TiRecipeMatrixEntry.TYPE, filter);
    }
}
