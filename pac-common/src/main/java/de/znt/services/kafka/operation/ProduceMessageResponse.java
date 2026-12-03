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

package de.znt.services.kafka.operation;

public class ProduceMessageResponse
{
    private boolean success = false;

    private Integer partition;

    private Long offset;

    public ProduceMessageResponse()
    {
    }

    public void setSuccess(boolean success)
    {
        this.success = success;
    }

    public boolean isSuccess()
    {
        return success;
    }

    public void setPartition(Integer partition)
    {
        this.partition = partition;
    }

    public Integer getPartition()
    {
        return partition;
    }

    public void setOffset(Long offset)
    {
        this.offset = offset;
    }

    public Long getOffset()
    {
        return offset;
    }

    @Override
    public String toString()
    {
        return "{" +
               "\"success\":" + success +
               ", \"partition\":" + partition +
               ", \"offset\":" + offset +
               "}";

    }
}
