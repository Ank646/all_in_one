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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@JsonPropertyOrder({"machineId", "startEpoch", "endEpoch", "lots", "employeeId", "processes"})
public class MachineBatch
{
    private String                             machineId;
    private Long                               startEpoch;
    private Long                               endEpoch;
    private List<MachineBatchLots>             lots;
    private String                             employeeId;
    private Map<String, MachineBatchProcesses> processes = new HashMap<>();

    public MachineBatch(String machineId, Long startEpoch, Long endEpoch, List<MachineBatchLots> lots, String employeeId, MachineBatchProcesses machineBatchProcesses)
    {
        this.machineId = machineId;
        this.startEpoch = startEpoch;
        this.endEpoch = endEpoch;
        this.lots = lots;
        this.employeeId = employeeId;
        this.processes.put(machineBatchProcesses.getProcess().getName(), machineBatchProcesses);
    }

    public String getMachineId()
    {
        return machineId;
    }

    public void setMachineId(String machineId)
    {
        this.machineId = machineId;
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

    public String getEmployeeId()
    {
        return employeeId;
    }

    public void setEmployeeId(String employeeId)
    {
        this.employeeId = employeeId;
    }

    public List<MachineBatchLots> getLots()
    {
        return lots;
    }

    public void setLots(List<MachineBatchLots> lots)
    {
        this.lots = lots;
    }

    public Map<String, MachineBatchProcesses> getProcesses()
    {
        return processes;
    }

    public void setProcesses(MachineBatchProcesses machineBatchProcesses)
    {
        this.processes.put(machineBatchProcesses.getProcess().getName(), machineBatchProcesses);
    }
}
