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

package eap.EapAutoCleanProcessJob

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.util.TiUtils
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles the automatic cleanup of a process job based on configuration.
''')
class EapAutoCleanProcessJob_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiProcessJob processJob

    @DeoBinding
    TiProcessJobManager tiProcessJobManager

    @DeoBinding
    TiContainerState tiContainerState

    @DeoExecute
    public void execute()
    {
        if (TiConfig.isAutoCleanupProcessJobEnabled())
        {
            def allValidToRemove = true
            def allHoldValidToRemove = true
            def containers = processJob.getContainers()
            containers.each {container ->
                {
                    if (TiUtils.isLotValidToRemove(container) && container.isState(tiContainerState))
                    {
                        // OK
                    }
                    else
                    {
                        allValidToRemove = false
                    }

                    if (!container.isState(TiContainerState.ONHOLD)) {
                        allHoldValidToRemove = false
                    }
                }
            }

            if (allValidToRemove)
            {
                tiProcessJobManager.removeProcessJob(processJob)
            }

            if  (TiConfig.getCleanOnHoldProcessJob())
            {
                if (allHoldValidToRemove)
                {
                    tiProcessJobManager.removeProcessJob(processJob)
                }
            }
        }
    }
}