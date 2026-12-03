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

package secs.SecsS7F17DeleteProcessProgram

import de.znt.pac.DeoConstant
import de.znt.pac.TiCommonI18n
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S7F17DeleteProcessProgramSend
import de.znt.services.secs.dto.S7F17DeleteProcessProgramSendDto
import de.znt.zsecs.composite.SecsAsciiItem
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to delete a process program (recipe) using S7F17.<br/><br/>
A <b>S7F17DeleteProcessProgramSend</b> request is constructed with the PPID list. 
The request is sent using the SECS/GEM service's <b>sendS7F17DeleteProcessProgramSend</b> method. 
If the response indicates the deletion was not accepted, an exception is thrown.
''')
class SecsS7F17DeleteProcessProgram_1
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
        
        def ppid = parameters.get(DeoConstant.PARAM_PPID)
        def ppidList = new S7F17DeleteProcessProgramSendDto.PpidList()
        if (ppid != null)
        {
            ppidList.addPPID(new SecsAsciiItem(ppid as String))
        }
        def request = new S7F17DeleteProcessProgramSend(ppidList)
        def response = secsGemService.sendS7F17DeleteProcessProgramSend(request)
        if (!response.isAccepted())
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.SECSS7F17DELETEPROCESSPROGRAM_ERROR_MESSAGE)
            throw new DeoExecutionException(errorMessage)
        }
    }
}