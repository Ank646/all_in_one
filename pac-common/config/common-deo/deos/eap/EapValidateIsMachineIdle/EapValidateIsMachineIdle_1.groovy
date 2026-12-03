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

package eap.EapValidateIsMachineIdle

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.TiContainerState
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO validates if any machine is idle by checking the state of the containers in the process jobs.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Retrieves the list of process jobs from the tiProcessJobManager.</li>
    <li>Iterates through each process job and retrieves the containers associated with each job.</li>
    <li>Checks the state of each container to see if it is in the "PROCESSING" state.</li>
    <li>If any container is found in the "PROCESSING" state, throws exception indicating that the machine is not idle.</li>
</ul>
''')
class EapValidateIsMachineIdle_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiProcessJobManager")
    TiProcessJobManager tiProcessJobManager

    @DeoExecute
    public void execute()
    {
        def processJob = tiProcessJobManager.getProcessJobs()
        processJob.stream().forEach {
            job ->
                def containers = job.getContainers()
                containers.stream().forEach {container ->
                    if (container.isState(TiContainerState.PROCESSING))
                    {
                        def errorMessage = PacAllI18n.localize(TiCommonI18n.EAPVALIDATEISMACHINEIDLE_ERROR_MESSAGE)
                        throw new DeoExecutionException(errorMessage)
                    }
                }
        }
    }
}