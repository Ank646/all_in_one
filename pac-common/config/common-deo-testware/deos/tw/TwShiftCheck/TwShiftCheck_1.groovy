package tw.TwShiftCheck

import de.znt.pac.TestwareConstant
import de.znt.services.tw.operation.TwRunScriptRequest
import de.znt.services.tw.operation.TwRunScriptResponse
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.services.tw.TwService

@CompileStatic
@Deo(description='''
Trigger a TW avi_shift_check.<br/>
<b>You can use HTML tags.</b>
''')
class TwShiftCheck_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TwService twService

    @DeoExecute(input=["Parameters"], result="Result")
    public TwRunScriptResponse execute(Map<String, Object> parameters)
    {
        def lot = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_LOT) as String

        TwRunScriptRequest request = new TwRunScriptRequest()
        request.setScriptName(TestwareConstant.SCRIPT_NAME_AVI_SHIFT_CHECK)
        request.setLot(lot)
        request.generateResourcePath()

        def response = twService.sendTwRunScriptRequest(request)
        return response
    }
}