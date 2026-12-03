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

package secs.SecsS7F25FormattedProcessProgramRequest

import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S7F25FormattedProcessProgramRequest
import de.znt.zsecs.composite.SecsAsciiItem
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class SecsS7F25FormattedProcessProgramRequest_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    LinkedHashMap parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute(result = "Result")
    public Map execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)

        def ppid = parameters.get(DeoConstant.PARAM_PPID) as String
        def result = new HashMap()

        def request = new S7F25FormattedProcessProgramRequest(new SecsAsciiItem(ppid))
        def response = secsGemService.sendS7F25FormattedProcessProgramRequest(request)
        if (response.getData().getProcessCommands().getSize() > 0)
        {
            def secsMessage = response.buildMessage()
            def message = secsMessage.getSML().replaceFirst("S7F26", "S7F23")
            //            logger.info message
            result.put(ppid, message.getBytes())
        }
        return result
    }
}