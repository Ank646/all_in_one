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

package secs.SecsS10F3SendTerminalMessage

import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to send a terminal message to the equipment.<br/><br/>
''')
class SecsS10F3SendTerminalMessage_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute
    public void execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)

        def message = parameters.get(DeoConstant.PARAM_MESSAGE)
        def terminalId = parameters.getOrDefault(DeoConstant.PARAM_TERMINAL_ID, 1)
        secsGemService.sendTerminalMessage(terminalId as byte, message as String)
    }
}