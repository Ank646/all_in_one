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

package tw.TwLotClose

import de.znt.pac.TestwareConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.util.TiUtils
import de.znt.services.tw.TwService
import de.znt.services.tw.operation.TwLotCloseRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO sends a TwLotCloseRequest to the external Testware service.<br/><br/>
The response is processed to extract description and content. 
These values are then stored in a result map and returned for further use.
''')
class TwLotClose_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TwService")
    private TwService twService

    @DeoExecute(input = ["Parameters"], result = "Result")
    public Map<String, Object> execute(Map<String, Object> parameters)
    {
        //def arguments = parameters.get(TestwareConstant.ARGUMENTS) as String
        def srvname = parameters.get(TestwareConstant.SRVNAME) as String

        TwLotCloseRequest request = new TwLotCloseRequest()
        //request.setArguments(arguments)
        request.setSrvname(srvname)
        request.setResponseUrl(TiUtils.getPacInstanceIpAndJettyPort())
        def response = twService.sendTwLotCloseRequest(request)

        Map<String, Object> result = new HashMap()
        result.put(TestwareConstant.DESCRIPTION, response.getDescription())
        result.put(TestwareConstant.CONTENT, response.getContent())
        return result
    }
}