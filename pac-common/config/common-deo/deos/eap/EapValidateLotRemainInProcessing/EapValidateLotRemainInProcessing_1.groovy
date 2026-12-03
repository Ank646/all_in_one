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

package eap.EapValidateLotRemainInProcessing

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.util.ThreadTimerValidateLotRemainProcessing
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO initiates a background thread to validate the remaining processing time for lots in the process jobs.<br/><br/>
The DEO performs the following steps:
<ul>
    <li>Retrieves the list of process jobs from the tiProcessJobManager.</li>
    <li>Gets the current system time in milliseconds.</li>
    <li>Reads the time length from the configuration properties using the key "TIME_KEY".</li>
    <li>Creates a new instance of `ThreadTimerValidateLotRemainProcessing` with the process jobs, current time, and parsed time length.</li>
    <li>Starts the thread to validate the remaining processing time.</li>
</ul>
''')
class EapValidateLotRemainInProcessing_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiProcessJobManager")
    TiProcessJobManager tiProcessJobManager

    @DeoExecute
    public void execute()
    {
        def processJob = tiProcessJobManager.getProcessJobs()
        def currentTimeInMilli = System.currentTimeMillis()
        //TAKE NOTE that the thread will only be stopped when it hit the configured limit, hence the limit must be set reasonably
        int timeLength = TiConfig.getProcessTimerMaxLimit()

        ThreadTimerValidateLotRemainProcessing thread = new ThreadTimerValidateLotRemainProcessing(processJob, currentTimeInMilli, timeLength)
        thread.start()
    }
}