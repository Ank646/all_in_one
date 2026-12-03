/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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

package de.znt.pac.mapping.data;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlType;
import java.util.Collection;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "SortingJobTypeSchema")
public class SortingJobTypeSchema
    extends Schema
{

    public SortingJobTypeSchema()
    {
        super();
    }

    public SortingJobTypeSchema(String id, String name, String description, List<SchemaComponent> schemaComponents,
                                List<SchemaItemGroup> schemaItemGroups, List<SchemaSubscription> schemaSubscriptions,
                                String serviceName)
    {
        super(id, name, description, schemaComponents, schemaItemGroups, schemaSubscriptions, serviceName);
    }

    @Override
    public SortingJobTypeSchema withSchemaComponents(SchemaComponent... values)
    {
        if (values != null)
        {
            for (SchemaComponent value : values)
            {
                getSchemaComponents().add(value);
            }
        }
        return this;
    }

    @Override
    public SortingJobTypeSchema withSchemaComponents(Collection<SchemaComponent> values)
    {
        if (values != null)
        {
            getSchemaComponents().addAll(values);
        }
        return this;
    }

    @Override
    public SortingJobTypeSchema withSchemaItemGroups(SchemaItemGroup... values)
    {
        if (values != null)
        {
            for (SchemaItemGroup value : values)
            {
                getSchemaItemGroups().add(value);
            }
        }
        return this;
    }

    @Override
    public SortingJobTypeSchema withSchemaItemGroups(Collection<SchemaItemGroup> values)
    {
        if (values != null)
        {
            getSchemaItemGroups().addAll(values);
        }
        return this;
    }

    @Override
    public SortingJobTypeSchema withSchemaSubscriptions(SchemaSubscription... values)
    {
        if (values != null)
        {
            for (SchemaSubscription value : values)
            {
                getSchemaSubscriptions().add(value);
            }
        }
        return this;
    }

    @Override
    public SortingJobTypeSchema withSchemaSubscriptions(Collection<SchemaSubscription> values)
    {
        if (values != null)
        {
            getSchemaSubscriptions().addAll(values);
        }
        return this;
    }

    @Override
    public SortingJobTypeSchema withServiceName(String value)
    {
        setServiceName(value);
        return this;
    }

    @Override
    public SortingJobTypeSchema withId(String value)
    {
        setId(value);
        return this;
    }

    @Override
    public SortingJobTypeSchema withName(String value)
    {
        setName(value);
        return this;
    }

    @Override
    public SortingJobTypeSchema withDescription(String value)
    {
        setDescription(value);
        return this;
    }
}
