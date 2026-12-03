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

package de.znt.services.tims.schema;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

@JsonPropertyOrder({"startEpoch", "endEpoch"})
public class Traces
{

    private Long startEpoch;
    private Long endEpoch;

    private TraceDataEntries entries;

    public Traces()
    {
    }

    public Long getStartEpoch()
    {
        return startEpoch;
    }

    public void setStartEpoch(Long startEpoch)
    {
        this.startEpoch = startEpoch;
    }

    public Long getEndEpoch()
    {
        return endEpoch;
    }

    public void setEndEpoch(Long endEpoch)
    {
        this.endEpoch = endEpoch;
    }

    public TraceDataEntries getEntries() {
        return entries;
    }

    public void setEntries(TraceDataEntries entries) {
        this.entries = entries;
    }
}
