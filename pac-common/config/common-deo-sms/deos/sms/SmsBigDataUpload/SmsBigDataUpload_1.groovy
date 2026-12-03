package sms.SmsBigDataUpload

import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.sms.SmsService
import de.znt.services.sms.SmsConstant
import de.znt.services.sms.operation.BigDataUploadRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Uploads a file containing collected data as defined in template to SMS Factory API for a lot.<br/>
<b>Input:</b> Lot ID, logpoint, operation, file path, operator, and equipment from parameters.<br/>
<b>Output:</b> Returns SMS response with status code, error, reply, command, and comment.
''')
class SmsBigDataUpload_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "SmsService")
    private SmsService smsService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Results")
    public Map execute() {
        def lotId = parameters.get(SmsConstant.LOT_ID).toString()
        def logpoint = parameters.get(SmsConstant.LOGPOINT).toString()
        def operation = parameters.get(SmsConstant.OPERATION).toString()
        def file = parameters.get(SmsConstant.FILE).toString()
        def operator = parameters.get(SmsConstant.OPERATOR)?.toString()
        def eq = parameters.get(SmsConstant.EQUIPMENT)?.toString()

        def facility = TiConfig.getSmsFacility()
        def sitecode = TiConfig.getSmsSitecode()

        def request = new BigDataUploadRequest(lotId, logpoint, operation, file)
        request.setFacility(facility)
        request.setSitecode(sitecode)
        request.setEq(eq)
        request.setOperator(operator)

        def response = smsService.bigDataUpload(request)

        smsService.checkSmsResponse(response)

        HashMap<String, Object> result = new HashMap<String, Object>()
        result.put(SmsConstant.SMS_CODE, response.getSmscode())
        result.put(SmsConstant.SMS_ERROR, response.getSmserr())
        result.put(SmsConstant.REPLY, response.getReply())
        result.put(SmsConstant.COMMAND, response.getCommand())
        result.put(SmsConstant.COMMENT, response.getComment())

        return result
    }
}