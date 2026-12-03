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

package de.znt.services.emap.operation.schema;

import java.util.Map;

public class BinCodes
{
    private Map<String, Integer> totalCount;
//    private Integer additionalProperties;
    private Map<String, Integer> count;

    public Map<String, Integer> getTotalCount()
    {
        return totalCount;
    }
    public void setTotalCount(Map<String, Integer> totalCount)
    {
        this.totalCount = totalCount;
    }


//    public Integer getAdditionalProperties()
//    {
//        return additionalProperties;
//    }
//
//    public void setAdditionalProperties(Integer additionalProperties)
//    {
//        this.additionalProperties = additionalProperties;
//    }

    public Map<String, Integer> getCount()
    {
        return count;
    }
    public void setCount(Map<String, Integer> count)
    {
        this.count = count;
    }

}