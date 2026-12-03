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
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlType;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "SortingJobTypeSchemaItem")
public class SortingJobTypeSchemaItem
    extends SchemaItem
{

    @XmlAttribute(name = "ObjectType")
    protected SortingJobTypeEnumObjectType objectType; // e.g., "SourceCassette", "TargetCassette"

    @XmlAttribute(name = "Trigger")
    protected SortingJobTypeEnumTrigger trigger;

    public SortingJobTypeSchemaItem()
    {
        super();
    }

    public SortingJobTypeSchemaItem(String id, String name, String description, SchemaItemType type,
                                    String unit, SortingJobTypeEnumObjectType objectType, SortingJobTypeEnumTrigger trigger)
    {
        super(id, name, description, type, unit);
        this.objectType = objectType;
        this.trigger = trigger;
    }

    public SortingJobTypeEnumObjectType getObjectType()
    {
        return objectType;
    }

    public void setObjectType(SortingJobTypeEnumObjectType value)
    {
        this.objectType = value;
    }

    public SortingJobTypeEnumTrigger getTrigger()
    {
        return trigger;
    }

    public void setTrigger(SortingJobTypeEnumTrigger value)
    {
        this.trigger = value;
    }

    public SortingJobTypeSchemaItem withObjectType(SortingJobTypeEnumObjectType value)
    {
        setObjectType(value);
        return this;
    }

    public SortingJobTypeSchemaItem withTrigger(SortingJobTypeEnumTrigger value)
    {
        setTrigger(value);
        return this;
    }

    @Override
    public SortingJobTypeSchemaItem withId(String value)
    {
        setId(value);
        return this;
    }

    @Override
    public SortingJobTypeSchemaItem withName(String value)
    {
        setName(value);
        return this;
    }

    @Override
    public SortingJobTypeSchemaItem withDescription(String value)
    {
        setDescription(value);
        return this;
    }
}
