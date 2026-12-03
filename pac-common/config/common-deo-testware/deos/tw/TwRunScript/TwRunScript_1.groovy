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

package tw.TwRunScript

import de.znt.pac.TestwareConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.tw.TwService
import de.znt.services.tw.operation.TwRunScriptRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO sends a TwRunScriptRequest to the external Testware service.<br/><br/>
The response is processed to extract description and content. 
These values are then stored in a result map and returned for further use.
''')
class TwRunScript_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TwService")
    private TwService twService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(input = ["Parameters"], result = "Result")
    public Map<String, Object> execute(Map<String, Object> parameters)
    {
        def scriptName = parameters.get(TestwareConstant.TW_FIELD_SCRIPT_NAME) as String
        def twDB = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_TWDB) as String
        def testArea = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_TESTAREA) as String
        def twSetupName = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_SETUPNAME) as String
        def lot = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_LOT) as String

        TwRunScriptRequest request = new TwRunScriptRequest()
        request.setScriptName(scriptName)
        request.setTwDB(twDB)
        request.setTestArea(testArea)
        request.setSetupName(twSetupName)
        request.setLot(lot)
        request.generateResourcePath()

        def response = twService.sendTwRunScriptRequest(request)

        Map<String, Object> result = new HashMap()
        result.put(TestwareConstant.DESCRIPTION, response.getDescription())
        result.put(TestwareConstant.CONTENT, response.getContent())
        result.put(TestwareConstant.CONTENT_OUTPUT, response.getContent().getOutput())
        result.put(TestwareConstant.CONTENT_EXITCODE, response.getContent().getExitCode())
        result.put(TestwareConstant.CONTENT_ERROR, response.getContent().getError())
        return result
    }
}