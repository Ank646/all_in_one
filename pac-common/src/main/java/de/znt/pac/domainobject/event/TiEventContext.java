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

package de.znt.pac.domainobject.event;

import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.scenario.Scenario;

import java.util.Optional;

public class TiEventContext
    extends EventContext
{
    public static final String ATTR_PROCESS_JOB = Scenario.BINDING_PROCESS_JOB;

    public void setTiProcessJob(TiProcessJob tiProcessJob)
    {
        logInfo("setTiProcessJob: " + (tiProcessJob != null ? tiProcessJob.getId() : " null"));
        setReference(ATTR_PROCESS_JOB, tiProcessJob);
    }

    public Optional<TiProcessJob> getTiProcessJob()
    {
        return Optional.ofNullable(getReference(ATTR_PROCESS_JOB));
    }
}
