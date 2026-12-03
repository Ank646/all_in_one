package tw.TwGetGecs

import de.znt.pac.TestwareConstant
import de.znt.services.tw.operation.TwRunScriptRequest
import de.znt.services.tw.operation.TwRunScriptResponse
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.services.tw.TwService

@CompileStatic
@Deo(description='''
Trigger a TW tw_get_gecs script.<br/>
<b>You can use HTML tags.</b>
''')
class TwGetGecs_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TwService twService

    @DeoExecute(input=["Parameters"], result="Result")
    public TwRunScriptResponse execute(Map<String, Object> parameters)
    {
        def twDB = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_TWDB) as String
        def lot = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_LOT) as String
        def testArea = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_TESTAREA) as String

        TwRunScriptRequest request = new TwRunScriptRequest()
        request.setScriptName(TestwareConstant.SCRIPT_NAME_GET_GECS)
        request.setTwDB(twDB)
        request.setLot(lot)
        request.setTestArea(testArea)
        request.generateResourcePath()

        def response = twService.sendTwRunScriptRequest(request)
        return response
    }
}
