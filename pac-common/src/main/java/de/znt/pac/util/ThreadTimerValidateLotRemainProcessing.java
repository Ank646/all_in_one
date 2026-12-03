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

package de.znt.pac.util;

import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.TiContainerState;

import java.util.List;

public class ThreadTimerValidateLotRemainProcessing
    extends Thread
{

    long               timeLength;
    long               startTimeMillis;
    List<TiProcessJob> processJobs;

    public ThreadTimerValidateLotRemainProcessing(List<TiProcessJob> processJobs, long startTimeMillis, long timeLength)
    {
        super();
        this.processJobs = processJobs;
        this.startTimeMillis = startTimeMillis;
        this.timeLength = timeLength;
    }

    @Override
    public void run()
    {
        while (System.currentTimeMillis() - startTimeMillis < timeLength)
        {

            boolean containerInProcessing = containerInProcessing();

            if (!containerInProcessing)
            {
                try
                {
                    sleep(60000);
                }
                catch (InterruptedException e)
                {
                    e.printStackTrace();
                }
            }
            else
            {
                //                throw new RuntimeException("s");
            }

            // Check if there are no more process jobs
            if (processJobs.isEmpty())
            {
                break;
            }
        }
    }

    public boolean containerInProcessing()
    {
        return processJobs.stream().anyMatch(tiProcessJob -> tiProcessJob.getContainers().stream().anyMatch(tiContainer -> tiContainer.isState(TiContainerState.PROCESSING)));
    }
}
