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

package secs.SecsS2F21SendRemoteCommand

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
import de.znt.services.secs.dto.S2F21RemoteCommandSend
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO sends a remote command directly to the SECS/GEM service.<br/><br/>
It constructs an <b>S2F21RemoteCommandSend</b> request with the provided command parameter:
<ul>
    <li>The command is retrieved from the input parameters and added to the request.</li>
    <li>The constructed request is sent to the SECS/GEM service using the <b>sendS2F21RemoteCommandSend</b> method.</li>
    <li>The response is checked for the command acknowledge code (CMDA):
        <ul>
            <li>If the code is 1, an error indicating the command does not exist is logged, and an exception is thrown.</li>
            <li>If the code is 2, it checks if the acknowledge code is valid. If not, an error indicating the command cannot be executed now is logged, and an exception is thrown.</li>
        </ul>
    </li>
</ul>
''')
class SecsS2F21SendRemoteCommand_1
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
        def request = new S2F21RemoteCommandSend(cmd as String)
        def response = secsGemService.sendS2F21RemoteCommandSend(request)
        def cmda = response.getCMDA().getNumber(0)
        /*CMDA     Format: B:1 (invariant)     Used by: S2F22 S2F28
        command acknowledge code         Example: "B:1 0x00"
        0 - ok
        1 - command does not exist
        2 - not now*/
        if (cmda == 1)
        {
            String errorDescription = PacAllI18n.localize(TiCommonI18n.SECSS2F21SENDREMOTECOMMAND_REJECTED_MESSAGE, cmda)
            throw new DeoExecutionException(errorDescription)
        }
        else if (cmda == 2)
        {
            def valid = TiConfig.isAckCodeValid("S2F21", cmda)
            if (!valid)
            {
                String errorDescription = PacAllI18n.localize(TiCommonI18n.SECSS2F21SENDREMOTECOMMAND_REJECTED_MESSAGE, cmda)
                throw new DeoExecutionException(errorDescription)
            }
        }
    }
}