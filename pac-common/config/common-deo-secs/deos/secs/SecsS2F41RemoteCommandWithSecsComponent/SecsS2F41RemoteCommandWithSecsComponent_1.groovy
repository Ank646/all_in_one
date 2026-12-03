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

package secs.SecsS2F41RemoteCommandWithSecsComponent

import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S2F41HostCommandSend
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsComponent
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes a direct SECS/GEM call to send a host command.<br/><br/>
It performs the following steps:
<ul>
    <li>Retrieves the command and its parameters from the input.</li>
    <li>Constructs an <b>S2F41HostCommandSend</b> request with the command name.</li>
    <li>If parameters are provided, they are added to the request.</li>
    <li>Sends the request to the SECS/GEM service and processes the response.</li>
    <li>Checks the acknowledgment code (HCACK) from the response to determine if the command was accepted. If the command is not accepted and the acknowledgment code is 0x02, the DEO verifies if the acknowledgment code is valid. If not, an error message is logged and an exception is thrown.</li>
</ul>
''')
class SecsS2F41RemoteCommandWithSecsComponent_1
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

        def cmd = parameters.get(DeoConstant.PARAM_CMD)
        Map<SecsComponent, SecsComponent> parameter = parameters.get(DeoConstant.PARAM_CMD_PARAMETERS) as Map<SecsComponent, SecsComponent>
        def request = new S2F41HostCommandSend(new SecsAsciiItem(cmd as String))
        if (parameter != null)
        {
            parameter.entrySet().forEach {it ->
                def paramName = it.getKey()
                def paramValue = it.getValue()
                request.addParameter(paramName, paramValue)
            }
        }
        def response = secsGemService.sendS2F41HostCommandSend(request)
        /*HCACK     Format: B:1 (invariant)     Used by: S2F42 S2F50
        remote command acknowledge         Example: "B:1 0x00"
        0 - ok, completed
        1 - invalid command
        2 - cannot do now
        3 - parameter error
        4 - initiated for asynchronous completion
        5 - rejected, already in desired condition
        6 - invalid object*/
        if (!response.isCommandAccepted())
        {
            def hCAck = response.getData().getHCAck()
            if (hCAck == 0x02)
            {
                def valid = TiConfig.isAckCodeValid("S2F41", hCAck)
                if (!valid)
                {
                    String errorDescription = PacAllI18n.localize(TiCommonI18n.SECSS2F41SENDREMOTECOMMAND_ERROR_GENERAL, hCAck)
                    throw new DeoExecutionException(errorDescription)
                }
            }
        }
    }
}