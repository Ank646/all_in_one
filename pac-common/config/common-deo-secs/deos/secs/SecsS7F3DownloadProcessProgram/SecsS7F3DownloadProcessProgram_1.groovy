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

package secs.SecsS7F3DownloadProcessProgram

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
import de.znt.services.secs.dto.S7F3ProcessProgramSend
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsBinary
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to send a process program (recipe) using S7F3.<br/><br/>
A <b>S7F3ProcessProgramSend</b> request is constructed:
  <ul>
    <li>The <b>PPID</b> (process program identifier) is set with the provided RecipeId.</li>
    <li>The <b>PPBODY</b> (process program body) is set based on the configuration:</li>
    <ul>
      <li>If ASCII format is used, the RecipeBody is converted to a string and set as an <b>SecsAsciiItem</b>.</li>
      <li>Otherwise, the RecipeBody is set as a <b>SecsBinary</b> item.</li>
    </ul>
  </ul>
''')
class SecsS7F3DownloadProcessProgram_1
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
        
        def ppid = parameters.get(DeoConstant.PARAM_RECIPE_ID)
        def body = parameters.get(DeoConstant.PARAM_RECIPE_BODY)
        def request = new S7F3ProcessProgramSend()
        def data = request.getData()
        data.setPPID(new SecsAsciiItem(ppid as String))
        if (TiConfig.useAsciiForRecipeDownload(serviceName))
        {
            data.setPPBODY(new SecsAsciiItem(new String(body as byte[])))
        }
        else
        {
            data.setPPBODY(new SecsBinary(body as byte[]))
        }

        def response = secsGemService.sendS7F3ProcessProgramSend(request)
        if (!response.isAccepted())
        {
            def errorMessage = PacAllI18n.localize(TiCommonI18n.SECSS7F3DOWNLOADPROCESSPROGRAM_ERROR_MESSAGE, ppid)
            throw new DeoExecutionException(errorMessage)
        }
    }
}