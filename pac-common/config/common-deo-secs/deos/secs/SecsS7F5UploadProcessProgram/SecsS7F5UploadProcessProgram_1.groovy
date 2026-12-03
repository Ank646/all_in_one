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

package secs.SecsS7F5UploadProcessProgram

import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S7F5ProcessProgramRequest
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsBinary
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external SECS/GEM service to request a process program (recipe) using S7F5.<br/><br/>
A <b>S7F5ProcessProgramRequest</b> is constructed with the PPID set as a <b>SecsAsciiItem</b>. 
The request is sent using the SECS/GEM service's <b>sendS7F5ProcessProgramRequest</b> method. 
The response is processed to extract the <b>PPBODY</b> (process program body):
  <ul>
    <li>If the body is in ASCII format, it is converted to bytes.</li>
    <li>If the body is in binary format, it is directly retrieved as bytes.</li>
  </ul>
A result map is constructed with the PPID as the key and the recipe body as the value. The result map is returned.
''')
class SecsS7F5UploadProcessProgram_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "Parameters")
    Map<String, Object> parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute(result = "Result")
    public Map execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)

        def ppid = parameters.get(DeoConstant.PARAM_PPID)
        def request = new S7F5ProcessProgramRequest(new SecsAsciiItem(ppid as String))
        def response = secsGemService.sendS7F5ProcessProgramRequest(request)

        def body = new byte[0]
        def bodyObj = response.getData().getPPBODY()
        if (bodyObj instanceof SecsAsciiItem)
        {
            body = bodyObj.getString().getBytes()
        }
        else if (bodyObj instanceof SecsBinary)
        {
            body = ((SecsBinary) bodyObj).getBytes()
        }

        def result = new HashMap<>()
        result.put(ppid as String, body as byte[])

        return result
    }
}