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

package secs.SecsS16F5ProcessJobCommand

import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S16F5ProcessJobCommandRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class SecsS16F5ProcessJobCommand_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Map parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute
    public void execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)
        def pjId = parameters.get(DeoConstant.PARAM_PJ_ID)
        def processJobCmd = parameters.get(DeoConstant.PARAM_CMD)

        def request = new S16F5ProcessJobCommandRequest()
        def data = request.getData()
        data.setDATAID(TiUtils.createSecsVariableItem(secsGemService.getSecsDataTypeConfig().getTypeForDATAID(), "1"))
        data.setPRJOBID(pjId as String)
        data.setPRCMDNAME(processJobCmd as String)

        def response = secsGemService.sendS16F5ProcessJobCommandRequest(request)
        if (response.getData().getAcknowledgeState().getACKA() == false)
        {
            def error = response.getData().getAcknowledgeState().getErrorList().getError(0)
            def errorCode = error.getERRCODE().getNumber(0)
            def errorText = error.getERRTEXT()
            throw new DeoExecutionException(PacAllI18n.localize(TiCommonI18n.class, TiCommonI18n.SECSS16F5PROCEESSJOBCOMMAND_ERROR_PJCOMMAND, errorCode, errorText))
        }
    }
}