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

package ui.EapUpdateContainerStatus

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO updates the status of a container and the associated process job.<br/><br/>
Retrieves the process job associated with the container ID, if the process job is present, updates its state to the new container state.
''')
class EapUpdateContainerStatus_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiProcessJobManager")
    TiProcessJobManager processJobManager

    @DeoBinding(id = "TiProcessJob")
    TiProcessJob processJob

    @DeoBinding(id = "TiContainer")
    TiContainer container

    @DeoBinding(id = "TiContainerState")
    TiContainerState tiContainerState

    @DeoBinding(id = "WipOpByMainContainer")
    Boolean wipOpByMainContainer

    @DeoExecute
    public void execute()
    {
        if (wipOpByMainContainer) {
            def containers = processJob.getContainers()
            containers.each { container ->
                {
                    if ((!container.isState(TiContainerState.MOVED_OUT)) && (!container.isState(TiContainerState.ONHOLD))) {
                        container.updateContainerStatus(tiContainerState)
                    }
                    /*def job = processJobManager.getProcessJobByContainerId(container.getId())
                    if (job.isPresent())
                    {
                        job.get().setDOState(tiContainerState)
                    }*/
                }
            }

            processJob.setDOState(tiContainerState)
            processJob.notifyListeners()
        }
        else
        {
            if ((!container.isState(TiContainerState.MOVED_OUT)) && (!container.isState(TiContainerState.ONHOLD)))
            {
                container.updateContainerStatus(tiContainerState)
            }
            def isAllSameState = true
            def containers = processJob.getContainers()
            containers.each {container ->
                if (container.isState(tiContainerState))
                {
                    //ok
                }
                else
                {
                    isAllSameState = false
                }
            }

            if (isAllSameState)
            {
                processJob.setDOState(tiContainerState)
            }
            processJob.notifyListeners()
        }
    }
}