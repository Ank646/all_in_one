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
import java.util.Collection;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "SortingJobTypeSchemaComponent")
public class SortingJobTypeSchemaComponent
    extends SchemaComponent
{

    @XmlAttribute(name = "JobType", required = true)
    protected String jobType;

    public SortingJobTypeSchemaComponent()
    {
        super();
    }

    public SortingJobTypeSchemaComponent(String id, String name, String description,
                                         List<SchemaItem> schemaItems, String jobType)
    {
        super(id, name, description, schemaItems);
        this.jobType = jobType;
    }

    public String getJobType()
    {
        return jobType;
    }

    public void setJobType(String value)
    {
        this.jobType = value;
    }

    public SortingJobTypeSchemaComponent withJobType(String value)
    {
        setJobType(value);
        return this;
    }

    @Override
    public SortingJobTypeSchemaComponent withSchemaItems(SchemaItem... values)
    {
        if (values != null)
        {
            for (SchemaItem value : values)
            {
                getSchemaItems().add(value);
            }
        }
        return this;
    }

    @Override
    public SortingJobTypeSchemaComponent withSchemaItems(Collection<SchemaItem> values)
    {
        if (values != null)
        {
            getSchemaItems().addAll(values);
        }
        return this;
    }

    @Override
    public SortingJobTypeSchemaComponent withId(String value)
    {
        setId(value);
        return this;
    }

    @Override
    public SortingJobTypeSchemaComponent withName(String value)
    {
        setName(value);
        return this;
    }

    @Override
    public SortingJobTypeSchemaComponent withDescription(String value)
    {
        setDescription(value);
        return this;
    }
}
