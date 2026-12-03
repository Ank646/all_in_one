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

package secs.SecsS16F27ControlJobCommandRequest

import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S16F27ControlJobCommandRequest
import de.znt.services.secs.dto.S16F28ControlJobCommandAcknowledge
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to send a control job command request.<br/><br/>
It constructs an <b>S16F27ControlJobCommandRequest</b> with the control job ID and command. 
If additional parameters are provided, they are included in the request. 
The request is sent using the <b>sendS16F27ControlJobCommandRequest</b> method. 
The response is checked for acknowledgment. 
If the command is not acknowledged, an error code and message are extracted, and an exception is thrown.
''')
class SecsS16F27ControlJobCommandRequest_1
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
        
        def controlJobID = (String) parameters.get(DeoConstant.PARAM_JOB_ID)
        def controlJobCommand = (short) parameters.get(DeoConstant.PARAM_CMD)

        def request = new S16F27ControlJobCommandRequest(controlJobID, controlJobCommand)
        def parameterName = parameters.get(DeoConstant.PARAM_PARAMETER_NAME) as String
        def parameterVal = parameters.get(DeoConstant.PARAM_PARAMETER_VALUE) as String

        if (parameterName != null && parameterVal != null)
        {
            request.setCommandParameter(parameterName, parameterVal)
        }

        S16F28ControlJobCommandAcknowledge response = secsGemService.sendS16F27ControlJobCommandRequest(request)

        if (response.getData().getACKA() == false)
        {
            def error = response.getData().getError()
            def errorCode = error.getERRCODE()
            def errorText = error.getERRTEXT()
            throw new DeoExecutionException(PacAllI18n.localize(TiCommonI18n.SECSS16F27CONTROLJOBCOMMANDREQUEST_MESSAGE_ERROR, errorCode.getNumber(0), errorText))
        }
    }
}