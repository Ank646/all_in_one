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

package secs.SecsS16F17PRJobDequeue

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S16F17ProcessJobDequeue
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to dequeue the process job.<br/><br/>
It constructs an <b>S16F17ProcessJobDequeue</b> with the following details:
<ul>
    <li><b>Process Job</b>: Sets the process job ID</li>
</ul>
The constructed request is sent using the <b>S16F17ProcessJobDequeue</b> method. 
The response is returned for further use.

''')
class SecsS16F17PRJobDequeue_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    String serviceName

    @DeoBinding(id = "Parameters")
    ArrayList parameters

    SecsGemService secsGemService

    @DeoExecute(result = "Result")
    public boolean execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)

        def primary = new S16F17ProcessJobDequeue()
        parameters.each {jobId ->
            primary.getData().addPRJOBID(jobId as String)
        }
        def secondary = secsGemService.sendS16F17ProcessJobDequeue(primary)
        def state = secondary.getData().getAcknowledgeState()
        return (boolean) state.getACKA()
    }
}