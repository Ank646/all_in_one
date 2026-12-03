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

import java.util.ArrayList;
import java.util.List;

import de.znt.pac.mapping.data.Mapping;
import de.znt.pac.mapping.data.SchemaItemRef;

public class MappingWrapper
    extends Mapping
{
    private boolean _editing;
    private long _tempId;

    public MappingWrapper()
    {
        super();
        setTempId(System.currentTimeMillis());
    }

    public MappingWrapper(long tempId)
    {
        super();
        setTempId(tempId);
    }

    public MappingWrapper(List<SchemaItemRef> sources, SchemaItemRef target, String conversionId)
    {
        super(sources, target, conversionId);
    }

    public String getSourceSchemaItemId()
    {
        if (getSources().size() > 0)
        {
            return getSources().get(0).getSchemaItemId();
        }
        else
        {
            return "";
        }
    }

    public void setSourceSchemaItemId(String schemaItemId)
    {
        if (getSources().size() > 0)
        {
            getSources().get(0).setSchemaItemId(schemaItemId);
        }
        else
        {
            withSources(new SchemaItemRef(new ArrayList<>(0), "resolve from mapping.xml", "resolve from mapping.xml", schemaItemId));
        }
    }

    public String getTargetSchemaItemId()
    {
        if (getTarget() != null)
        {
            return getTarget().getSchemaItemId();
        }

        return "";
    }

    public void setTargetSchemaItemId(String schemaItemId)
    {
        if (getTarget() != null)
        {
            getTarget().setSchemaItemId(schemaItemId);
        }
        else
        {
            withTarget(new SchemaItemRef(new ArrayList<>(0), "resolve from mapping.xml", "resolve from mapping.xml", schemaItemId));
        }
    }

    public boolean isEditing()
    {
        return _editing;
    }

    public void makeEditing(boolean editing)
    {
        _editing = editing;
    }

    public void setTempId(long currentTimeMillis)
    {
        _tempId = currentTimeMillis;
    }

    public long getTempId()
    {
        return _tempId;
    }
}
