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

import jakarta.xml.bind.annotation.XmlEnum;
import jakarta.xml.bind.annotation.XmlEnumValue;
import jakarta.xml.bind.annotation.XmlType;

@XmlType(name = "SortingJobTypeEnumObjectType")
@XmlEnum
public enum SortingJobTypeEnumObjectType
{
    @XmlEnumValue("Source")
    SOURCE("Source"),
    @XmlEnumValue("Target")
    TARGET("Target"),
    @XmlEnumValue("Both")
    BOTH("Both");

    private final String value;

    SortingJobTypeEnumObjectType(String v)
    {
        value = v;
    }

    public static SortingJobTypeEnumObjectType fromValue(String v)
    {
        for (SortingJobTypeEnumObjectType c : SortingJobTypeEnumObjectType.values())
        {
            if (c.value.equals(v))
            {
                return c;
            }
        }
        throw new IllegalArgumentException(v);
    }

    public String value()
    {
        return value;
    }
}
