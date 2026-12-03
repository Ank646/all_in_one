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

package zam.EapSetReadyForCoordinatedExecution

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.discretemfg.domainobject.resource.EquipmentPortResource
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.domainobject.filter.FilterDomainObjectsByStates
import de.znt.pac.remote.coordinatedexecution.CoordinatedExecution
import de.znt.pac.remote.coordinatedexecution.CoordinatedExecutionRequestHandler
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO sets the PAC instance ready for coordinated execution depending on process jobs or port states.<br><br>
If validations resolve to <i>true</i>, the instance is set to ready for coordinated execution. 
Wire this DEO to programmatically decide if the PAC instance is ready for coordinated execution to allow instance operations in ZAM (e.g. change version, shut down, etc.)<br>
<ul>
<li>CheckNoActiveProcessJobs - Checks if there is no active ProcessJob (QUEUED, PROCESSING, POSTPROCESSING, COMPLETING, ABORTING).</li>
<li>CheckNoOccupiedPorts - Checks if there is currently no port occupied.</li>
</ul>
''')
class EapSetReadyForCoordinatedExecution_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "CoordinatedExecution")
    private CoordinatedExecution coordinatedExecution

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager processJobManager

    @DeoBinding(id = "Equipment")
    private Equipment equipment

    @DeoBinding(id = "CheckNoActiveProcessJobs")
    private Boolean validateJobs = true

    @DeoBinding(id = "CheckNoOccupiedPorts")
    private Boolean validatePorts = true

    private final static TiContainerState[] INVALID_STATES = [
        TiContainerState.TRACKED_IN,
        TiContainerState.PROCESSING,
        TiContainerState.COMPLETED
    ]

    @DeoExecute
    public void handleReadyForExecution()
    {
        logger.info("Checking if application is ready for coordinated execution.")
        boolean isReady = true

        isReady = validateJobs(isReady)
        isReady = validatePorts(isReady)

        coordinatedExecution.setReadyForExecution(isReady)
    }

    private List<TiContainer> getContainers()
    {
        List<TiProcessJob> jobs = processJobManager.getProcessJobs();
        def containers = new ArrayList()
        jobs.forEach {it ->
            def list = it.getContainers(new FilterDomainObjectsByStates(INVALID_STATES))
            if (list != null && list.size() > 0)
            {
                containers.addAll(list)
            }
        }

        return containers
    }

    private validateJobs(boolean isReady)
    {
        CoordinatedExecutionRequestHandler
        if (isReady && validateJobs && getContainers().size() > 0)
        {
            return false
        }
        return isReady
    }

    private validatePorts(boolean isReady)
    {
        if (isReady && validatePorts && equipment.getPortResources().findAll {EquipmentPortResource port -> port.isOccupied()}.size() > 0)
        {
            return false
        }
        return isReady
    }
}