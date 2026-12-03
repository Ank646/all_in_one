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

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.HashMap;
import java.util.Map;

@JsonPropertyOrder({"@type", "startEpoch", "endEpoch", "runNumber", "batch", "processName", "runType", "lotWafers"})
public class MachineRun
{
    @JsonProperty("@type")
    private String type;

    private Long                startEpoch;
    private Long                endEpoch;
    private Integer             runNumber;
    private MachineBatch        batch;
    private String              processName;
    private String              runType;
    private Map<String, Object> lotWafers = new HashMap<>();

    public MachineRun(Long startEpoch, Long endEpoch, Integer runNumber, MachineBatch batch, String processName, String runType, String type)
    {
        this.startEpoch = startEpoch;
        this.endEpoch = endEpoch;
        this.runNumber = runNumber;
        this.batch = batch;
        this.processName = processName;
        this.runType = runType;
        this.type = type;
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

    public Integer getRunNumber()
    {
        return runNumber;
    }

    public void setRunNumber(Integer runNumber)
    {
        this.runNumber = runNumber;
    }

    public MachineBatch getBatch()
    {
        return batch;
    }

    public void setBatch(MachineBatch batch)
    {
        this.batch = batch;
    }

    public String getProcessName()
    {
        return processName;
    }

    public void setProcessName(String processName)
    {
        this.processName = processName;
    }

    public String getRunType()
    {
        return runType;
    }

    public void setRunType(String runType)
    {
        this.runType = runType;
    }

    public Map<String, Object> getLotWafers()
    {
        return lotWafers;
    }

    public void setLotWafers(Map<String, Object> lotWafers)
    {
        this.lotWafers = lotWafers;
    }

    public String getType()
    {
        return type;
    }

    public void setType(String type)
    {
        this.type = type;
    }
}
