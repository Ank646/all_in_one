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

@JsonPropertyOrder({"process", "runCount"})
public class MachineBatchProcesses
{
    private MachineBatchProcess machineBatchProcess;
    private Integer             runCount;

    public MachineBatchProcesses(MachineBatchProcess machineBatchProcess, Integer runCount)
    {
        this.machineBatchProcess = machineBatchProcess;
        this.runCount = runCount;
    }

    public Integer getRunCount()
    {
        return runCount;
    }

    public void setRunCount(Integer runCount)
    {
        this.runCount = runCount;
    }

    public MachineBatchProcess getProcess()
    {
        return machineBatchProcess;
    }

    public void setProcess(MachineBatchProcess machineBatchProcess)
    {
        this.machineBatchProcess = machineBatchProcess;
    }
}
