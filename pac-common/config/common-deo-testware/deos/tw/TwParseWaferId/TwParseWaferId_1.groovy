package tw.TwParseWaferId

import de.znt.pac.TestwareConstant
import de.znt.services.tw.operation.TwRunScriptRequest
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.services.tw.TwService
import de.znt.services.tw.operation.TwRunScriptResponse

@CompileStatic
@Deo(description='''
Trigger a TW tw_parse_waferid script.<br/>
<b>You can use HTML tags.</b>
''')
class TwParseWaferId_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TwService twService

    @DeoExecute(input=["Parameters"], result="Result")
    public TwRunScriptResponse execute(Map<String, Object> parameters)
    {
        //def twDB = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_TWDB) as String
        //def lot = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_LOT) as String

        TwRunScriptRequest request = new TwRunScriptRequest()
        request.setScriptName(TestwareConstant.SCRIPT_NAME_PARSE_WAFER_ID)
        request.generateResourcePath()

        def response = twService.sendTwRunScriptRequest(request)
        return response
    }
}