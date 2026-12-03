package tw.TwRunScriptGetCurrentWafers

import de.znt.pac.TestwareConstant
import de.znt.services.tw.operation.TwRunScriptRequest
import de.znt.services.tw.operation.TwRunScriptResponse
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.services.tw.TwService
import de.znt.ti.scenario.TiOutbound_TestWare

@CompileStatic
@Deo(description='''
Trigger TW tw_get_current_wafers script<br/>
<b>You can use HTML tags.</b>
''')
class TwRunScriptGetCurrentWafers_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TwService twService

    @DeoExecute(input = ["Parameters"], result = "Result")
    public TwRunScriptResponse execute(Map<String, Object> parameters)
    {
        def twDB = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_TWDB) as String
        def testArea = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_TESTAREA) as String
        def twSetupName = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_SETUPNAME) as String
        def lot = parameters.get(TestwareConstant.TW_FIELD_ARGUMENTS_LOT) as String

        TwRunScriptRequest request = new TwRunScriptRequest()
        request.setScriptName(TestwareConstant.SCRIPT_NAME_GET_CURRENT_WAFERS)
        request.setTwDB(twDB)
        request.setTestArea(testArea)
        request.setSetupName(twSetupName)
        request.setLot(lot)
        request.generateResourcePath()

        def response = twService.sendTwRunScriptRequest(request)
        return response
    }
}