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

package secs.SecsS16F21ProcessJobGetSpace

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S16F21ProcessJobGetSpace
import de.znt.services.secs.dto.S16F22ProcessJobGetSpaceSend
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to get the available space for process jobs.<br/><br/>
It constructs an <b>S16F21ProcessJobGetSpace</b> request and sends it using the <b>sendS16F21ProcessJobGetSpace</b> method. 
The response is processed to extract the available process job space, then returned as an integer value.
''')
class SecsS16F21ProcessJobGetSpace_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute(result = "Result")
    public Integer execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)
        
        S16F21ProcessJobGetSpace request = new S16F21ProcessJobGetSpace()
        S16F22ProcessJobGetSpaceSend response = secsGemService.sendS16F21ProcessJobGetSpace(request)

        Integer processJobSpace = response.getPRJOBSPACE()

        logger.info("ProcessJobSpace = " + processJobSpace)

        return processJobSpace
    }
}